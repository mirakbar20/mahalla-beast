-- The tournament. A season is a calendar month. For the first three weeks all cities of a country play against each other;
-- the best one represents the country in the final, which goes on to the end of the month. Then the five best countries are
-- announced, everybody learns the place of their own one in the world, and the next month starts from zero.
--
-- Every stage starts from zero too. The score of a city is what its most active residents earned during the stage, a fixed
-- number of people, so that a small town can beat the capital. Experience and levels are not touched: they stay for good.
-- While a stage goes on a city knows only its own points and place, and in the final a country knows only its own.
--
-- Days are those of the statistics (UTC). Stages are closed by the hourly job or by whoever opens the tournament first.

create table if not exists public.tournament_settings (
    id boolean primary key default true check (id),
    -- The cities play on the first days of a month, the countries on the rest; the shortest month still leaves them a week.
    city_days integer not null default 21 check (city_days between 7 and 21),
    counted_residents integer not null default 50 check (counted_residents >= 1)
);
insert into public.tournament_settings default values on conflict do nothing;

create table if not exists public.tournament_stages (
    season integer not null check (season >= 1),
    stage text not null check (stage in ('cities', 'final')),
    starts_on date not null,
    ends_on date not null check (ends_on > starts_on),
    closed_at timestamptz,
    primary key (season, stage)
);
create unique index if not exists tournament_one_open_stage on public.tournament_stages ((true)) where closed_at is null;

create table if not exists public.tournament_results (
    season integer not null,
    stage text not null,
    district_id uuid not null references public.districts(id) on delete cascade,
    country_id uuid not null references public.countries(id) on delete cascade,
    place integer not null,
    participants integer not null,
    score bigint not null,
    -- The first, with points: represents its country, or has won the final.
    passed boolean not null,
    primary key (season, stage, district_id),
    foreign key (season, stage) references public.tournament_stages(season, stage) on delete cascade
);
create index if not exists tournament_results_district_idx on public.tournament_results (district_id);

-- Read only through get_tournament().
alter table public.tournament_settings enable row level security;
alter table public.tournament_stages enable row level security;
alter table public.tournament_results enable row level security;
revoke all on public.tournament_settings, public.tournament_stages, public.tournament_results from anon, authenticated;
grant all on public.tournament_settings, public.tournament_stages, public.tournament_results to service_role;

create index if not exists user_contributions_district_date_idx on public.user_contributions (district_id, contrib_date);

-- Everybody who plays a stage: all cities, with places inside their country, then one city for each country. Of two cities with
-- the same points the one where more people helped is higher. Only points earned count: a zero never goes through.
create or replace function public._tournament_table(p_season integer, p_stage text)
returns table (district_id uuid, country_id uuid, score bigint, people integer, place integer, participants integer, passed boolean)
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    with stage as (
        select s.starts_on, s.ends_on, t.* from public.tournament_stages s cross join public.tournament_settings t
        where s.season = p_season and s.stage = p_stage
    ), players as (
        select d.id, c.country_id, d.slug,
               case p_stage when 'cities' then c.country_id end as rivals
        from public.districts d
        join public.cities c on c.id = d.city_id
        where d.is_active and d.deleted_at is null
          and case p_stage
              when 'cities' then d.total_xp > 0
                  or exists (select 1 from public.district_members m where m.district_id = d.id and m.left_at is null)
              else exists (
                  select 1 from public.tournament_results r
                  where r.season = p_season and r.stage = 'cities' and r.district_id = d.id and r.passed
              )
          end
    ), residents as (
        select uc.district_id, uc.user_id, sum(uc.xp) as xp,
               row_number() over (partition by uc.district_id order by sum(uc.xp) desc, uc.user_id) as n
        from public.user_contributions uc
        join stage s on uc.contrib_date >= s.starts_on and uc.contrib_date < s.ends_on
        join players p on p.id = uc.district_id
        group by uc.district_id, uc.user_id
        having sum(uc.xp) > 0
    ), scores as (
        select p.id, p.country_id, p.slug, p.rivals,
               coalesce(sum(r.xp) filter (where r.n <= s.counted_residents), 0)::bigint as score,
               count(r.user_id)::integer as people
        from players p
        cross join stage s
        left join residents r on r.district_id = p.id
        group by p.id, p.country_id, p.slug, p.rivals, s.counted_residents
    ), placed as (
        select x.*,
               (row_number() over (partition by x.rivals order by x.score desc, x.people desc, x.slug))::integer as place,
               (count(*) over (partition by x.rivals))::integer as participants
        from scores x
    )
    select p.id, p.country_id, p.score, p.people, p.place, p.participants,
           p.score > 0 and p.place = 1
    from placed p;
