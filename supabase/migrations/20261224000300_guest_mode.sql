-- Mahalla Beast — guest mode: public district profile, guest-allowed events

alter table public.events
    add column if not exists guest_allowed boolean not null default false;

-- Existing installations: open the seasonal and special events to guests.
update public.events
set guest_allowed = true
where code in ('spring_navruz', 'mahalla_day');

-- ---------------------------------------------------------------------------
-- _event_json: include guest_allowed in every event payload
-- ---------------------------------------------------------------------------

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
        'reward_claimed', v_claimed,
        'guest_allowed', p.guest_allowed
    );
end;
$$;

-- ---------------------------------------------------------------------------
-- get_guest_district: sanitized public district profile for anon + authenticated.
-- No user identifiers, no profile data, only district-level aggregates and the
-- public beast/diary/achievements plus guest-allowed events.
-- ---------------------------------------------------------------------------

drop function if exists public.get_guest_district(uuid);

create function public.get_guest_district(p_district_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    d public.districts;
    v_uid uuid := auth.uid();
begin
    select * into d
    from public.districts
    where id = p_district_id and deleted_at is null and is_active;

    if d.id is null then
        raise exception 'district not found' using errcode = 'P0001';
    end if;

    return jsonb_build_object(
        'district', public._district_json(d),
        'egg', public._egg_json(p_district_id),
        'beast', (select public._beast_json(b) from public.beasts b where b.district_id = p_district_id),
        'achievements', coalesce((
            select jsonb_agg(jsonb_build_object(
                'id', a.id,
                'code', a.code,
                'title', a.title,
                'description', a.description,
                'icon_key', a.icon_key,
                'unlocked_at', da.unlocked_at
            ) order by a.code)
            from public.achievements a
            left join public.district_achievements da
                on da.achievement_id = a.id and da.district_id = p_district_id
            where a.is_active
        ), '[]'::jsonb),
        'recent_diary', coalesce((
            select jsonb_agg(public._diary_json(x) order by x.created_at desc)
            from (
                select * from public.beast_diary_entries
                where district_id = p_district_id
                order by created_at desc
                limit 20
            ) x
        ), '[]'::jsonb),
        'guest_events', coalesce((
            select jsonb_agg(public._event_json(e, p_district_id) order by e.starts_at)
            from public.events e
            where e.is_active
              and e.guest_allowed
              and e.ends_at > now() - interval '7 days'
              and e.starts_at < now() + interval '30 days'
        ), '[]'::jsonb),
        'viewer_is_member', (
            v_uid is not null
            and exists (select 1 from public.profiles p where p.id = v_uid and p.district_id = p_district_id)
        ),
        'is_guest_session', (v_uid is null)
    );
end;
$$;

revoke execute on function public.get_guest_district(uuid) from public;
grant execute on function public.get_guest_district(uuid) to anon, authenticated;

-- ---------------------------------------------------------------------------
-- admin_upsert_event: add p_guest_allowed
-- ---------------------------------------------------------------------------

drop function if exists public.admin_upsert_event(uuid, text, text, jsonb, jsonb, timestamptz, timestamptz, text, integer, jsonb, jsonb, boolean);

create function public.admin_upsert_event(
    p_id uuid default null,
    p_code text default null,
    p_type text default null,
    p_title jsonb default null,
    p_description jsonb default null,
    p_starts_at timestamptz default null,
    p_ends_at timestamptz default null,
    p_goal_type text default null,
    p_goal_target integer default null,
    p_reward jsonb default null,
    p_conditions jsonb default null,
    p_is_active boolean default null,
    p_guest_allowed boolean default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_id uuid;
    e public.events;
    v_district uuid;
begin
    if v_uid is null or not public.is_admin() then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    if p_id is null then
        if p_code is null or p_type is null or p_title is null or p_starts_at is null or p_ends_at is null then
            raise exception 'code, type, title, starts_at and ends_at are required' using errcode = 'P0001';
        end if;
        insert into public.events (
            code, type, title, description, starts_at, ends_at, goal_type, goal_target,
            reward, conditions, is_active, guest_allowed
        )
        values (
            p_code, p_type, p_title, coalesce(p_description, '{}'::jsonb), p_starts_at, p_ends_at,
            coalesce(p_goal_type, 'xp'), coalesce(p_goal_target, 1),
            coalesce(p_reward, '{"xp":0,"coins":0}'::jsonb), coalesce(p_conditions, '{}'::jsonb),
            coalesce(p_is_active, true), coalesce(p_guest_allowed, false)
        )
        returning id into v_id;
    else
        v_id := p_id;
        update public.events
        set code = coalesce(p_code, code),
            type = coalesce(p_type, type),
            title = coalesce(p_title, title),
            description = coalesce(p_description, description),
            starts_at = coalesce(p_starts_at, starts_at),
            ends_at = coalesce(p_ends_at, ends_at),
            goal_type = coalesce(p_goal_type, goal_type),
            goal_target = coalesce(p_goal_target, goal_target),
            reward = coalesce(p_reward, reward),
            conditions = coalesce(p_conditions, conditions),
            is_active = coalesce(p_is_active, is_active),
            guest_allowed = coalesce(p_guest_allowed, guest_allowed)
        where id = v_id;
        if not found then
            raise exception 'event not found' using errcode = 'P0001';
        end if;
    end if;

    select * into e from public.events where id = v_id;
    v_district := public.current_district_id();
    perform public._audit(v_uid, 'event.upsert', 'event', v_id, jsonb_build_object('code', e.code, 'guest_allowed', e.guest_allowed));
    return public._event_json(e, v_district);
end;
$$;

revoke execute on function public.admin_upsert_event(uuid, text, text, jsonb, jsonb, timestamptz, timestamptz, text, integer, jsonb, jsonb, boolean, boolean) from public, anon;
grant execute on function public.admin_upsert_event(uuid, text, text, jsonb, jsonb, timestamptz, timestamptz, text, integer, jsonb, jsonb, boolean, boolean) to authenticated;
grant execute on all functions in schema public to service_role;
