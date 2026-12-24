-- Mahalla Beast — tasks, rankings, events, inventory and reports RPCs

-- ---------------------------------------------------------------------------
-- Tasks
-- ---------------------------------------------------------------------------

create or replace function public.submit_task(
    p_task_id uuid,
    p_proof_url text default null,
    p_metadata jsonb default '{}'::jsonb,
    p_idempotency_key text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    p public.profiles;
    t public.tasks;
    v_sub public.task_submissions;
    v_existing public.task_submissions;
    v_dt public.district_tasks;
    v_dt_id uuid;
    v_auto boolean;
    v_period_start date;
    v_period_end date;
    v_metadata jsonb := coalesce(p_metadata, '{}'::jsonb);
    v_level integer;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select * into p from public.profiles where id = v_uid;
    if p.id is null then
        raise exception 'profile not found' using errcode = 'P0001';
    end if;
    if p.district_id is null then
        raise exception 'not a member of this district' using errcode = 'P0001';
    end if;

    select * into t from public.tasks where id = p_task_id and is_active;
    if t.id is null
       or (t.starts_at is not null and t.starts_at > now())
       or (t.ends_at is not null and t.ends_at <= now()) then
        raise exception 'task not found' using errcode = 'P0001';
    end if;

    select coalesce(level, 1) into v_level from public.beasts where district_id = p.district_id;
    if t.min_level > coalesce(v_level, 1) then
        raise exception 'task level too low' using errcode = 'P0001';
    end if;

    if p_idempotency_key is not null then
        select * into v_existing
        from public.task_submissions
        where user_id = v_uid and idempotency_key = p_idempotency_key
        limit 1;
        if v_existing.id is not null then
            return public._submission_result_json(v_existing.id);
        end if;
    end if;

    perform public._consume_rate_limit(v_uid, 'task_submit_hour', 10, 3600);
    perform public._consume_rate_limit(v_uid, 'task_submit_day', 30, 86400);

    if t.verification_type in ('photo', 'moderation')
       and nullif(btrim(coalesce(p_proof_url, '')), '') is null then
        raise exception 'proof required for this task' using errcode = 'P0001';
    end if;

    if t.verification_type = 'health_connect'
       and coalesce(v_metadata ->> 'source', '') <> 'health_connect' then
        raise exception 'health_connect metadata required' using errcode = 'P0001';
    end if;

    if t.scope in ('daily', 'group') then
        if exists (
            select 1 from public.task_submissions s
            where s.user_id = v_uid and s.task_id = t.id
              and s.status in ('pending', 'approved')
              and (s.created_at at time zone 'utc')::date = (now() at time zone 'utc')::date
        ) then
            raise exception 'already submitted for this period' using errcode = 'P0001';
        end if;
    elsif t.scope = 'weekly' then
        if exists (
            select 1 from public.task_submissions s
            where s.user_id = v_uid and s.task_id = t.id
              and s.status in ('pending', 'approved')
              and (s.created_at at time zone 'utc')::date >= date_trunc('week', now() at time zone 'utc')::date
        ) then
            raise exception 'already submitted for this period' using errcode = 'P0001';
        end if;
    elsif t.scope in ('seasonal', 'event') then
        if exists (
            select 1 from public.task_submissions s
            where s.user_id = v_uid and s.task_id = t.id
              and s.status in ('pending', 'approved')
              and (t.starts_at is null or s.created_at >= t.starts_at)
              and (t.ends_at is null or s.created_at < t.ends_at)
        ) then
            raise exception 'already submitted for this period' using errcode = 'P0001';
        end if;
    end if;

    if t.scope = 'group' then
        v_period_start := date_trunc('week', now() at time zone 'utc')::date;
        v_period_end := v_period_start + 6;
        insert into public.district_tasks (district_id, task_id, period_start, period_end, target_value, status)
        values (p.district_id, t.id, v_period_start, v_period_end, t.target_value, 'active')
        on conflict (district_id, task_id, period_start) do nothing;

        select * into v_dt
        from public.district_tasks
        where district_id = p.district_id and task_id = t.id and period_start = v_period_start
        for update;

        if v_dt.status = 'completed' then
            raise exception 'already completed' using errcode = 'P0001';
        end if;
        v_dt_id := v_dt.id;
    end if;

    v_auto := t.verification_type in ('auto', 'health_connect');

    begin
        insert into public.task_submissions (
            user_id, district_id, task_id, district_task_id, status, verification_type,
            proof_url, proof_metadata, idempotency_key, auto_approved
        )
        values (
            v_uid, p.district_id, t.id, v_dt_id, 'pending', t.verification_type,
            nullif(btrim(coalesce(p_proof_url, '')), ''), v_metadata, p_idempotency_key, v_auto
        )
        returning * into v_sub;
    exception
        when unique_violation then
            if p_idempotency_key is not null then
                select * into v_existing
                from public.task_submissions
                where user_id = v_uid and idempotency_key = p_idempotency_key
                limit 1;
                if v_existing.id is not null then
                    return public._submission_result_json(v_existing.id);
                end if;
            end if;
            raise;
    end;

    if v_auto then
        perform public._apply_task_rewards(v_sub.id);
    end if;

    return public._submission_result_json(v_sub.id);
end;
$$;

create or replace function public.get_tasks_feed(p_district_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_level integer := 1;
    v_tasks jsonb;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    if not exists (select 1 from public.profiles where id = v_uid) then
        raise exception 'profile not found' using errcode = 'P0001';
    end if;

    select coalesce(level, 1) into v_level from public.beasts where district_id = p_district_id;
    v_level := coalesce(v_level, 1);

    select coalesce(jsonb_agg(
        public._task_json(t, v_uid, p_district_id, v_level)
        order by
            case t.scope
                when 'daily' then 0
                when 'group' then 1
                when 'weekly' then 2
                when 'event' then 3
                else 4
            end,
            t.category,
            t.code
    ), '[]'::jsonb)
    into v_tasks
    from public.tasks t
    where t.is_active
      and (t.starts_at is null or t.starts_at <= now())
      and (t.ends_at is null or t.ends_at > now())
      and t.min_level <= v_level;

    return jsonb_build_object(
        'district_id', p_district_id,
        'beast_level', v_level,
        'tasks', v_tasks
    );
end;
$$;

create or replace function public.get_my_submissions(
    p_limit integer default 30,
    p_offset integer default 0
)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_limit integer := least(greatest(coalesce(p_limit, 30), 1), 100);
    v_offset integer := greatest(coalesce(p_offset, 0), 0);
    v_total integer;
    v_items jsonb;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select count(*)::integer into v_total from public.task_submissions where user_id = v_uid;

    select coalesce(jsonb_agg(public._submission_json(x) order by x.created_at desc), '[]'::jsonb)
    into v_items
    from (
        select * from public.task_submissions
        where user_id = v_uid
        order by created_at desc
        limit v_limit offset v_offset
    ) x;

    return jsonb_build_object('submissions', v_items, 'total', v_total);
end;
$$;

-- ---------------------------------------------------------------------------
-- Rankings & profile statistics
-- ---------------------------------------------------------------------------

create or replace function public.get_rankings(
    p_scope text default 'districts',
    p_period text default 'weekly',
    p_limit integer default 50,
    p_offset integer default 0,
    p_district_id uuid default null
)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_scope text := lower(coalesce(p_scope, 'districts'));
    v_period text := lower(coalesce(p_period, 'weekly'));
    v_limit integer := least(greatest(coalesce(p_limit, 50), 1), 100);
    v_offset integer := greatest(coalesce(p_offset, 0), 0);
    v_start date;
    v_entries jsonb;
    v_total integer := 0;
    v_my jsonb;
    v_my_district uuid;
    v_lang text;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    if v_scope not in ('districts', 'users') then
        v_scope := 'districts';
    end if;
    if v_period not in ('daily', 'weekly', 'seasonal', 'all_time') then
        v_period := 'weekly';
    end if;

    v_my_district := public.current_district_id();
    v_lang := public.current_user_language();

    v_start := case v_period
        when 'daily' then (now() at time zone 'utc')::date
        when 'weekly' then date_trunc('week', now() at time zone 'utc')::date
        when 'seasonal' then date_trunc('quarter', now() at time zone 'utc')::date
        else null
    end;

    if v_scope = 'users' then
        with scores as (
            select
                p.id,
                coalesce(p.display_name, '') as title,
                '@' || coalesce(p.username, '') as subtitle,
                coalesce(sum(uc.xp), 0)::bigint as score,
                1 as level
            from public.profiles p
            left join public.user_contributions uc
                on uc.user_id = p.id
               and uc.district_id = coalesce(p_district_id, v_my_district)
               and (v_start is null or uc.contrib_date >= v_start)
            where p.is_profile_public
              and p.deleted_at is null
              and p.district_id = coalesce(p_district_id, v_my_district)
            group by p.id, p.display_name, p.username
        ), ranked as (
            select *, row_number() over (order by score desc, title asc) as rn from scores
        )
        select
            (select count(*)::integer from ranked),
            (
                select coalesce(jsonb_agg(jsonb_build_object(
                    'rank', x.rn, 'id', x.id, 'title', x.title, 'subtitle', x.subtitle, 'score', x.score, 'level', x.level
                ) order by x.rn), '[]'::jsonb)
                from (select * from ranked order by rn limit v_limit offset v_offset) x
            ),
            (
                select jsonb_build_object(
                    'rank', r.rn, 'id', r.id, 'title', r.title, 'subtitle', r.subtitle, 'score', r.score, 'level', r.level
                ) from ranked r where r.id = v_uid
            )
        into v_total, v_entries, v_my;
    else
        with scores as (
            select
                d.id,
                coalesce(d.names ->> v_lang, d.names ->> 'ru', d.slug) as title,
                coalesce(c.names ->> v_lang, c.names ->> 'ru', '') as subtitle,
                d.level,
                case when v_period = 'all_time' then d.total_xp::bigint
                     else coalesce(sum(ds.xp_gained), 0)::bigint end as score
            from public.districts d
            join public.cities c on c.id = d.city_id
            left join public.district_daily_stats ds
                on ds.district_id = d.id
               and v_start is not null
               and ds.stat_date >= v_start
            where d.is_active and d.deleted_at is null
            group by d.id, d.names, c.names, d.level, d.total_xp, d.slug
        ), ranked as (
            select *, row_number() over (order by score desc, title asc) as rn from scores
        )
        select
            (select count(*)::integer from ranked),
            (
                select coalesce(jsonb_agg(jsonb_build_object(
                    'rank', x.rn, 'id', x.id, 'title', x.title, 'subtitle', x.subtitle, 'score', x.score, 'level', x.level
                ) order by x.rn), '[]'::jsonb)
                from (select * from ranked order by rn limit v_limit offset v_offset) x
            ),
            (
                select jsonb_build_object(
                    'rank', r.rn, 'id', r.id, 'title', r.title, 'subtitle', r.subtitle, 'score', r.score, 'level', r.level
                ) from ranked r where r.id = v_my_district
            )
        into v_total, v_entries, v_my;
    end if;

    return jsonb_build_object(
        'scope', v_scope,
        'period', v_period,
        'entries', v_entries,
        'total', v_total,
        'my_entry', v_my
    );
end;
$$;

create or replace function public.get_profile_stats()
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    p public.profiles;
    v_total_xp integer := 0;
    v_tasks integer := 0;
    v_streak integer := 0;
    v_max date;
    v_achievements jsonb;
    v_activity jsonb;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select * into p from public.profiles where id = v_uid;

    select coalesce(sum(xp_awarded), 0)::integer, count(*)::integer
    into v_total_xp, v_tasks
    from public.task_submissions
    where user_id = v_uid and status = 'approved';

    select max(contrib_date) into v_max from public.user_contributions where user_id = v_uid;

    if v_max is not null and v_max >= (now() at time zone 'utc')::date - 1 then
        with days as (
            select distinct contrib_date as d from public.user_contributions where user_id = v_uid
        ), numbered as (
            select d, row_number() over (order by d desc) as rn from days
        )
        select count(*)::integer into v_streak
        from numbered
        where d = v_max - (rn - 1)::integer;
    end if;

    select coalesce(jsonb_agg(jsonb_build_object(
        'id', a.id,
        'code', a.code,
        'title', a.title,
        'description', a.description,
        'icon_key', a.icon_key,
        'unlocked_at', da.unlocked_at
    ) order by a.code), '[]'::jsonb)
    into v_achievements
    from public.achievements a
    left join public.district_achievements da
        on da.achievement_id = a.id and da.district_id = p.district_id
    where a.is_active;

    select coalesce(jsonb_agg(jsonb_build_object(
        'date', to_char(x.contrib_date, 'YYYY-MM-DD'),
        'xp', x.xp,
        'tasks_completed', x.tasks_completed
    ) order by x.contrib_date), '[]'::jsonb)
    into v_activity
    from (
        select * from public.user_contributions
        where user_id = v_uid and contrib_date >= (now() at time zone 'utc')::date - 30
    ) x;

    return jsonb_build_object(
        'total_xp', v_total_xp,
        'tasks_completed', v_tasks,
        'current_streak_days', v_streak,
        'achievements', v_achievements,
        'activity', v_activity
    );
end;
$$;

-- ---------------------------------------------------------------------------
-- Events
-- ---------------------------------------------------------------------------

create or replace function public.get_events(p_district_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_events jsonb;
begin
    if auth.uid() is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select coalesce(jsonb_agg(public._event_json(e, p_district_id) order by e.starts_at), '[]'::jsonb)
    into v_events
    from public.events e
    where e.is_active
      and e.ends_at > now() - interval '7 days'
      and e.starts_at < now() + interval '30 days';

    return jsonb_build_object('events', v_events);
end;
$$;

create or replace function public.join_event(p_event_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    e public.events;
    v_district uuid;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select * into e from public.events where id = p_event_id and is_active;
    if e.id is null or now() < e.starts_at or now() >= e.ends_at then
        raise exception 'event not active' using errcode = 'P0001';
    end if;

    select district_id into v_district from public.profiles where id = v_uid;
    if v_district is null then
        raise exception 'not a member of this district' using errcode = 'P0001';
    end if;

    insert into public.event_participants (event_id, user_id, district_id)
    values (p_event_id, v_uid, v_district)
    on conflict (event_id, user_id) do nothing;

    return public._event_json(e, v_district);
end;
$$;

create or replace function public.claim_event_reward(p_event_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    e public.events;
    ep public.event_participants;
    v_progress integer;
    v_coins integer;
    v_xp integer;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select * into e from public.events where id = p_event_id and is_active;
    if e.id is null then
        raise exception 'event not found' using errcode = 'P0001';
    end if;

    select * into ep from public.event_participants where event_id = p_event_id and user_id = v_uid for update;
    if ep.id is null then
        raise exception 'join the event first' using errcode = 'P0001';
    end if;
    if ep.reward_claimed_at is not null then
        raise exception 'already completed' using errcode = 'P0001';
    end if;

    select coalesce(sum(xp_awarded), 0)::integer into v_progress
    from public.task_submissions
    where user_id = v_uid and status = 'approved'
      and created_at >= e.starts_at and created_at < e.ends_at;

    if v_progress < e.goal_target then
        raise exception 'event goal not reached' using errcode = 'P0001';
    end if;

    v_coins := coalesce((e.reward ->> 'coins')::integer, 0);
    v_xp := coalesce((e.reward ->> 'xp')::integer, 0);

    if v_coins > 0 then
        perform public._add_wallet(v_uid, 'coins', v_coins, 'event_reward', e.id, 'event-coins-' || e.id::text || '-' || v_uid::text);
    end if;
    if v_xp > 0 then
        perform public._apply_beast_xp(ep.district_id, v_xp, v_uid);
        update public.districts
        set total_xp = total_xp + v_xp, level = public.district_level_for_xp(total_xp + v_xp), updated_at = now()
        where id = ep.district_id;
    end if;

    update public.event_participants
    set reward_claimed_at = now(), progress = v_progress
    where id = ep.id;

    perform public._enqueue_notification(
        v_uid, 'event_reward',
        public._localized('Награда за событие', 'Voqea mukofoti', 'Event reward'),
        public._localized('Награда за событие зачислена.', 'Voqea uchun mukofot qo‘shildi.', 'Your event reward has been credited.'),
        jsonb_build_object('event_id', e.id)
    );

    return public._event_json(e, ep.district_id);
end;
$$;

-- ---------------------------------------------------------------------------
-- Inventory & shop
-- ---------------------------------------------------------------------------

create or replace function public.get_inventory()
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_inventory jsonb;
    v_catalog jsonb;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select coalesce(jsonb_agg(public._inventory_item_json(x) order by x.acquired_at desc), '[]'::jsonb)
    into v_inventory
    from (select * from public.user_inventory where user_id = v_uid) x;

    select coalesce(jsonb_agg(public._catalog_json(ci) order by ci.category, ci.price, ci.code), '[]'::jsonb)
    into v_catalog
    from public.catalog_items ci
    where ci.is_active
      and (ci.available_from is null or ci.available_from <= now())
      and (ci.available_to is null or ci.available_to > now());

    return jsonb_build_object(
        'wallet', public._wallet_json(v_uid),
        'inventory', v_inventory,
        'catalog', v_catalog
    );
end;
$$;

create or replace function public.buy_item(p_item_id uuid, p_idempotency_key text)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    ci public.catalog_items;
    v_inv_id uuid;
    v_balance integer;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    if nullif(btrim(coalesce(p_idempotency_key, '')), '') is null then
        raise exception 'idempotency key required' using errcode = 'P0001';
    end if;

    select * into ci
    from public.catalog_items
    where id = p_item_id
      and is_active
      and (available_from is null or available_from <= now())
      and (available_to is null or available_to > now());
    if ci.id is null then
        raise exception 'item not available' using errcode = 'P0001';
    end if;

    if exists (
        select 1 from public.wallet_transactions
        where user_id = v_uid and idempotency_key = p_idempotency_key and reason = 'purchase'
    ) then
        select id into v_inv_id from public.user_inventory where user_id = v_uid and item_id = ci.id;
        return jsonb_build_object(
            'item_id', ci.id,
            'wallet', public._wallet_json(v_uid),
            'inventory_item_id', coalesce(v_inv_id, '00000000-0000-0000-0000-000000000000'::uuid)
        );
    end if;

    if ci.price > 0 then
        perform public._add_wallet(v_uid, ci.currency, -ci.price, 'purchase', ci.id, p_idempotency_key);
    end if;

    insert into public.user_inventory (user_id, item_id, source)
    values (v_uid, ci.id, 'purchase')
    on conflict (user_id, item_id)
    do update set quantity = public.user_inventory.quantity + 1
    returning id into v_inv_id;

    if ci.price = 0 then
        select case when ci.currency = 'crystals' then coalesce((select crystals from public.wallet_balances where user_id = v_uid), 0)
                    else coalesce((select coins from public.wallet_balances where user_id = v_uid), 0) end
        into v_balance;
        insert into public.wallet_transactions (user_id, currency, amount, reason, reference_id, balance_after, idempotency_key)
        values (v_uid, ci.currency, 0, 'purchase', ci.id, v_balance, p_idempotency_key);
    end if;

    return jsonb_build_object(
        'item_id', ci.id,
        'wallet', public._wallet_json(v_uid),
        'inventory_item_id', v_inv_id
    );
end;
$$;

create or replace function public._inventory_list_json(p_user uuid)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'inventory',
        coalesce((
            select jsonb_agg(public._inventory_item_json(x) order by x.acquired_at desc)
            from (select * from public.user_inventory where user_id = p_user) x
        ), '[]'::jsonb)
    );
$$;

create or replace function public.equip_item(p_inventory_id uuid, p_slot text default null)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    ui public.user_inventory;
    v_category text;
    v_slot text;
    v_beast_id uuid;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select * into ui from public.user_inventory where id = p_inventory_id and user_id = v_uid;
    if ui.id is null then
        raise exception 'item not found' using errcode = 'P0001';
    end if;

    select category into v_category from public.catalog_items where id = ui.item_id;
    v_slot := case v_category
        when 'skin' then 'skin'
        when 'accessory' then coalesce(nullif(btrim(coalesce(p_slot, '')), ''), 'accessory')
        when 'effect' then 'effect'
        when 'theme' then 'theme'
        else 'decoration'
    end;

    update public.user_inventory
    set equipped = false, equipped_slot = null
    where user_id = v_uid and equipped_slot = v_slot and id <> p_inventory_id;

    update public.user_inventory
    set equipped = true, equipped_slot = v_slot
    where id = p_inventory_id;

    select b.id into v_beast_id
    from public.beasts b
    where b.district_id = (select district_id from public.profiles where id = v_uid);

    if v_beast_id is not null and v_category in ('skin', 'accessory', 'effect') then
        delete from public.beast_items
        where beast_id = v_beast_id and slot = v_slot and item_id <> ui.item_id;

        insert into public.beast_items (beast_id, item_id, slot, equipped)
        values (v_beast_id, ui.item_id, v_slot, true)
        on conflict (beast_id, item_id)
        do update set slot = excluded.slot, equipped = true;
    end if;

    return public._inventory_list_json(v_uid);
end;
$$;

create or replace function public.unequip_item(p_inventory_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    ui public.user_inventory;
    v_beast_id uuid;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select * into ui from public.user_inventory where id = p_inventory_id and user_id = v_uid;
    if ui.id is null then
        raise exception 'item not found' using errcode = 'P0001';
    end if;

    update public.user_inventory
    set equipped = false, equipped_slot = null
    where id = p_inventory_id;

    select b.id into v_beast_id
    from public.beasts b
    where b.district_id = (select district_id from public.profiles where id = v_uid);

    if v_beast_id is not null then
        delete from public.beast_items
        where beast_id = v_beast_id and item_id = ui.item_id;
    end if;

    return public._inventory_list_json(v_uid);
end;
$$;

-- ---------------------------------------------------------------------------
-- Moderation reports (user side)
-- ---------------------------------------------------------------------------

create or replace function public.report_content(
    p_target_type text,
    p_target_id uuid,
    p_reason text,
    p_details text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_id uuid;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    if p_target_type not in ('profile', 'submission', 'diary_entry', 'district') then
        raise exception 'invalid target type' using errcode = 'P0001';
    end if;
    if nullif(btrim(coalesce(p_reason, '')), '') is null then
        raise exception 'reason is required' using errcode = 'P0001';
    end if;

    perform public._consume_rate_limit(v_uid, 'report_content_hour', 5, 3600);

    insert into public.moderation_reports (reporter_id, target_type, target_id, reason, details)
    values (v_uid, p_target_type, p_target_id, left(btrim(p_reason), 200), left(coalesce(p_details, ''), 1000))
    returning id into v_id;

    return jsonb_build_object('report_id', v_id, 'status', 'open');
end;
$$;

-- ---------------------------------------------------------------------------
-- Function privileges
-- ---------------------------------------------------------------------------

revoke execute on all functions in schema public from public, anon;

grant execute on function
    public.get_my_context(),
    public.update_profile(text, text, text, boolean),
    public.update_settings(text, text, text, jsonb),
    public.search_districts(text),
    public.join_district(uuid),
    public.get_district(uuid),
    public.get_guest_district(uuid),
    public.get_home_dashboard(uuid),
    public.get_beast(uuid),
    public.get_voting(uuid),
    public.ensure_voting_session(uuid),
    public.cast_vote(uuid, uuid),
    public.finalize_voting(uuid),
    public.interact_with_beast(uuid, text),
    public.get_beast_diary(uuid, integer, integer),
    public.submit_task(uuid, text, jsonb, text),
    public.get_tasks_feed(uuid),
    public.get_my_submissions(integer, integer),
    public.get_rankings(text, text, integer, integer, uuid),
    public.get_profile_stats(),
    public.get_events(uuid),
    public.join_event(uuid),
    public.claim_event_reward(uuid),
    public.get_inventory(),
    public.buy_item(uuid, text),
    public.equip_item(uuid, text),
    public.unequip_item(uuid),
    public.report_content(text, uuid, text, text)
to authenticated;

grant execute on all functions in schema public to service_role;