$$;

create or replace function public._tournament_tell(p_season integer, p_stage text)
returns void
language sql
security definer
set search_path = public, pg_temp
as $$
    insert into public.notifications (user_id, kind, title, body, payload)
    select m.user_id, 'tournament',
        case when r.passed
            then jsonb_build_object('ru', 'Мы чемпионы страны!', 'uz', 'Biz mamlakat chempionimiz!', 'en', 'We are the champions of the country!')
            else jsonb_build_object('ru', 'Турнир городов завершён', 'uz', 'Shaharlar turniri tugadi', 'en', 'The tournament of cities is over')
        end,
        case when r.passed
            then jsonb_build_object(
                'ru', 'Теперь наш город играет за страну в финале.',
                'uz', 'Endi shahrimiz finalda mamlakat nomidan o‘ynaydi.',
                'en', 'Now our city plays the final for the country.')
            else jsonb_build_object(
                'ru', r.place || '-е место из ' || r.participants || '. В финале за страну играет ' || coalesce(best.names ->> 'ru', '') || '.',
                'uz', r.participants || ' tadan ' || r.place || '-o‘rin. Finalda mamlakat nomidan o‘ynaydi: ' || coalesce(best.names ->> 'uz', best.names ->> 'ru', '') || '.',
                'en', 'Place ' || r.place || ' of ' || r.participants || '. Playing the final for the country: ' || coalesce(best.names ->> 'en', best.names ->> 'ru', '') || '.')
        end,
        jsonb_build_object('season', p_season, 'stage', p_stage, 'place', r.place)
    from public.tournament_results r
    join public.district_members m on m.district_id = r.district_id and m.left_at is null
    join public.tournament_results w on w.season = r.season and w.stage = r.stage and w.country_id = r.country_id and w.passed
    join public.districts best on best.id = w.district_id
    where p_stage = 'cities' and r.season = p_season and r.stage = p_stage and r.score > 0
    union all
    -- The place of a country is news for all its people. A country alone in the world has no place.
    select m.user_id, 'tournament',
        jsonb_build_object(
            'ru', (home.names ->> 'ru') || ': ' || r.place || '-е место в мире',
            'uz', coalesce(home.names ->> 'uz', home.names ->> 'ru') || ': dunyoda ' || r.place || '-o‘rin',
            'en', coalesce(home.names ->> 'en', home.names ->> 'ru') || ': place ' || r.place || ' in the world'),
        jsonb_build_object(
            'ru', 'Топ-5 стран месяца уже в приложении. Новый месяц начинается с нуля.',
            'uz', 'Oyning eng yaxshi 5 mamlakati ilovada. Yangi oy noldan boshlanadi.',
            'en', 'The top 5 countries of the month are in the app. A new month starts from zero.'),
        jsonb_build_object('season', p_season, 'stage', p_stage, 'place', r.place)
    from public.tournament_results r
    join public.countries home on home.id = r.country_id
    join public.cities c on c.country_id = r.country_id
    join public.districts d on d.city_id = c.id
    join public.district_members m on m.district_id = d.id and m.left_at is null
    where p_stage = 'final' and r.season = p_season and r.stage = p_stage and r.participants > 1;
$$;

