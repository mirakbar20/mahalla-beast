-- Mahalla Beast — game logic, RPC API and SECURITY DEFINER helpers
-- All functions are SECURITY DEFINER with a locked search_path.

-- ---------------------------------------------------------------------------
-- Internal helpers
-- ---------------------------------------------------------------------------

create or replace function public._localized(p_ru text, p_uz text, p_en text)
returns jsonb
language sql
immutable
set search_path = public, pg_temp
as $$
    select jsonb_build_object('ru', coalesce(p_ru, ''), 'uz', coalesce(p_uz, ''), 'en', coalesce(p_en, ''));
$$;

create or replace function public.xp_to_next_level(p_level integer)
returns integer
language sql
immutable
set search_path = public, pg_temp
as $$
    select 100 + (greatest(coalesce(p_level, 1), 1) - 1) * 75;
$$;

create or replace function public.beast_stage_for_level(p_level integer)
returns text
language sql
immutable
set search_path = public, pg_temp
as $$
    select case
        when coalesce(p_level, 1) >= 20 then 'advanced'
        when coalesce(p_level, 1) >= 10 then 'adult'
        when coalesce(p_level, 1) >= 5 then 'young'
        else 'baby'
    end;
$$;

create or replace function public.district_level_for_xp(p_xp integer)
returns integer
language sql
immutable
set search_path = public, pg_temp
as $$
    select floor(sqrt(greatest(coalesce(p_xp, 0), 0) / 500.0))::integer + 1;
$$;

create or replace function public._profile_json(p public.profiles)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'id', p.id,
        'username', coalesce(p.username, ''),
        'display_name', coalesce(p.display_name, ''),
        'avatar_url', p.avatar_url,
        'country_id', p.country_id,
        'city_id', p.city_id,
        'district_id', p.district_id,
        'role', p.role,
        'is_profile_public', p.is_profile_public,
        'district_changed_at', p.district_changed_at,
        'onboarded_at', p.onboarded_at,
        'created_at', p.created_at
    );
$$;

create or replace function public._wallet_json(p_user uuid)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'coins', coalesce((select coins from public.wallet_balances where user_id = p_user), 0),
        'crystals', coalesce((select crystals from public.wallet_balances where user_id = p_user), 0)
    );
$$;

create or replace function public._settings_json(p_user uuid)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select coalesce(
        (select jsonb_build_object(
            'language', s.language,
            'theme', s.theme,
            'graphics_mode', s.graphics_mode,
            'notifications', s.notifications
        ) from public.user_settings s where s.user_id = p_user),
        jsonb_build_object(
            'language', 'ru',
            'theme', 'system',
            'graphics_mode', 'balanced',
            'notifications', jsonb_build_object('enabled', true, 'tasks', true, 'events', true, 'district', true)
        )
    );
$$;

create or replace function public._district_json(p public.districts)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'id', p.id,
        'city_id', p.city_id,
        'slug', p.slug,
        'names', p.names,
        'description', p.description,
        'city_name', (select c.names from public.cities c where c.id = p.city_id),
        'level', p.level,
        'total_xp', p.total_xp,
        'egg_threshold', p.egg_threshold,
        'members_count', (select count(*)::int from public.district_members m where m.district_id = p.id and m.left_at is null),
        'is_active', p.is_active,
        'created_at', p.created_at
    );
$$;

create or replace function public._species_json(p public.beast_species)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'id', p.id,
        'code', p.code,
        'names', p.names,
        'descriptions', p.descriptions,
        'rarity', p.rarity,
        'palette', p.palette,
        'traits', p.traits
    );
$$;

create or replace function public._beast_json(p public.beasts)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'id', p.id,
        'district_id', p.district_id,
        'species_id', p.species_id,
        'name', coalesce(p.name, ''),
        'level', p.level,
        'xp', p.xp,
        'stage', p.stage,
        'mood', p.mood,
        'energy', p.energy,
        'species', (select public._species_json(s) from public.beast_species s where s.id = p.species_id),
        'dna', coalesce((select d.genes from public.beast_dna d where d.beast_id = p.id), '{}'::jsonb),
        'created_at', p.created_at
    );
$$;

create or replace function public._egg_json(p_district uuid)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'district_id', p_district,
        'progress', coalesce(e.progress, 0),
        'threshold', coalesce(e.threshold, (select d.egg_threshold from public.districts d where d.id = p_district), 50),
        'hatched_at', e.hatched_at
    )
    from (select 1) AS anchor
    left join public.district_eggs e on e.district_id = p_district;
$$;

create or replace function public._diary_json(p public.beast_diary_entries)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'id', p.id,
        'beast_id', p.beast_id,
        'event_type', p.event_type,
        'title', p.title,
        'body', p.body,
        'illustration_key', p.illustration_key,
        'created_at', p.created_at
    );
$$;

create or replace function public._catalog_json(p public.catalog_items)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'id', p.id,
        'code', p.code,
        'category', p.category,
        'rarity', p.rarity,
        'name', p.name,
        'description', p.description,
        'currency', p.currency,
        'price', p.price,
        'preview_key', p.preview_key,
        'metadata', p.metadata
    );
$$;

create or replace function public._inventory_item_json(p public.user_inventory)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'id', p.id,
        'item', (select public._catalog_json(ci) from public.catalog_items ci where ci.id = p.item_id),
        'quantity', p.quantity,
        'equipped', p.equipped,
        'equipped_slot', p.equipped_slot,
        'acquired_at', p.acquired_at
    );
$$;

create or replace function public._submission_json(p public.task_submissions)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'id', p.id,
        'task_id', p.task_id,
        'status', p.status,
        'proof_url', p.proof_url,
        'xp_awarded', p.xp_awarded,
        'coins_awarded', p.coins_awarded,
        'rejection_reason', p.rejection_reason,
        'created_at', p.created_at,
        'reviewed_at', p.reviewed_at
    );
$$;

