-- The tournament. In the qualification the cities of one region play against each other and the best one goes on. In the
-- semifinal the winners of all regions meet, and the best of them plays the final for its country, against the best cities
-- of other countries. Then a new season begins.
--
-- Every stage starts from zero. The score of a city is what its most active residents earned during the stage, a fixed
-- number of people, so that a small town can beat the capital. While a stage goes on a city knows only its own points and
-- its own place; when it is over, those who went through are shown with their points.
--
-- Days are those of the statistics (UTC). Stages are closed by the hourly job or by whoever opens the tournament first.

create table if not exists public.tournament_settings (
    id boolean primary key default true check (id),
    qualification_weeks integer not null default 4 check (qualification_weeks between 1 and 26),
    semifinal_weeks integer not null default 1 check (semifinal_weeks between 1 and 26),
    final_weeks integer not null default 1 check (final_weeks between 1 and 26),
    counted_residents integer not null default 50 check (counted_residents >= 1)
);
insert into public.tournament_settings default values on conflict do nothing;

create table if not exists public.tournament_stages (
    season integer not null check (season >= 1),
    stage text not null check (stage in ('qualification', 'semifinal', 'final')),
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
    -- The first of the group, with points: goes on, or has won the final.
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

-- Everybody who plays a stage, with places inside the region, then inside the country, then among countries. Of two cities with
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
               case p_stage when 'qualification' then coalesce(c.region_id, c.country_id) when 'semifinal' then c.country_id end as rivals
        from public.districts d
        join public.cities c on c.id = d.city_id
        where d.is_active and d.deleted_at is null
          and case p_stage
              when 'qualification' then d.total_xp > 0
                  or exists (select 1 from public.district_members m where m.district_id = d.id and m.left_at is null)
              else exists (
                  select 1 from public.tournament_results r
                  where r.season = p_season and r.district_id = d.id and r.passed
                    and r.stage = case p_stage when 'semifinal' then 'qualification' else 'semifinal' end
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
        case
            when r.passed and p_stage = 'final' then jsonb_build_object('ru', 'Мы победили в финале стран!', 'uz', 'Biz mamlakatlar finalida g‘olibmiz!', 'en', 'We have won the final of countries!')
            when r.passed and p_stage = 'semifinal' then jsonb_build_object('ru', 'Мы чемпионы страны!', 'uz', 'Biz mamlakat chempionimiz!', 'en', 'We are the champions of the country!')
            when r.passed then jsonb_build_object('ru', 'Мы в полуфинале!', 'uz', 'Biz yarim finaldamiz!', 'en', 'We are in the semifinal!')
            else jsonb_build_object('ru', 'Этап турнира завершён', 'uz', 'Turnir bosqichi tugadi', 'en', 'A stage of the tournament is over')
        end,
        jsonb_build_object(
            'ru', r.place || '-е место из ' || r.participants || case when r.passed then '. Спасибо каждому, кто помогал!' else '. Новый сезон уже скоро.' end,
            'uz', r.participants || ' tadan ' || r.place || '-o‘rin' || case when r.passed then '. Yordam bergan har biringizga rahmat!' else '. Yangi mavsum yaqin.' end,
            'en', 'Place ' || r.place || ' of ' || r.participants || case when r.passed then '. Thank you to everyone who helped!' else '. A new season is coming soon.' end
        ),
        jsonb_build_object('season', p_season, 'stage', p_stage, 'place', r.place, 'passed', r.passed)
    from public.tournament_results r
    join public.district_members m on m.district_id = r.district_id and m.left_at is null
    where r.season = p_season and r.stage = p_stage and r.score > 0;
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
    v_settings public.tournament_settings;
    s public.tournament_stages;
    v_next text;
    v_season integer;
    v_start date;
    v_closed integer := 0;
begin
    if exists (select 1 from public.tournament_stages where closed_at is null and ends_on > v_today) then
        return 0;
    end if;
    perform pg_advisory_xact_lock(hashtext('beast.tournament'));
    select * into v_settings from public.tournament_settings;

    loop
        select * into s from public.tournament_stages where closed_at is null;
        exit when s.season is not null and s.ends_on > v_today;

        if s.season is null then
            -- The very first season starts with the week it is opened in.
            v_season := 1;
            v_next := 'qualification';
            v_start := date_trunc('week', v_today)::date;
        else
            insert into public.tournament_results (season, stage, district_id, country_id, place, participants, score, passed)
            select s.season, s.stage, t.district_id, t.country_id, t.place, t.participants, t.score, t.passed
            from public._tournament_table(s.season, s.stage) t;
            update public.tournament_stages set closed_at = now() where season = s.season and stage = s.stage;
            -- After a long silence only the last stage is news.
            if s.ends_on > v_today - 7 then
                perform public._tournament_tell(s.season, s.stage);
            end if;
            v_closed := v_closed + 1;

            v_season := s.season;
            v_start := s.ends_on;
            v_next := case s.stage when 'qualification' then 'semifinal' when 'semifinal' then 'final' end;
            -- Nobody left to play with: one country alone has no final, and a stage without points has no winners.
            if v_next is null
               or (select count(*) from public.tournament_results r where r.season = s.season and r.stage = s.stage and r.passed)
                  < (case v_next when 'final' then 2 else 1 end) then
                v_season := v_season + 1;
                v_next := 'qualification';
            end if;
        end if;

        insert into public.tournament_stages (season, stage, starts_on, ends_on)
        values (v_season, v_next, v_start, v_start + 7 * case v_next
            when 'qualification' then v_settings.qualification_weeks
            when 'semifinal' then v_settings.semifinal_weeks
            else v_settings.final_weeks
        end);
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
    v_settings public.tournament_settings;
    s public.tournament_stages;
    t record;
    v_plan jsonb := '[]'::jsonb;
    v_from date;
    v_to date;
    v_stage text;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    perform public._advance_tournament();

    v_mine := public.current_district_id();
    select c.country_id into v_country from public.districts d join public.cities c on c.id = d.city_id where d.id = v_mine;
    select * into v_settings from public.tournament_settings;
    select * into s from public.tournament_stages where closed_at is null;
    select x.* into t from public._tournament_table(s.season, s.stage) x where x.district_id = v_mine;

    -- The whole season with its dates: what is over, what goes on, what is planned.
    foreach v_stage in array array['qualification', 'semifinal', 'final'] loop
        select x.starts_on, x.ends_on into v_from, v_to from public.tournament_stages x where x.season = s.season and x.stage = v_stage;
        if not found then
            v_from := v_plan -> -1 ->> 'end';
            v_to := v_from + 7 * case v_stage
                when 'semifinal' then v_settings.semifinal_weeks
                else v_settings.final_weeks
            end;
        end if;
        v_plan := v_plan || jsonb_build_object(
            'stage', v_stage, 'start', v_from, 'end', v_to,
            'starts_at', v_from::timestamp at time zone 'utc', 'ends_at', v_to::timestamp at time zone 'utc'
        );
    end loop;

    return jsonb_build_object(
        'season', s.season,
        'stage', s.stage,
        'ends_at', s.ends_on::timestamp at time zone 'utc',
        'plan', v_plan,
        'counted_residents', v_settings.counted_residents,
        -- The final waits for a second country.
        'countries', (select count(distinct c.country_id)::integer from public.districts d join public.cities c on c.id = d.city_id
                      join public.countries x on x.id = c.country_id and x.is_active where d.is_active and d.deleted_at is null),
        'mine', case when t.district_id is null then null else jsonb_build_object(
            'place', t.place, 'participants', t.participants, 'score', t.score, 'people', t.people, 'passing', t.passed
        ) end,
        -- Finished stages of this season and the champions of the last one.
        'results', coalesce((
            select jsonb_agg(jsonb_build_object(
                'season', g.season,
                'stage', g.stage,
                'mine', (select jsonb_build_object('place', r.place, 'participants', r.participants, 'score', r.score, 'passed', r.passed)
                         from public.tournament_results r where r.season = g.season and r.stage = g.stage and r.district_id = v_mine),
                'winners', coalesce((
                    select jsonb_agg(jsonb_build_object(
                        'place', r.place, 'id', d.id, 'names', d.names, 'region_names', home.names, 'country_names', c.names, 'score', r.score, 'level', d.level
                    ) order by r.score desc, d.slug)
                    from public.tournament_results r
                    join public.districts d on d.id = r.district_id
                    join public.countries c on c.id = r.country_id
                    join public.cities town on town.id = d.city_id
                    left join public.regions home on home.id = town.region_id
                    where r.season = g.season and r.stage = g.stage and r.passed and (r.country_id = v_country or g.stage = 'final')
                ), '[]'::jsonb)
            ) order by g.ends_on desc)
            from public.tournament_stages g
            where g.closed_at is not null
              and (g.season = s.season or (g.season = s.season - 1 and g.stage <> 'qualification'))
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