-- Closes what is over and opens what comes next. Returns the number of closed stages.
create or replace function public._advance_tournament()
returns integer
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_today date := (now() at time zone 'utc')::date;
    v_month date := date_trunc('month', now() at time zone 'utc')::date;
    v_city_days integer;
    s public.tournament_stages;
    v_closed integer := 0;
begin
    if exists (select 1 from public.tournament_stages where closed_at is null and ends_on > v_today) then
        return 0;
    end if;
    perform pg_advisory_xact_lock(hashtext('beast.tournament'));
    select city_days into v_city_days from public.tournament_settings;

    loop
        select * into s from public.tournament_stages where closed_at is null;
        exit when s.season is not null and s.ends_on > v_today;

        if s.season is null then
            -- The very first season. Opened in the days of a final it begins at once and is a few days longer.
            insert into public.tournament_stages (season, stage, starts_on, ends_on)
            values (
                1, 'cities',
                case when v_today < v_month + v_city_days then v_month else v_today end,
                case when v_today < v_month + v_city_days then v_month else (v_month + interval '1 month')::date end + v_city_days
            );
            continue;
        end if;

        insert into public.tournament_results (season, stage, district_id, country_id, place, participants, score, passed)
        select s.season, s.stage, t.district_id, t.country_id, t.place, t.participants, t.score, t.passed
        from public._tournament_table(s.season, s.stage) t;
        update public.tournament_stages set closed_at = now() where season = s.season and stage = s.stage;
        -- After a long silence only the last stage is news.
        if s.ends_on > v_today - 7 then
            perform public._tournament_tell(s.season, s.stage);
        end if;
        v_closed := v_closed + 1;

        if s.stage = 'cities' then
            insert into public.tournament_stages (season, stage, starts_on, ends_on)
            values (s.season, 'final', s.ends_on, (date_trunc('month', s.ends_on) + interval '1 month')::date);
        else
            insert into public.tournament_stages (season, stage, starts_on, ends_on)
            values (s.season + 1, 'cities', s.ends_on, s.ends_on + v_city_days);
        end if;
    end loop;
    return v_closed;
end;
$$;

create or replace function public.get_tournament()
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_mine uuid;
    v_country uuid;
    s public.tournament_stages;
    t record;
    v_cities_from date;
    v_final_from date;
    v_final_to date;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    perform public._advance_tournament();

    v_mine := public.current_district_id();
    select c.country_id into v_country from public.districts d join public.cities c on c.id = d.city_id where d.id = v_mine;
    select * into s from public.tournament_stages where closed_at is null;
    -- In the final the whole country follows the city that plays for it.
    select x.*, d.names into t
    from public._tournament_table(s.season, s.stage) x
    join public.districts d on d.id = x.district_id
    where case s.stage when 'cities' then x.district_id = v_mine else x.country_id = v_country end;

    select x.starts_on, x.ends_on into v_cities_from, v_final_from from public.tournament_stages x where x.season = s.season and x.stage = 'cities';
    v_final_to := case s.stage when 'final' then s.ends_on else (date_trunc('month', v_final_from) + interval '1 month')::date end;

    return jsonb_build_object(
        'season', s.season,
        'stage', s.stage,
        'ends_at', s.ends_on::timestamp at time zone 'utc',
        'plan', jsonb_build_array(
            jsonb_build_object('stage', 'cities', 'starts_at', v_cities_from::timestamp at time zone 'utc', 'ends_at', v_final_from::timestamp at time zone 'utc'),
            jsonb_build_object('stage', 'final', 'starts_at', v_final_from::timestamp at time zone 'utc', 'ends_at', v_final_to::timestamp at time zone 'utc')
        ),
        'counted_residents', (select counted_residents from public.tournament_settings),
        -- A country alone has nobody to be compared with.
        'countries', (select count(distinct c.country_id)::integer from public.districts d join public.cities c on c.id = d.city_id
                      join public.countries x on x.id = c.country_id and x.is_active where d.is_active and d.deleted_at is null),
        'country_names', (select names from public.countries where id = v_country),
        'mine', case when t.district_id is null then null else jsonb_build_object(
            'id', t.district_id, 'names', t.names,
            'place', t.place, 'participants', t.participants, 'score', t.score, 'people', t.people, 'passing', t.passed
        ) end,
        -- What is finished: the cities of this month, and the last final with its five best countries.
        'results', coalesce((
            select jsonb_agg(jsonb_build_object(
                'season', g.season,
                'stage', g.stage,
                'ends_at', g.ends_on::timestamp at time zone 'utc',
                'mine', (select jsonb_build_object('place', r.place, 'participants', r.participants, 'score', r.score, 'passed', r.passed)
                         from public.tournament_results r
                         where r.season = g.season and r.stage = g.stage
                           and case g.stage when 'cities' then r.district_id = v_mine else r.country_id = v_country end),
                'winners', coalesce((
                    select jsonb_agg(jsonb_build_object(
                        'place', r.place, 'id', d.id, 'names', d.names, 'country_names', c.names, 'score', r.score
                    ) order by r.place)
                    from public.tournament_results r
                    join public.districts d on d.id = r.district_id
                    join public.countries c on c.id = r.country_id
                    where r.season = g.season and r.stage = g.stage and r.score > 0
                      and case g.stage when 'cities' then r.passed and r.country_id = v_country else r.place <= 5 end
                ), '[]'::jsonb)
            ) order by g.ends_on desc)
            from public.tournament_stages g
            where g.closed_at is not null
              and (g.season = s.season or (g.season = s.season - 1 and g.stage = 'final'))
        ), '[]'::jsonb)
    );
