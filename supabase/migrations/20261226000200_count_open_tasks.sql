-- Mahalla Beast — count only the tasks the person can still do
--
-- Home says "N tasks available". The old count included tasks that were already done or sent for review in the
-- current period, so finishing a task changed nothing. Only tasks_available_count differs from the first version.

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
              and public._task_json(t, v_uid, p_district_id, v_level) -> 'user_state' ->> 'status' in ('available', 'rejected')
        ),
        'updated_at', now()
    );
end;
$$;
