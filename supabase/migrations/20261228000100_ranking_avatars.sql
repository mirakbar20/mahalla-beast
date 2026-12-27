-- The ranking of neighbours also says which face a person has chosen (profiles.avatar_url), so that the hundred best
-- look the same there as in their own profiles. Nothing else changes; closed profiles stay out of it.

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
                1 as level,
                p.avatar_url
            from public.profiles p
            left join public.user_contributions uc
                on uc.user_id = p.id
               and uc.district_id = coalesce(p_district_id, v_my_district)
               and (v_start is null or uc.contrib_date >= v_start)
            where p.is_profile_public
              and p.deleted_at is null
              and p.district_id = coalesce(p_district_id, v_my_district)
            group by p.id, p.display_name, p.username, p.avatar_url
        ), ranked as (
            select *, row_number() over (order by score desc, title asc) as rn from scores
        )
        select
            (select count(*)::integer from ranked),
            (
                select coalesce(jsonb_agg(jsonb_build_object(
                    'rank', x.rn, 'id', x.id, 'title', x.title, 'subtitle', x.subtitle, 'score', x.score, 'level', x.level, 'avatar_url', x.avatar_url
                ) order by x.rn), '[]'::jsonb)
                from (select * from ranked order by rn limit v_limit offset v_offset) x
            ),
            (
                select jsonb_build_object(
                    'rank', r.rn, 'id', r.id, 'title', r.title, 'subtitle', r.subtitle, 'score', r.score, 'level', r.level, 'avatar_url', r.avatar_url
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
              and (
                  d.total_xp > 0
                  or exists (select 1 from public.district_members m where m.district_id = d.id and m.left_at is null)
              )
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
