-- Admin panel: achievements that follow their own condition, gifts for tasks, suspicious activity.

-- ---------------------------------------------------------------------------
-- Achievements. Until now only eight built-in codes could be unlocked, so an
-- achievement made in the admin panel did nothing. Now `condition` decides:
-- {"type": "beast_exists"} or {"type": "xp" | "members" | "beast_level" | "tasks", "value": 10}
-- ---------------------------------------------------------------------------

create or replace function public._check_district_achievements(p_district uuid)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_xp integer;
    v_members integer;
    v_beast_level integer;
    v_tasks integer;
begin
    select coalesce(total_xp, 0) into v_xp from public.districts where id = p_district;
    select count(*)::integer into v_members from public.district_members where district_id = p_district and left_at is null;
    select level into v_beast_level from public.beasts where district_id = p_district;
    select coalesce(sum(approved_tasks), 0)::integer into v_tasks from public.district_daily_stats where district_id = p_district;

    insert into public.district_achievements (district_id, achievement_id)
    select p_district, a.id
    from public.achievements a
    where a.is_active
      and case a.condition ->> 'type'
          when 'beast_exists' then v_beast_level is not null
          when 'xp' then v_xp >= (a.condition ->> 'value')::integer
          when 'members' then v_members >= (a.condition ->> 'value')::integer
          when 'beast_level' then v_beast_level >= (a.condition ->> 'value')::integer
          when 'tasks' then v_tasks >= (a.condition ->> 'value')::integer
          else false
      end
    on conflict (district_id, achievement_id) do nothing;
end;
$$;

-- A condition nobody can meet, or one that breaks the check above, must not be saved.
alter table public.achievements drop constraint if exists achievements_condition_check;
alter table public.achievements add constraint achievements_condition_check check (
    coalesce(
        condition ->> 'type' = 'beast_exists'
        or (condition ->> 'type' in ('xp', 'members', 'beast_level', 'tasks') and condition ->> 'value' ~ '^[1-9][0-9]{0,8}$'),
        false
    )
) not valid;

-- ---------------------------------------------------------------------------
-- Gifts for tasks: things from the shop that come with the XP and coins.
-- ---------------------------------------------------------------------------

create or replace function public.admin_set_task_gifts(p_task_id uuid, p_item_ids uuid[])
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_items uuid[] := array(select distinct i from unnest(coalesce(p_item_ids, '{}'::uuid[])) i where i is not null);
begin
    if v_uid is null or not public.is_admin() then
        raise exception 'forbidden' using errcode = '42501';
    end if;
    if not exists (select 1 from public.tasks where id = p_task_id) then
        raise exception 'task not found' using errcode = 'P0001';
    end if;
    if cardinality(v_items) > 5 then
        raise exception 'too many gifts' using errcode = 'P0001';
    end if;
    if (select count(*) from public.catalog_items where id = any (v_items)) <> cardinality(v_items) then
        raise exception 'item not found' using errcode = 'P0001';
    end if;

    delete from public.task_rewards where task_id = p_task_id and kind = 'item';
    insert into public.task_rewards (task_id, kind, amount, item_id)
    select p_task_id, 'item', 1, i from unnest(v_items) i;

    perform public._audit(v_uid, 'task.gifts', 'task', p_task_id, jsonb_build_object('items', to_jsonb(v_items)));
    return jsonb_build_object('task_id', p_task_id, 'items', to_jsonb(v_items));
end;
$$;

-- The resident hears about the gift: it goes straight into the inventory.
create or replace function public._announce_task_gift()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_name jsonb;
begin
    select name into v_name from public.catalog_items where id = new.item_id;
    perform public._enqueue_notification(
        new.user_id, 'gift',
        public._localized('Подарок за задание', 'Vazifa uchun sovg‘a', 'A gift for a task'),
        public._localized(
            coalesce(v_name ->> 'ru', '') || ' уже в инвентаре.',
            coalesce(v_name ->> 'uz', v_name ->> 'ru', '') || ' inventarda.',
            coalesce(v_name ->> 'en', v_name ->> 'ru', '') || ' is in your inventory.'
        ),
        jsonb_build_object('item_id', new.item_id)
    );
    return new;