create or replace function public._consume_rate_limit(
    p_user uuid,
    p_action text,
    p_max integer,
    p_window_seconds integer
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_window timestamptz := to_timestamp(floor(extract(epoch from now()) / p_window_seconds) * p_window_seconds);
    v_count integer;
begin
    insert into public.action_rate_limits (user_id, action, window_start, count)
    values (p_user, p_action, v_window, 1)
    on conflict (user_id, action, window_start)
    do update set count = public.action_rate_limits.count + 1
    returning count into v_count;

    if v_count > p_max then
        raise exception 'rate limit exceeded for %', p_action using errcode = 'P0001';
    end if;
end;
$$;

create or replace function public._add_wallet(
    p_user uuid,
    p_currency text,
    p_amount integer,
    p_reason text,
    p_reference uuid default null,
    p_idempotency text default null
)
returns integer
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_balance integer;
begin
    if p_idempotency is not null then
        select balance_after into v_balance
        from public.wallet_transactions
        where user_id = p_user and idempotency_key = p_idempotency;
        if found then
            return v_balance;
        end if;
    end if;

    if coalesce(p_amount, 0) = 0 then
        select case when p_currency = 'crystals' then crystals else coins end
        into v_balance
        from public.wallet_balances where user_id = p_user;
        return coalesce(v_balance, 0);
    end if;

    insert into public.wallet_balances (user_id) values (p_user)
    on conflict (user_id) do nothing;

    if p_currency = 'crystals' then
        if p_amount < 0 then
            update public.wallet_balances
            set crystals = crystals + p_amount, updated_at = now()
            where user_id = p_user and crystals + p_amount >= 0
            returning crystals into v_balance;
            if not found then
                raise exception 'insufficient funds' using errcode = 'P0001';
            end if;
        else
            update public.wallet_balances
            set crystals = crystals + p_amount, updated_at = now()
            where user_id = p_user
            returning crystals into v_balance;
        end if;
    else
        if p_amount < 0 then
            update public.wallet_balances
            set coins = coins + p_amount, updated_at = now()
            where user_id = p_user and coins + p_amount >= 0
            returning coins into v_balance;
            if not found then
                raise exception 'insufficient funds' using errcode = 'P0001';
            end if;
        else
            update public.wallet_balances
            set coins = coins + p_amount, updated_at = now()
            where user_id = p_user
            returning coins into v_balance;
        end if;
    end if;

    insert into public.wallet_transactions (user_id, currency, amount, reason, reference_id, balance_after, idempotency_key)
    values (p_user, p_currency, p_amount, p_reason, p_reference, v_balance, p_idempotency);

    return v_balance;
end;
$$;

create or replace function public._add_diary(
    p_beast uuid,
    p_district uuid,
    p_type text,
    p_title jsonb,
    p_body jsonb default '{}'::jsonb,
    p_illustration text default null,
    p_payload jsonb default '{}'::jsonb
)
returns uuid
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_id uuid;
begin
    insert into public.beast_diary_entries (beast_id, district_id, event_type, title, body, illustration_key, payload)
    values (p_beast, p_district, p_type, coalesce(p_title, '{}'::jsonb), coalesce(p_body, '{}'::jsonb), p_illustration, coalesce(p_payload, '{}'::jsonb))
    returning id into v_id;
    return v_id;
end;
$$;

create or replace function public._enqueue_notification(
    p_user uuid,
    p_kind text,
    p_title jsonb,
    p_body jsonb default '{}'::jsonb,
    p_payload jsonb default '{}'::jsonb
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
    if p_user is null then
        return;
    end if;
    if exists (
        select 1 from public.notifications
        where user_id = p_user and kind = p_kind and payload = coalesce(p_payload, '{}'::jsonb)
          and created_at > now() - interval '1 minute'
    ) then
        return;
    end if;
    insert into public.notifications (user_id, kind, title, body, payload)
    values (p_user, p_kind, coalesce(p_title, '{}'::jsonb), coalesce(p_body, '{}'::jsonb), coalesce(p_payload, '{}'::jsonb));
end;
$$;

create or replace function public._ensure_egg(p_district uuid)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
    insert into public.district_eggs (district_id, threshold)
    values (p_district, (select egg_threshold from public.districts where id = p_district))
    on conflict (district_id) do nothing;
end;
$$;

create or replace function public._voting_json(p_district uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_session public.district_voting_sessions;
    v_candidates jsonb;
    v_my uuid;
begin
    select * into v_session
    from public.district_voting_sessions
    where district_id = p_district and status = 'active'
    order by created_at desc
    limit 1;

    if v_session.id is null then
        return jsonb_build_object(
            'district_id', p_district,
            'session', null,
            'candidates', '[]'::jsonb,
            'my_vote_species_id', null
        );
    end if;

    select species_id into v_my
    from public.species_votes
    where session_id = v_session.id and user_id = auth.uid();

    select coalesce(jsonb_agg(
        jsonb_build_object(
            'species', public._species_json(sp),
            'votes', coalesce(vc.cnt, 0),
            'is_my_vote', coalesce(vc.my_vote, false)
        )
        order by coalesce(vc.cnt, 0) desc, sp.code
    ), '[]'::jsonb)
    into v_candidates
    from public.beast_species sp
    left join (
        select sv.species_id,
               count(*)::integer as cnt,
               bool_or(sv.user_id = auth.uid()) as my_vote
        from public.species_votes sv
        where sv.session_id = v_session.id
        group by sv.species_id
    ) vc on vc.species_id = sp.id
    where sp.is_active;

    return jsonb_build_object(
        'district_id', p_district,
        'session', jsonb_build_object(
            'id', v_session.id,
            'district_id', v_session.district_id,
            'status', v_session.status,
            'starts_at', v_session.starts_at,
            'ends_at', v_session.ends_at,
            'winner_species_id', v_session.winner_species_id
        ),
        'candidates', v_candidates,
        'my_vote_species_id', v_my
    );
end;
$$;

create or replace function public._task_json(
    p public.tasks,
    p_user uuid,
    p_district uuid,
    p_beast_level integer
)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_utc_date date := (now() at time zone 'utc')::date;
    v_week_start date := date_trunc('week', now() at time zone 'utc')::date;
    v_sub public.task_submissions;
    v_status text := 'available';
    v_collective jsonb := null;
    v_dt public.district_tasks;
begin
    select * into v_sub
    from public.task_submissions s
    where s.user_id = p_user
      and s.task_id = p.id
      and s.status in ('pending', 'approved', 'rejected')
      and case p.scope
              when 'daily' then (s.created_at at time zone 'utc')::date = v_utc_date
              when 'group' then (s.created_at at time zone 'utc')::date = v_utc_date
              when 'weekly' then (s.created_at at time zone 'utc')::date >= v_week_start
              when 'seasonal' then true
              when 'event' then (p.starts_at is null or s.created_at >= p.starts_at)
                            and (p.ends_at is null or s.created_at < p.ends_at)
              else true
          end
    order by s.created_at desc
    limit 1;

    if v_sub.id is not null then
        v_status := v_sub.status;
    end if;

    if p.scope = 'group' and p_district is not null then
        select * into v_dt
        from public.district_tasks
        where district_id = p_district and task_id = p.id and period_start = v_week_start
        limit 1;
        if v_dt.id is not null then
            v_collective := jsonb_build_object(
                'district_task_id', v_dt.id,
                'progress', v_dt.progress,
                'target', v_dt.target_value,
                'status', v_dt.status,
                'completed_at', v_dt.completed_at,
                'period_end', (v_dt.period_end + time '23:59:59')::timestamptz
            );
        end if;
    end if;

    return jsonb_build_object(
        'id', p.id,
        'code', p.code,
        'category', p.category,
        'scope', p.scope,
        'title', p.title,
        'description', p.description,
        'instructions', p.instructions,
        'verification_type', p.verification_type,
        'target_value', p.target_value,
        'unit', p.unit,
        'xp_reward', p.xp_reward,
        'coin_reward', p.coin_reward,
        'icon_key', p.icon_key,
        'min_level', p.min_level,
        'is_active', p.is_active,
        'starts_at', p.starts_at,
        'ends_at', p.ends_at,
        'user_state', jsonb_build_object(
            'status', v_status,
            'submission_id', v_sub.id,
            'submitted_at', v_sub.created_at,
            'rejection_reason', v_sub.rejection_reason
        ),
        'collective', v_collective
    );
end;
$$;

create or replace function public._check_district_achievements(p_district uuid)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_total_xp integer;
    v_members integer;
begin
    select total_xp into v_total_xp from public.districts where id = p_district;
    select count(*)::integer into v_members from public.district_members where district_id = p_district and left_at is null;

    insert into public.district_achievements (district_id, achievement_id)
    select p_district, a.id
    from public.achievements a
    where a.is_active
      and (
          (a.code = 'district_xp_500' and coalesce(v_total_xp, 0) >= 500)
          or (a.code = 'district_xp_2000' and coalesce(v_total_xp, 0) >= 2000)
          or (a.code = 'district_xp_10000' and coalesce(v_total_xp, 0) >= 10000)
          or (a.code = 'first_hatch' and exists (select 1 from public.beasts b where b.district_id = p_district))
          or (a.code = 'ten_members' and v_members >= 10)
          or (a.code = 'fifty_members' and v_members >= 50)
          or (a.code = 'beast_level_5' and exists (select 1 from public.beasts b where b.district_id = p_district and b.level >= 5))
          or (a.code = 'beast_level_10' and exists (select 1 from public.beasts b where b.district_id = p_district and b.level >= 10))
      )
    on conflict (district_id, achievement_id) do nothing;
end;
$$;

create or replace function public._apply_beast_xp(p_district uuid, p_xp integer, p_actor uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    b public.beasts;
    v_level integer;
    v_xp integer;
    v_stage text;
    v_leveled boolean := false;
    v_stage_up boolean := false;
begin
    select * into b from public.beasts where district_id = p_district for update;
    if b.id is null then
        return jsonb_build_object(
            'beast_level', 1,
            'beast_stage', 'baby',
            'leveled_up', false,
            'stage_up', false
        );
    end if;

    v_level := b.level;
    v_xp := b.xp + greatest(coalesce(p_xp, 0), 0);

    while v_xp >= public.xp_to_next_level(v_level) loop
        v_xp := v_xp - public.xp_to_next_level(v_level);
        v_level := v_level + 1;
        v_leveled := true;
    end loop;

    v_stage := public.beast_stage_for_level(v_level);
    if v_stage <> b.stage then
        v_stage_up := true;
    end if;

    update public.beasts
    set level = v_level, xp = v_xp, stage = v_stage, updated_at = now()
    where id = b.id;

    if v_leveled then
        insert into public.beast_events (beast_id, type, payload)
        values (b.id, 'level_up', jsonb_build_object('level', v_level));

        perform public._add_diary(
            b.id, p_district, 'level_up',
            public._localized('Зверь вырос!', 'Maxluq o‘sdi!', 'The beast grew!'),
            jsonb_build_object(
                'ru', 'Зверь достиг уровня ' || v_level,
                'uz', 'Maxluq ' || v_level || '-darajaga chiqdi',
                'en', 'The beast reached level ' || v_level
            ),
            'level_up',
            jsonb_build_object('level', v_level)
        );

        perform public._enqueue_notification(
            p_actor, 'beast_level_up',
            public._localized('Новый уровень зверя', 'Maxluqning yangi darajasi', 'Beast level up'),
            jsonb_build_object(
                'ru', 'Зверь вашего района достиг уровня ' || v_level,
                'uz', 'Tumaningiz maxluqi ' || v_level || '-darajaga chiqdi',
                'en', 'Your district beast reached level ' || v_level
            ),
            jsonb_build_object('district_id', p_district, 'level', v_level)
        );
    end if;

    if v_stage_up then
        insert into public.beast_events (beast_id, type, payload)
        values (b.id, 'stage_up', jsonb_build_object('stage', v_stage));

        perform public._add_diary(
            b.id, p_district, 'stage_up',
            public._localized('Новая стадия', 'Yangi bosqich', 'New stage'),
            public._localized('Зверь перешёл на следующую стадию развития.', 'Maxluq rivojlanishning keyingi bosqichiga o‘tdi.', 'The beast moved to the next stage of growth.'),
            'stage_up',
            jsonb_build_object('stage', v_stage)
        );

        perform public._enqueue_notification(
            p_actor, 'beast_stage_up',
            public._localized('Зверь повзрослел', 'Maxluq ulg‘aydi', 'The beast evolved'),
            public._localized('Зверь вашего района перешёл на новую стадию.', 'Tumaningiz maxluqi yangi bosqichga o‘tdi.', 'Your district beast entered a new stage.'),
            jsonb_build_object('district_id', p_district, 'stage', v_stage)
        );
    end if;

    return jsonb_build_object(
        'beast_level', v_level,
        'beast_stage', v_stage,
        'leveled_up', v_leveled,
        'stage_up', v_stage_up
    );
end;
$$;

create or replace function public._submission_result_json(p_submission_id uuid)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'submission', public._submission_json(s),
        'auto_approved', s.auto_approved,
        'xp_awarded', s.xp_awarded,
        'coins_awarded', s.coins_awarded,
        'beast_level', coalesce(s.beast_level_after, 1),
        'beast_stage', coalesce(s.beast_stage_after, 'baby'),
        'leveled_up', s.leveled_up,
        'stage_up', s.stage_up,
        'collective_completed', s.collective_completed,
        'message_key', null
    )
    from public.task_submissions s
    where s.id = p_submission_id;
$$;

create or replace function public._apply_task_rewards(p_submission_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    s public.task_submissions;
    t public.tasks;
    v_xp integer;
    v_coins integer;
    v_reward public.task_rewards;
    v_dt public.district_tasks;
    v_beast jsonb;
    v_collective_completed boolean := false;
    v_day date := (now() at time zone 'utc')::date;
    v_beast_id uuid;
    v_type public.beast_diary_entries;
begin
    select * into s from public.task_submissions where id = p_submission_id for update;
    if s.id is null then
        raise exception 'submission not found' using errcode = 'P0001';
    end if;

    if s.status = 'approved' then
        return jsonb_build_object(
            'xp_awarded', s.xp_awarded,
            'coins_awarded', s.coins_awarded,
            'beast_level', coalesce(s.beast_level_after, 1),
            'beast_stage', coalesce(s.beast_stage_after, 'baby'),
            'leveled_up', s.leveled_up,
            'stage_up', s.stage_up,
            'collective_completed', s.collective_completed
        );
    end if;

    select * into t from public.tasks where id = s.task_id;
    v_xp := coalesce(t.xp_reward, 0);
    v_coins := coalesce(t.coin_reward, 0);

    for v_reward in select * from public.task_rewards where task_id = t.id loop
        if v_reward.kind = 'xp' then
            v_xp := v_xp + v_reward.amount;
        elsif v_reward.kind = 'coins' then
            v_coins := v_coins + v_reward.amount;
        elsif v_reward.kind = 'item' and v_reward.item_id is not null then
            insert into public.user_inventory (user_id, item_id, source)
            values (s.user_id, v_reward.item_id, 'task_reward')
            on conflict (user_id, item_id)
            do update set quantity = public.user_inventory.quantity + 1;
        end if;
    end loop;

    if v_coins > 0 then
        perform public._add_wallet(s.user_id, 'coins', v_coins, 'task_reward', s.id, 'task-coins-' || s.id::text);
    end if;

    update public.districts
    set total_xp = total_xp + greatest(v_xp, 0),
        level = public.district_level_for_xp(total_xp + greatest(v_xp, 0)),
        updated_at = now()
    where id = s.district_id;

    v_beast := public._apply_beast_xp(s.district_id, v_xp, s.user_id);

    if s.district_task_id is not null then
        select * into v_dt from public.district_tasks where id = s.district_task_id for update;
        if v_dt.id is not null and v_dt.status = 'active' then
            update public.district_tasks
            set progress = progress + 1,
                status = case when progress + 1 >= target_value then 'completed' else 'active' end,
                completed_at = case when progress + 1 >= target_value then now() else completed_at end
            where id = v_dt.id;

            if v_dt.progress + 1 >= v_dt.target_value then
                v_collective_completed := true;

                insert into public.notifications (user_id, kind, title, body, payload)
                select m.user_id, 'collective_completed',
                       public._localized('Общая цель выполнена!', 'Umumiy maqsad bajarildi!', 'Collective goal completed!'),
                       public._localized('Район справился с общим заданием.', 'Tuman umumiy vazifani bajardi.', 'Your district completed a collective task.'),
                       jsonb_build_object('district_task_id', v_dt.id)
                from public.district_members m
                where m.district_id = s.district_id and m.left_at is null;

                select id into v_beast_id from public.beasts where district_id = s.district_id;
                if v_beast_id is not null then
                    perform public._add_diary(
                        v_beast_id, s.district_id, 'collective_completed',
                        public._localized('Общая победа', 'Umumiy g‘alaba', 'Collective victory'),
                        public._localized('Район завершил общее задание.', 'Tuman umumiy vazifani tugatdi.', 'The district finished a collective task.'),
                        'collective',
                        jsonb_build_object('district_task_id', v_dt.id)
                    );
                end if;
            end if;
        end if;
    end if;

    insert into public.district_daily_stats (district_id, stat_date, active_users, submissions, approved_tasks, xp_gained, coins_earned)
    values (s.district_id, v_day, 0, 1, 1, greatest(v_xp, 0), v_coins)
    on conflict (district_id, stat_date) do update set
        submissions = public.district_daily_stats.submissions + 1,
        approved_tasks = public.district_daily_stats.approved_tasks + 1,
        xp_gained = public.district_daily_stats.xp_gained + greatest(v_xp, 0),
        coins_earned = public.district_daily_stats.coins_earned + v_coins;

    insert into public.user_contributions (user_id, district_id, contrib_date, xp, tasks_completed, coins)
    values (s.user_id, s.district_id, v_day, greatest(v_xp, 0), 1, v_coins)
    on conflict (user_id, district_id, contrib_date) do update set
        xp = public.user_contributions.xp + greatest(v_xp, 0),
        tasks_completed = public.user_contributions.tasks_completed + 1,
        coins = public.user_contributions.coins + v_coins;

    update public.district_daily_stats
    set active_users = (
        select count(*)::integer from public.user_contributions uc
        where uc.district_id = s.district_id and uc.contrib_date = v_day
    )
    where district_id = s.district_id and stat_date = v_day;

    update public.district_members
    set contribution_xp = contribution_xp + greatest(v_xp, 0)
    where district_id = s.district_id and user_id = s.user_id and left_at is null;

    update public.task_submissions
    set status = 'approved',
        xp_awarded = v_xp,
        coins_awarded = v_coins,
        reviewed_at = coalesce(reviewed_at, now()),
        leveled_up = coalesce((v_beast ->> 'leveled_up')::boolean, false),
        stage_up = coalesce((v_beast ->> 'stage_up')::boolean, false),
        collective_completed = v_collective_completed,
        beast_level_after = (v_beast ->> 'beast_level')::integer,
        beast_stage_after = v_beast ->> 'beast_stage'
    where id = s.id;

    perform public._check_district_achievements(s.district_id);

    return jsonb_build_object(
        'xp_awarded', v_xp,
        'coins_awarded', v_coins,
        'beast_level', (v_beast ->> 'beast_level')::integer,
        'beast_stage', v_beast ->> 'beast_stage',
        'leveled_up', coalesce((v_beast ->> 'leveled_up')::boolean, false),
        'stage_up', coalesce((v_beast ->> 'stage_up')::boolean, false),
        'collective_completed', v_collective_completed
    );
end;
$$;

create or replace function public._beast_detail_json(p_district uuid)
returns jsonb
language sql
stable
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'beast', (select public._beast_json(b) from public.beasts b where b.district_id = p_district),
        'recent_diary', coalesce((
            select jsonb_agg(public._diary_json(x) order by x.created_at desc)
            from (
                select * from public.beast_diary_entries d
                where d.district_id = p_district
                order by d.created_at desc
                limit 10
            ) x
        ), '[]'::jsonb),
        'equipped_items', coalesce((
            select jsonb_agg(public._inventory_item_json(ui))
            from public.user_inventory ui
            join public.catalog_items ci on ci.id = ui.item_id
            where ui.user_id = auth.uid() and ui.equipped and ci.category in ('skin', 'accessory', 'effect')
        ), '[]'::jsonb)
    );
$$;

create or replace function public._event_json(p public.events, p_district uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_progress integer;
    v_joined boolean;
    v_claimed boolean;
    v_district_score integer;
    v_rank integer;
begin
    select coalesce(sum(xp_awarded), 0) into v_progress
    from public.task_submissions
    where user_id = v_uid and status = 'approved' and created_at >= p.starts_at and created_at < p.ends_at;

    select exists (
        select 1 from public.event_participants where event_id = p.id and user_id = v_uid
    ) into v_joined;

    select exists (
        select 1 from public.event_participants where event_id = p.id and user_id = v_uid and reward_claimed_at is not null
    ) into v_claimed;

    select coalesce(sum(xp_awarded), 0) into v_district_score
    from public.task_submissions
    where district_id = p_district and status = 'approved' and created_at >= p.starts_at and created_at < p.ends_at;

    select rank into v_rank
    from public.event_results
    where event_id = p.id and district_id = p_district
    limit 1;

    return jsonb_build_object(
        'id', p.id,
        'code', p.code,
        'type', p.type,
        'title', p.title,
        'description', p.description,
        'starts_at', p.starts_at,
        'ends_at', p.ends_at,
        'goal_type', p.goal_type,
        'goal_target', p.goal_target,
        'reward_coins', coalesce((p.reward ->> 'coins')::integer, 0),
        'reward_xp', coalesce((p.reward ->> 'xp')::integer, 0),
        'joined', v_joined,
        'progress', v_progress,
        'district_score', v_district_score,
        'district_rank', v_rank,
        'reward_claimed', v_claimed
    );
end;
$$;

-- ---------------------------------------------------------------------------
-- Context, profile & onboarding RPCs
-- ---------------------------------------------------------------------------

create or replace function public.get_my_context()
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    p public.profiles;
    v_district public.districts;
    v_member public.district_members;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select * into p from public.profiles where id = v_uid;
    if p.id is null then
        raise exception 'profile not found' using errcode = 'P0001';
    end if;

    if p.district_id is not null then
        select * into v_district from public.districts where id = p.district_id;
        select * into v_member
        from public.district_members
        where user_id = v_uid and left_at is null
        order by joined_at desc
        limit 1;
    end if;

    return jsonb_build_object(
        'profile', public._profile_json(p),
        'settings', public._settings_json(v_uid),
        'wallet', public._wallet_json(v_uid),
        'district', case when v_district.id is null then null else public._district_json(v_district) end,
        'membership', case when v_member.id is null then null else jsonb_build_object(
            'district_id', v_member.district_id,
            'role', v_member.role,
            'joined_at', v_member.joined_at,
            'contribution_xp', v_member.contribution_xp
        ) end,
        'egg', case when p.district_id is null then null else public._egg_json(p.district_id) end,
        'voting', case when p.district_id is null then null else public._voting_json(p.district_id) end,
        'district_change_available_at', case when p.district_changed_at is null then null else p.district_changed_at + interval '30 days' end,
        'is_admin', (p.role = 'admin'),
        'onboarded', (p.onboarded_at is not null and p.district_id is not null)
    );
end;
$$;

create or replace function public.update_profile(
    p_username text default null,
    p_display_name text default null,
    p_avatar_url text default null,
    p_is_profile_public boolean default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_username text;
    v_display text;
    p public.profiles;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    if p_username is not null then
        v_username := lower(btrim(p_username));
        if v_username !~ '^[a-z0-9_]{3,20}$' then
            raise exception 'invalid username: 3-20 characters a-z 0-9 _' using errcode = 'P0001';
        end if;
        if exists (select 1 from public.profiles where lower(username) = v_username and id <> v_uid) then
            raise exception 'username_taken' using errcode = 'P0001';
        end if;
    end if;

    if p_display_name is not null then
        v_display := btrim(p_display_name);
        if length(v_display) < 2 or length(v_display) > 40 then
            raise exception 'invalid display name: 2-40 characters' using errcode = 'P0001';
        end if;
    end if;

    if p_avatar_url is not null and length(p_avatar_url) > 500 then
        raise exception 'invalid avatar url' using errcode = 'P0001';
    end if;

    begin
        update public.profiles
        set username = coalesce(v_username, username),
            display_name = coalesce(v_display, display_name),
            avatar_url = coalesce(p_avatar_url, avatar_url),
            is_profile_public = coalesce(p_is_profile_public, is_profile_public),
            onboarded_at = coalesce(
                onboarded_at,
                case when coalesce(v_username, username) is not null then now() else null end
            )
        where id = v_uid
        returning * into p;
    exception
        when unique_violation then
            raise exception 'username_taken' using errcode = 'P0001';
    end;

    return public._profile_json(p);
end;
$$;

create or replace function public.update_settings(
    p_language text default null,
    p_theme text default null,
    p_graphics_mode text default null,
    p_notifications jsonb default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    if p_language is not null and p_language not in ('ru', 'uz', 'en') then
        raise exception 'invalid language' using errcode = 'P0001';
    end if;
    if p_theme is not null and p_theme not in ('system', 'light', 'dark') then
        raise exception 'invalid theme' using errcode = 'P0001';
    end if;
    if p_graphics_mode is not null and p_graphics_mode not in ('high', 'balanced', 'performance') then
        raise exception 'invalid graphics mode' using errcode = 'P0001';
    end if;

    insert into public.user_settings (user_id) values (v_uid)
    on conflict (user_id) do nothing;

    update public.user_settings
    set language = coalesce(p_language, language),
        theme = coalesce(p_theme, theme),
        graphics_mode = coalesce(p_graphics_mode, graphics_mode),
        notifications = coalesce(p_notifications, notifications)
    where user_id = v_uid;

    return public._settings_json(v_uid);
end;
$$;

create or replace function public.search_districts(p_query text)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_query text := lower(btrim(coalesce(p_query, '')));
    v_like text;
    v_result jsonb;
begin
    if auth.uid() is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    if length(v_query) < 2 then
        return '[]'::jsonb;
    end if;
    v_like := '%' || v_query || '%';

    select coalesce(jsonb_agg(t.j), '[]'::jsonb) into v_result
    from (
        select public._district_json(d) as j
        from public.districts d
        where d.is_active and d.deleted_at is null
          and (
              lower(coalesce(d.names ->> 'ru', '')) like v_like
              or lower(coalesce(d.names ->> 'uz', '')) like v_like
              or lower(coalesce(d.names ->> 'en', '')) like v_like
              or lower(d.slug) like v_like
          )
        order by d.level desc, coalesce(d.names ->> 'ru', d.slug)
        limit 50
    ) t;

    return v_result;
end;
$$;

create or replace function public.join_district(p_district_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    p public.profiles;
    d public.districts;
    v_old uuid;
    v_member public.district_members;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select * into p from public.profiles where id = v_uid;
    if p.id is null then
        raise exception 'profile not found' using errcode = 'P0001';
    end if;

    select * into d from public.districts where id = p_district_id and is_active and deleted_at is null;
    if d.id is null then
        raise exception 'district not found' using errcode = 'P0001';
    end if;

    v_old := p.district_id;

    if v_old = p_district_id then
        select * into v_member
        from public.district_members
        where user_id = v_uid and district_id = p_district_id and left_at is null
        limit 1;
        if v_member.id is not null then
            return jsonb_build_object(
                'district', public._district_json(d),
                'egg', public._egg_json(p_district_id),
                'voting', public._voting_json(p_district_id),
                'changed_from_district_id', null,
                'next_change_available_at', case when p.district_changed_at is null then null else p.district_changed_at + interval '30 days' end
            );
        end if;
    end if;

    if v_old is not null and v_old <> p_district_id then
        if p.district_changed_at is not null
           and now() < p.district_changed_at + interval '30 days'
           and p.role <> 'admin' then
            raise exception 'cooldown: district can be changed once every 30 days' using errcode = 'P0001';
        end if;

        update public.district_members
        set left_at = now()
        where user_id = v_uid and left_at is null;

        update public.district_eggs
        set progress = greatest(0, progress - 1)
        where district_id = v_old and hatched_at is null;
    end if;

    insert into public.district_members (district_id, user_id)
    values (p_district_id, v_uid);

    perform public._ensure_egg(p_district_id);

    update public.district_eggs
    set progress = progress + 1
    where district_id = p_district_id and hatched_at is null;

    update public.profiles
    set district_id = p_district_id,
        district_changed_at = case when v_old is distinct from p_district_id then now() else district_changed_at end,
        onboarded_at = coalesce(onboarded_at, now())
    where id = v_uid
    returning * into p;

    if not exists (select 1 from public.beasts where district_id = p_district_id)
       and not exists (select 1 from public.district_voting_sessions where district_id = p_district_id and status = 'active')
       and exists (select 1 from public.district_eggs where district_id = p_district_id and progress >= threshold) then
        insert into public.district_voting_sessions (district_id) values (p_district_id);
    end if;

    perform public._check_district_achievements(p_district_id);

    return jsonb_build_object(
        'district', public._district_json(d),
        'egg', public._egg_json(p_district_id),
        'voting', public._voting_json(p_district_id),
        'changed_from_district_id', case when v_old is distinct from p_district_id then v_old else null end,
        'next_change_available_at', p.district_changed_at + interval '30 days'
    );
end;
$$;

create or replace function public.get_district(p_district_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    d public.districts;
begin
    if auth.uid() is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    select * into d from public.districts where id = p_district_id and deleted_at is null;
    if d.id is null then
        raise exception 'district not found' using errcode = 'P0001';
    end if;
    return jsonb_build_object(
        'district', public._district_json(d),
        'beast', (select public._beast_json(b) from public.beasts b where b.district_id = p_district_id),
        'achievements', coalesce((
            select jsonb_agg(jsonb_build_object('id', a.id, 'code', a.code, 'title', a.title, 'description', a.description, 'icon_key', a.icon_key, 'unlocked_at', da.unlocked_at) order by a.code)
            from public.achievements a
            left join public.district_achievements da on da.achievement_id = a.id and da.district_id = p_district_id
            where a.is_active
        ), '[]'::jsonb),
        'recent_diary', coalesce((
            select jsonb_agg(public._diary_json(x) order by x.created_at desc)
            from (select * from public.beast_diary_entries where district_id = p_district_id order by created_at desc limit 10) x
        ), '[]'::jsonb)
    );
end;
$$;

create or replace function public.get_guest_district(p_district_id uuid)
returns jsonb
language sql
security definer
set search_path = public, pg_temp
as $$
    select public.get_district(p_district_id);
$$;

-- ---------------------------------------------------------------------------
-- Dashboard, beast, voting
-- ---------------------------------------------------------------------------

create or replace function public.get_home_dashboard(p_district_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    d public.districts;
    b public.beasts;
    v_role text;
    v_level integer;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select * into d from public.districts where id = p_district_id and deleted_at is null;
    if d.id is null then
        raise exception 'district not found' using errcode = 'P0001';
    end if;

    select * into b from public.beasts where district_id = p_district_id;
    v_level := coalesce(b.level, 1);

    select m.role into v_role
    from public.district_members m
    where m.district_id = p_district_id and m.user_id = v_uid and m.left_at is null
    limit 1;

    return jsonb_build_object(
        'district', public._district_json(d),
        'beast', case when b.id is null then null else public._beast_json(b) end,
        'egg', public._egg_json(p_district_id),
        'voting', public._voting_json(p_district_id),
        'members_count', (select count(*)::integer from public.district_members where district_id = p_district_id and left_at is null),
        'active_today', coalesce((
            select active_users from public.district_daily_stats
            where district_id = p_district_id and stat_date = (now() at time zone 'utc')::date
        ), 0),
        'recent_diary', coalesce((
            select jsonb_agg(public._diary_json(x) order by x.created_at desc)
            from (
                select * from public.beast_diary_entries
                where district_id = p_district_id
                order by created_at desc
                limit 10
            ) x
        ), '[]'::jsonb),
        'current_goal', (
            select public._task_json(t, v_uid, p_district_id, v_level)
            from public.district_tasks dt
            join public.tasks t on t.id = dt.task_id
            where dt.district_id = p_district_id and dt.status = 'active'
            order by dt.created_at desc
            limit 1
        ),
        'top_contributors', coalesce((
            select jsonb_agg(jsonb_build_object(
                'user_id', x.user_id,
                'display_name', x.display_name,
                'avatar_url', x.avatar_url,
                'xp', x.xp
            ))
            from (
                select uc.user_id, p.display_name, p.avatar_url, uc.xp
                from public.user_contributions uc
                join public.profiles p on p.id = uc.user_id
                where uc.district_id = p_district_id
                  and uc.contrib_date = (now() at time zone 'utc')::date
                  and p.is_profile_public and p.deleted_at is null
                order by uc.xp desc
                limit 3
            ) x
        ), '[]'::jsonb),
        'viewer_role', v_role,
        'viewer_is_member', (v_role is not null),
        'tasks_available_count', (
            select count(*)::integer from public.tasks t
            where t.is_active
              and (t.starts_at is null or t.starts_at <= now())
              and (t.ends_at is null or t.ends_at > now())
              and t.min_level <= v_level
              and t.scope <> 'event'
        ),
        'updated_at', now()
    );
end;
$$;

create or replace function public.get_beast(p_district_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
begin
    if auth.uid() is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    return public._beast_detail_json(p_district_id);
end;
$$;

create or replace function public.get_voting(p_district_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
begin
    if auth.uid() is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    return public._voting_json(p_district_id);
end;
$$;

create or replace function public.ensure_voting_session(p_district_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
    if auth.uid() is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    perform public._ensure_egg(p_district_id);

    if exists (select 1 from public.beasts where district_id = p_district_id) then
        return public._voting_json(p_district_id);
    end if;

    if not exists (
        select 1 from public.district_voting_sessions
        where district_id = p_district_id and status = 'active'
    ) and exists (
        select 1 from public.district_eggs
        where district_id = p_district_id and progress >= threshold
    ) then
        insert into public.district_voting_sessions (district_id) values (p_district_id)
        on conflict do nothing;
    end if;

    return public._voting_json(p_district_id);
end;
$$;

create or replace function public.cast_vote(p_session_id uuid, p_species_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    s public.district_voting_sessions;
    v_district uuid;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select * into s from public.district_voting_sessions where id = p_session_id;
    if s.id is null then
        raise exception 'voting not found' using errcode = 'P0001';
    end if;
    if s.status <> 'active' or s.ends_at <= now() then
        raise exception 'voting closed' using errcode = 'P0001';
    end if;

    select district_id into v_district from public.profiles where id = v_uid;
    if v_district is distinct from s.district_id then
        raise exception 'not a member of this district' using errcode = 'P0001';
    end if;

    if not exists (select 1 from public.beast_species where id = p_species_id and is_active) then
        raise exception 'species not found' using errcode = 'P0001';
    end if;

    insert into public.species_votes (session_id, user_id, species_id)
    values (p_session_id, v_uid, p_species_id)
    on conflict (session_id, user_id)
    do update set species_id = excluded.species_id, created_at = now();

    return public._voting_json(s.district_id);
end;
$$;

create or replace function public.finalize_voting(p_session_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    s public.district_voting_sessions;
    v_winner uuid;
    sp public.beast_species;
    b public.beasts;
    v_seed text;
    v_temperament text;
    v_existing uuid;
begin
    select * into s from public.district_voting_sessions where id = p_session_id for update;
    if s.id is null then
        raise exception 'voting not found' using errcode = 'P0001';
    end if;

    if s.status <> 'active' then
        return public._beast_detail_json(s.district_id);
    end if;

    if now() < s.ends_at and auth.uid() is not null and not public.is_moderator() then
        raise exception 'voting not finished' using errcode = 'P0001';
    end if;

    select species_id into v_winner
    from (
        select sv.species_id, count(*) as cnt
        from public.species_votes sv
        where sv.session_id = s.id
        group by sv.species_id
    ) v
    order by v.cnt desc, md5(v.species_id::text || s.id::text)
    limit 1;

    if v_winner is null then
        select id into v_winner
        from public.beast_species
        where is_active
        order by md5(id::text || s.id::text)
        limit 1;
    end if;

    if v_winner is null then
        raise exception 'no species available' using errcode = 'P0001';
    end if;

    select * into sp from public.beast_species where id = v_winner;

    update public.district_voting_sessions
    set status = 'completed', winner_species_id = v_winner
    where id = s.id;

    update public.district_eggs
    set hatched_at = coalesce(hatched_at, now())
    where district_id = s.district_id;

    select id into v_existing from public.beasts where district_id = s.district_id;
    if v_existing is null then
        insert into public.beasts (district_id, species_id, name, level, xp, stage, mood, energy)
        values (s.district_id, v_winner, '', 1, 0, 'baby', 85, 85)
        returning * into b;

        v_seed := md5(s.id::text || v_winner::text);
        v_temperament := (array['balanced', 'curious', 'calm', 'playful', 'brave', 'wise'])[
            1 + (abs(hashtext(v_seed)) % 6)
        ];

        insert into public.beast_dna (beast_id, genes, seed)
        values (
            b.id,
            jsonb_build_object(
                'primary_color', coalesce(sp.palette ->> 'primary', '#3F7D5B'),
                'secondary_color', coalesce(sp.palette ->> 'secondary', '#E7B75B'),
                'accent_color', coalesce(sp.palette ->> 'accent', '#F4E3C1'),
                'pattern', coalesce(sp.traits ->> 'pattern', 'plain'),
                'eye_shape', coalesce(sp.traits ->> 'eyes', 'round'),
                'horn_type', coalesce(sp.traits ->> 'horn', 'none'),
                'tail_type', coalesce(sp.traits ->> 'tail', 'short'),
                'ear_type', coalesce(sp.traits ->> 'ears', 'round'),
                'aura', coalesce(sp.palette ->> 'glow', '#8BD3A8'),
                'temperament', v_temperament,
                'size', 1.0
            ),
            v_seed
        );

        insert into public.beast_events (beast_id, type, payload)
        values (b.id, 'hatched', jsonb_build_object('species_id', v_winner, 'session_id', s.id));

        perform public._add_diary(
            b.id, s.district_id, 'hatched',
            public._localized('Зверь вылупился!', 'Maxluq tug‘ildi!', 'The beast hatched!'),
            jsonb_build_object(
                'ru', 'Из яйца появился ' || coalesce(sp.names ->> 'ru', sp.code),
                'uz', 'Tuxumdan ' || coalesce(sp.names ->> 'uz', sp.code) || ' chiqdi',
                'en', 'A ' || coalesce(sp.names ->> 'en', sp.code) || ' hatched from the egg'
            ),
            'hatched',
            jsonb_build_object('species_id', v_winner, 'session_id', s.id)
        );

        insert into public.notifications (user_id, kind, title, body, payload)
        select m.user_id, 'beast_hatched',
               public._localized('Зверь вылупился!', 'Maxluq tug‘ildi!', 'The beast hatched!'),
               jsonb_build_object(
                   'ru', 'В вашем районе появился ' || coalesce(sp.names ->> 'ru', sp.code),
                   'uz', 'Tumaningizda ' || coalesce(sp.names ->> 'uz', sp.code) || ' paydo bo‘ldi',
                   'en', 'A ' || coalesce(sp.names ->> 'en', sp.code) || ' appeared in your district'
               ),
               jsonb_build_object('district_id', s.district_id, 'beast_id', b.id)
        from public.district_members m
        where m.district_id = s.district_id and m.left_at is null;

        perform public._check_district_achievements(s.district_id);
    end if;

    return public._beast_detail_json(s.district_id);
end;
$$;

create or replace function public.interact_with_beast(p_beast_id uuid, p_action text)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    b public.beasts;
    v_mood_delta integer;
    v_energy_delta integer;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select * into b from public.beasts where id = p_beast_id;
    if b.id is null then
        raise exception 'beast not found' using errcode = 'P0001';
    end if;

    if not exists (
        select 1 from public.district_members
        where district_id = b.district_id and user_id = v_uid and left_at is null
    ) then
        raise exception 'not a member of this district' using errcode = 'P0001';
    end if;

    v_mood_delta := case p_action when 'pet' then 4 when 'cheer' then 6 when 'wake' then 5 else null end;
    v_energy_delta := case p_action when 'pet' then 2 when 'cheer' then 3 when 'wake' then 8 else null end;
    if v_mood_delta is null then
        raise exception 'invalid action' using errcode = 'P0001';
    end if;

    perform public._consume_rate_limit(v_uid, 'beast_interact_day', 30, 86400);
    perform public._consume_rate_limit(v_uid, 'beast_interact_short', 1, 3);

    update public.beasts
    set mood = least(100, mood + v_mood_delta),
        energy = least(100, energy + v_energy_delta),
        last_interaction_at = now(),
        updated_at = now()
    where id = p_beast_id
    returning * into b;

    insert into public.beast_events (beast_id, type, payload)
    values (p_beast_id, p_action, jsonb_build_object('mood', b.mood, 'energy', b.energy));

    return jsonb_build_object(
        'reaction', p_action,
        'mood', b.mood,
        'energy', b.energy
    );
end;
$$;

create or replace function public.get_beast_diary(
    p_beast_id uuid,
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
    v_limit integer := least(greatest(coalesce(p_limit, 30), 1), 100);
    v_offset integer := greatest(coalesce(p_offset, 0), 0);
    v_total integer;
    v_entries jsonb;
begin
    if auth.uid() is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    select count(*)::integer into v_total from public.beast_diary_entries where beast_id = p_beast_id;

    select coalesce(jsonb_agg(public._diary_json(x) order by x.created_at desc), '[]'::jsonb)
    into v_entries
    from (
        select * from public.beast_diary_entries
        where beast_id = p_beast_id
        order by created_at desc
        limit v_limit offset v_offset
    ) x;

    return jsonb_build_object(
        'entries', v_entries,
        'total', v_total,
        'has_more', (v_offset + v_limit < v_total)
    );
end;
$$;
