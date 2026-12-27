-- Leagues of mahallas, and rankings by activity and by number of tasks.
--
-- Every mahalla starts in the first league. A week runs from Monday to Monday (UTC). When it is over the best fifth of a
-- league moves up and the last fifth moves down. The week is closed by whoever opens the league first after its end, or
-- by the hourly job: closing twice is impossible because of the primary key of league_weeks.

create table if not exists public.district_leagues (
    district_id uuid primary key references public.districts(id) on delete cascade,
    league smallint not null default 1 check (league between 1 and 5),
    updated_at timestamptz not null default now()
);

create table if not exists public.league_weeks (
    week_start date primary key,
    closed_at timestamptz not null default now()
);

create table if not exists public.league_results (
    week_start date not null references public.league_weeks(week_start) on delete cascade,
    district_id uuid not null references public.districts(id) on delete cascade,
    league smallint not null,
    place integer not null,
    participants integer not null,
    score bigint not null,
    outcome text not null check (outcome in ('up', 'stay', 'down')),
    primary key (week_start, district_id)
);

create index if not exists league_results_district_idx on public.league_results (district_id, week_start desc);

-- Read only through get_league().
alter table public.district_leagues enable row level security;
alter table public.league_weeks enable row level security;
alter table public.league_results enable row level security;
revoke all on public.district_leagues, public.league_weeks, public.league_results from anon, authenticated;
grant all on public.district_leagues, public.league_weeks, public.league_results to service_role;

-- The table of a league for one week. A place that moves up must have been earned: against at least two others, and with
-- a score above zero.
create or replace function public._league_table(p_league smallint, p_week date)
returns table (district_id uuid, score bigint, place integer, participants integer, zone text)
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    with scores as (
        select d.id, d.slug,
               coalesce((
                   select sum(ds.xp_gained) from public.district_daily_stats ds
                   where ds.district_id = d.id and ds.stat_date >= p_week and ds.stat_date < p_week + 7
               ), 0)::bigint as score
        from public.districts d
        left join public.district_leagues l on l.district_id = d.id
        where d.is_active and d.deleted_at is null
          and coalesce(l.league, 1) = p_league
          and (
              d.total_xp > 0
              or exists (select 1 from public.district_members m where m.district_id = d.id and m.left_at is null)
          )
    ), placed as (
        select s.id, s.score,
               (row_number() over (order by s.score desc, s.slug))::integer as place,
               (count(*) over ())::integer as participants
        from scores s
    )
    select p.id, p.score, p.place, p.participants,
           case
               when p_league < 5 and p.participants >= 3 and p.score > 0 and p.place <= greatest(1, p.participants / 5) then 'up'
               when p_league > 1 and p.participants >= 5 and p.place > p.participants - p.participants / 5 then 'down'
               else 'stay'
           end
    from placed p;
$$;

create or replace function public._close_league_weeks()
returns integer
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_current date := date_trunc('week', now() at time zone 'utc')::date;
    v_week date;
    v_closed integer := 0;
    v_result record;
    v_names jsonb := '[
        {"ru": "Бронзовая лига", "uz": "Bronza ligasi", "en": "Bronze league"},
        {"ru": "Серебряная лига", "uz": "Kumush ligasi", "en": "Silver league"},
        {"ru": "Золотая лига", "uz": "Oltin liga", "en": "Gold league"},
        {"ru": "Платиновая лига", "uz": "Platina ligasi", "en": "Platinum league"},
        {"ru": "Алмазная лига", "uz": "Olmos ligasi", "en": "Diamond league"}
    ]'::jsonb;
    v_name jsonb;
begin
    if exists (select 1 from public.league_weeks where week_start = v_current - 7) then
        return 0;
    end if;
    perform pg_advisory_xact_lock(hashtext('mahalla.league'));

    -- The very first call only sets the starting point: there was no league to play in before it.
    if not exists (select 1 from public.league_weeks) then
        insert into public.league_weeks (week_start) values (v_current - 7);
        return 0;
    end if;

    for v_week in
        select w::date
        from generate_series((select max(week_start) + 7 from public.league_weeks), v_current - 7, interval '7 days') w
    loop
        insert into public.league_weeks (week_start) values (v_week);

        insert into public.league_results (week_start, district_id, league, place, participants, score, outcome)
        select v_week, t.district_id, l.league, t.place, t.participants, t.score, t.zone
        from generate_series(1, 5) as l(league)
        cross join lateral public._league_table(l.league::smallint, v_week) t;

        insert into public.district_leagues (district_id, league, updated_at)
        select r.district_id, r.league + case r.outcome when 'up' then 1 when 'down' then -1 else 0 end, now()
        from public.league_results r
        where r.week_start = v_week and r.outcome <> 'stay'
        on conflict (district_id) do update set league = excluded.league, updated_at = excluded.updated_at;

        v_closed := v_closed + 1;
    end loop;

    -- Residents hear about a move, and only about the last week, however many were closed at once.
    if v_closed > 0 then
        for v_result in
            select r.district_id, r.outcome, l.league from public.league_results r
            join public.district_leagues l on l.district_id = r.district_id
            where r.week_start = v_current - 7 and r.outcome <> 'stay'
        loop
            v_name := v_names -> (v_result.league - 1);
            insert into public.notifications (user_id, kind, title, body, payload)
            select m.user_id, 'league_result',
                case v_result.outcome
                    when 'up' then jsonb_build_object('ru', 'Махалля поднялась в лиге!', 'uz', 'Mahalla ligada ko‘tarildi!', 'en', 'Your mahalla moved up!')
                    else jsonb_build_object('ru', 'Новая неделя в лиге', 'uz', 'Ligada yangi hafta', 'en', 'A new week in the league')
                end,
                jsonb_build_object(
                    'ru', 'Теперь это ' || (v_name ->> 'ru') || '. Каждое задание приближает к следующей.',
                    'uz', 'Endi bu ' || (v_name ->> 'uz') || '. Har bir topshiriq keyingisiga yaqinlashtiradi.',
                    'en', 'It is the ' || (v_name ->> 'en') || ' now. Every task brings the next one closer.'
                ),
                jsonb_build_object('week_start', v_current - 7, 'league', v_result.league, 'outcome', v_result.outcome)
            from public.district_members m
            where m.district_id = v_result.district_id and m.left_at is null;
        end loop;
    end if;
    return v_closed;