end;
$$;

drop trigger if exists user_inventory_task_gift on public.user_inventory;
create trigger user_inventory_task_gift
    after insert on public.user_inventory
    for each row when (new.source = 'task_reward')
    execute function public._announce_task_gift();

-- ---------------------------------------------------------------------------
-- Suspicious activity. Every line is a reason to look, not a proof.
-- ---------------------------------------------------------------------------

create or replace function public.admin_suspicious_activity(p_days integer default 7)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_since timestamptz := now() - make_interval(days => least(greatest(coalesce(p_days, 7), 1), 90));
begin
    if v_uid is null or not public.is_moderator() then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    return (
        with subs as (
            select user_id, status, created_at,
                   lag(created_at, 4) over (partition by user_id order by created_at) as fifth_before
            from public.task_submissions
            where created_at >= v_since
        ),
        signals as (
            -- Five tasks handed in within two minutes: nobody does them that fast.
            select user_id, 'burst' as signal, count(*)::integer as amount, 3 as weight, max(created_at) as last_at
            from subs where created_at - fifth_before <= interval '2 minutes' group by user_id
            union all
            -- Photos and answers the moderators keep turning down.
            select user_id, 'rejected', count(*)::integer, 2, max(created_at)
            from subs where status = 'rejected' group by user_id having count(*) >= 3
            union all
            -- Far more experience in a day than the other active residents get.
            select c.user_id, 'xp_jump', max(c.xp)::integer, 2, max(c.contrib_date)::timestamptz
            from public.user_contributions c
            where c.contrib_date >= v_since::date
              and c.xp >= 300
              and c.xp > 5 * (
                  select percentile_cont(0.5) within group (order by o.xp)
                  from public.user_contributions o
                  where o.contrib_date >= v_since::date and o.xp > 0 and o.user_id <> c.user_id
              )
            group by c.user_id
            union all
            -- Several different people complained.
            select r.target_id, 'reports', count(distinct r.reporter_id)::integer, 2, max(r.created_at)
            from public.moderation_reports r
            where r.target_type = 'profile' and r.status <> 'dismissed' and r.created_at >= v_since
            group by r.target_id having count(distinct r.reporter_id) >= 2
            union all
            -- One proof of purchase after another that Google did not accept.
            select p.user_id, 'purchases', count(*)::integer, 3, max(p.created_at)
            from public.purchases p
            where p.status in ('failed', 'refunded') and p.created_at >= v_since
            group by p.user_id having count(*) >= 2
        ),
        people as (
            select s.user_id, sum(s.weight) as weight, max(s.last_at) as last_at,
                   jsonb_agg(jsonb_build_object('code', s.signal, 'amount', s.amount) order by s.weight desc, s.signal) as signals
            from signals s group by s.user_id
            order by sum(s.weight) desc, max(s.last_at) desc
            limit 100
        )
        select coalesce(jsonb_agg(jsonb_build_object(
            'user_id', p.user_id,
            'name', coalesce(nullif(pr.display_name, ''), pr.username),
            'mahalla', d.names ->> 'ru',
            'signals', p.signals,
            'last_at', p.last_at
        ) order by p.weight desc, p.last_at desc), '[]'::jsonb)
        from people p
        join public.profiles pr on pr.id = p.user_id
        left join public.districts d on d.id = pr.district_id
    );
end;
$$;

revoke execute on function
    public._announce_task_gift(),
    public._check_district_achievements(uuid),
    public.admin_set_task_gifts(uuid, uuid[]),
    public.admin_suspicious_activity(integer)
from public, anon, authenticated;
grant execute on function
    public.admin_set_task_gifts(uuid, uuid[]),
    public.admin_suspicious_activity(integer)
to authenticated;