end;
$$;

revoke execute on function public._tournament_table(integer, text) from public, anon, authenticated;
revoke execute on function public._tournament_tell(integer, text) from public, anon, authenticated;
revoke execute on function public._advance_tournament() from public, anon, authenticated;
revoke execute on function public.get_tournament() from public, anon;
grant execute on function public._tournament_table(integer, text), public._tournament_tell(integer, text), public._advance_tournament() to service_role;
grant execute on function public.get_tournament() to authenticated, service_role;

-- The weekly leagues gave the same cities a second table with a second winner. An older app still opens its tab, so the
-- function stays, but no week is closed any more, nobody is told about it, and it shows only the caller's own city.
do $$
declare
    body text := pg_get_functiondef('public.get_league(integer)'::regprocedure);
begin
    if position('sees_score' in body) = 0 then
        if position('perform public._close_league_weeks();' in body) = 0 or position('filter (where place <= 100)' in body) = 0 then
            raise exception 'get_league has changed';
        end if;
        body := replace(body, 'perform public._close_league_weeks();', '-- Weeks are not closed since the tournament has come.');
        body := replace(body, 'filter (where place <= 100)', 'filter (where place <= 100 and public.sees_score(district_id))');
        execute body;
    end if;
end
$$;

do $$
begin
    if exists (select 1 from pg_extension where extname = 'pg_cron') then
        perform cron.unschedule(jobid) from cron.job where jobname = 'mahalla-leagues';
        perform cron.schedule('beast-tournament', '1 * * * *', 'select public._advance_tournament()');
    end if;
end
$$;

-- The game lives by months now, and so does the "season" of the ranking of residents: it was a quarter.
do $$
declare
    f record;
    body text;
    v_changed integer := 0;
begin
    for f in select p.oid from pg_proc p where p.pronamespace = 'public'::regnamespace and p.proname = 'get_rankings' loop
        body := pg_get_functiondef(f.oid);
        if position('date_trunc(''quarter''' in body) > 0 then
            execute replace(body, 'date_trunc(''quarter''', 'date_trunc(''month''');
            v_changed := v_changed + 1;
        elsif position('date_trunc(''month''' in body) > 0 then
            v_changed := v_changed + 1;
        end if;
    end loop;
    if v_changed = 0 then
        raise exception 'get_rankings has changed';
    end if;
end
$$;