end;
$$;

-- The league of my mahalla this week, or any league by its number.
create or replace function public.get_league(p_league integer default null)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_week date := date_trunc('week', now() at time zone 'utc')::date;
    v_my_district uuid;
    v_my_league smallint;
    v_league smallint;
    v_lang text;
    v_entries jsonb;
    v_mine jsonb;
    v_total integer;
    v_last jsonb;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    perform public._close_league_weeks();

    v_my_district := public.current_district_id();
    v_lang := public.current_user_language();
    if v_my_district is not null then
        v_my_league := coalesce((select league from public.district_leagues where district_id = v_my_district), 1);
    end if;
    v_league := least(greatest(coalesce(p_league, v_my_league, 1), 1), 5);

    with entries as (
        select t.place, t.participants, t.district_id, jsonb_build_object(
            'rank', t.place, 'id', d.id,
            'title', coalesce(d.names ->> v_lang, d.names ->> 'ru', d.slug),
            'subtitle', coalesce(c.names ->> v_lang, c.names ->> 'ru', ''),
            'score', t.score, 'level', d.level, 'zone', t.zone
        ) as entry
        from public._league_table(v_league, v_week) t
        join public.districts d on d.id = t.district_id
        join public.cities c on c.id = d.city_id
    )
    select
        coalesce(jsonb_agg(entry order by place) filter (where place <= 100), '[]'::jsonb),
        (array_agg(entry) filter (where district_id = v_my_district))[1],
        coalesce(max(participants), 0)
    into v_entries, v_mine, v_total
    from entries;

    select jsonb_build_object('week_start', r.week_start, 'league', r.league, 'place', r.place, 'participants', r.participants, 'outcome', r.outcome)
    into v_last
    from public.league_results r
    where r.district_id = v_my_district and r.week_start = v_week - 7;

    return jsonb_build_object(
        'league', v_league,
        'my_league', v_my_league,
        'leagues', 5,
        'week_start', v_week,
        'ends_at', ((v_week + 7)::timestamp at time zone 'utc'),
        'entries', v_entries,
        'total', v_total,
        'my_entry', v_mine,
        'last_week', v_last
    );
end;
$$;

revoke execute on function public._league_table(smallint, date) from public, anon, authenticated;
revoke execute on function public._close_league_weeks() from public, anon, authenticated;
revoke execute on function public.get_league(integer) from public, anon;
grant execute on function public._league_table(smallint, date), public._close_league_weeks() to service_role;
grant execute on function public.get_league(integer) to authenticated, service_role;

-- ---------------------------------------------------------------------------
-- get_rankings: by experience (as before), by activity or by number of tasks.
-- Activity is the number of days on which a resident did something; for a mahalla the days of all its residents together.
-- The old function has to go first: with a default for the new argument both would fit the calls of older apps.
-- ---------------------------------------------------------------------------

drop function if exists public.get_rankings(text, text, integer, integer, uuid);

create or replace function public.get_rankings(
    p_scope text default 'districts',
    p_period text default 'weekly',
    p_limit integer default 50,
    p_offset integer default 0,
    p_district_id uuid default null,
    p_metric text default 'xp'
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
    v_metric text := lower(coalesce(p_metric, 'xp'));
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
    if v_metric not in ('xp', 'activity', 'tasks') then
        v_metric := 'xp';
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
                (case v_metric
                    when 'activity' then count(uc.contrib_date)
                    when 'tasks' then coalesce(sum(uc.tasks_completed), 0)
                    else coalesce(sum(uc.xp), 0)
                end)::bigint as score,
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
                (case
                    when v_metric = 'activity' then coalesce(sum(ds.active_users), 0)
                    when v_metric = 'tasks' then coalesce(sum(ds.approved_tasks), 0)
                    when v_period = 'all_time' then d.total_xp
                    else coalesce(sum(ds.xp_gained), 0)
                end)::bigint as score
            from public.districts d
            join public.cities c on c.id = d.city_id
            left join public.district_daily_stats ds
                on ds.district_id = d.id
               and (v_start is null or ds.stat_date >= v_start)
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
        'metric', v_metric,
        'entries', v_entries,
        'total', v_total,
        'my_entry', v_my
    );
end;
$$;

revoke execute on function public.get_rankings(text, text, integer, integer, uuid, text) from public, anon;
grant execute on function public.get_rankings(text, text, integer, integer, uuid, text) to authenticated, service_role;
