-- Beside the months countries play for quarters: everything that all residents of a country have earned is added up. The
-- fourth quarter ends on the 31st of December, and on that day the four quarters together give the table of the year. In the
-- middle, on the 1st of July, the first two of them give the semifinal of the year: nobody drops out, it shows how the race goes.
--
-- And victories become memories. Whoever brought points to a winner keeps the trophy for good, with the names of the city
-- and the country as they were, wherever that person moves later.

create table if not exists public.country_periods (
    year integer not null,
    -- 1 to 4; 5 is the first half of the year, 0 is the whole year.
    quarter integer not null check (quarter between 0 and 5),
    starts_on date not null,
    ends_on date not null check (ends_on > starts_on),
    closed_at timestamptz,
    primary key (year, quarter)
);
create unique index if not exists country_one_open_period on public.country_periods ((true)) where closed_at is null;

create table if not exists public.country_results (
    year integer not null,
    quarter integer not null,
    country_id uuid not null references public.countries(id) on delete cascade,
    place integer not null,
    participants integer not null,
    score bigint not null,
    people integer not null,
    primary key (year, quarter, country_id),
    foreign key (year, quarter) references public.country_periods(year, quarter) on delete cascade
);

create table if not exists public.user_trophies (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles(id) on delete cascade,
    -- The best city of a country, a city among the five best countries of a month, a country in a quarter and in a year.
    kind text not null check (kind in ('city', 'world', 'quarter', 'half', 'year')),
    year integer not null,
    -- The month, the quarter, or zero for a year and its first half.
    number integer not null,
    place integer not null,
    participants integer not null,
    -- What this person brought.
    xp integer not null,
    -- Names are copied: a memory does not change when a city is renamed or removed.
    city_names jsonb not null,
    country_names jsonb not null,
    country_id uuid references public.countries(id) on delete set null,
    earned_at timestamptz not null default now(),
    unique (user_id, kind, year, number, country_id)
);

alter table public.country_periods enable row level security;
alter table public.country_results enable row level security;
alter table public.user_trophies enable row level security;
revoke all on public.country_periods, public.country_results, public.user_trophies from anon, authenticated;
grant all on public.country_periods, public.country_results, public.user_trophies to service_role;

-- Countries by everything their residents earned between two days. Of two with the same points the one with more helpers is higher.
create or replace function public._country_table(p_from date, p_to date)
returns table (country_id uuid, score bigint, people integer, place integer, participants integer)
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    with players as (
        select x.id, x.code from public.countries x
        where x.is_active and exists (
            select 1 from public.cities c join public.districts d on d.city_id = c.id
            where c.country_id = x.id and d.is_active and d.deleted_at is null
        )
    ), scores as (
        select p.id, p.code, coalesce(sum(uc.xp), 0)::bigint as score, count(distinct uc.user_id) filter (where uc.xp > 0)::integer as people
        from players p
        left join public.cities c on c.country_id = p.id
        left join public.districts d on d.city_id = c.id
        left join public.user_contributions uc on uc.district_id = d.id and uc.contrib_date >= p_from and uc.contrib_date < p_to
        group by p.id, p.code
    )
    select s.id, s.score, s.people,
           (row_number() over (order by s.score desc, s.people desc, s.code))::integer,
           (count(*) over ())::integer
    from scores s;
$$;

-- Gives a trophy to everybody who brought points to a country, or to one city of it. The city in the memory is the one this
-- person helped the most.
create or replace function public._award_trophies(
    p_kind text, p_year integer, p_number integer, p_place integer, p_participants integer,
    p_country uuid, p_district uuid, p_from date, p_to date
)
returns void
language sql
security definer
set search_path = public, pg_temp
as $$
    insert into public.user_trophies (user_id, kind, year, number, place, participants, xp, city_names, country_names, country_id)
    select mine.user_id, p_kind, p_year, p_number, p_place, p_participants, mine.total, mine.names, x.names, x.id
    from (
        select uc.user_id, d.names,
               (sum(sum(uc.xp)) over (partition by uc.user_id))::integer as total,
               row_number() over (partition by uc.user_id order by sum(uc.xp) desc, d.id) as n
        from public.user_contributions uc
        join public.districts d on d.id = uc.district_id
        join public.cities c on c.id = d.city_id
        where uc.contrib_date >= p_from and uc.contrib_date < p_to and uc.xp > 0
          and c.country_id = p_country and (p_district is null or d.id = p_district)
        group by uc.user_id, d.id, d.names
    ) mine
    join public.countries x on x.id = p_country
    where mine.n = 1
    on conflict do nothing;
$$;

-- The winners of a finished stage of the month: the champion of every country, then the five best countries. The first of one
-- has beaten nobody and gets nothing.
create or replace function public._award_stage(p_season integer, p_stage text)
returns void
language sql
security definer
set search_path = public, pg_temp
as $$
    select public._award_trophies(
        case p_stage when 'cities' then 'city' else 'world' end,
        extract(year from m.month)::integer, extract(month from m.month)::integer,
        r.place, r.participants, r.country_id, r.district_id, cities.starts_on, s.ends_on
    )
    from public.tournament_results r
    join public.tournament_stages s on s.season = r.season and s.stage = r.stage
    -- Those who brought the city to the final have a part in its place among countries.
    join public.tournament_stages cities on cities.season = r.season and cities.stage = 'cities'
    cross join lateral (select cities.ends_on as month) m
    where r.season = p_season and r.stage = p_stage and r.score > 0 and r.participants > 1
      and r.place <= case p_stage when 'cities' then 1 else 5 end;
$$;

-- Adds finished quarters up to the semifinal of the year (5) or to the year itself (0), gives the trophies and tells everybody.
create or replace function public._close_sum(p_year integer, p_sum integer)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_quarters integer[] := case p_sum when 5 then array[1, 2] else array[1, 2, 3, 4] end;
    v_from date;
    v_to date;
begin
    select min(starts_on), max(ends_on) into v_from, v_to from public.country_periods where year = p_year and quarter = any (v_quarters);
    insert into public.country_periods (year, quarter, starts_on, ends_on, closed_at) values (p_year, p_sum, v_from, v_to, now());

    -- The finished tables are added, whoever has moved or left since.
    insert into public.country_results (year, quarter, country_id, place, participants, score, people)
    select p_year, p_sum, x.country_id,
           (row_number() over (order by x.score desc, x.people desc, c.code))::integer, (count(*) over ())::integer, x.score, x.people
    from (
        select r.country_id, sum(r.score)::bigint as score, max(r.people) as people
        from public.country_results r where r.year = p_year and r.quarter = any (v_quarters) group by r.country_id
    ) x
    join public.countries c on c.id = x.country_id;

    perform public._award_trophies(case p_sum when 5 then 'half' else 'year' end, p_year, 0, r.place, r.participants, r.country_id, null, v_from, v_to)
    from public.country_results r
    where r.year = p_year and r.quarter = p_sum and r.place <= 5 and r.participants > 1 and r.score > 0;

    -- After a long silence only the last days are news.
    if v_to <= (now() at time zone 'utc')::date - 7 then
        return;
    end if;
    insert into public.notifications (user_id, kind, title, body, payload)
    select m.user_id, 'tournament',
        case p_sum when 5
            then jsonb_build_object(
                'ru', 'Полуфинал года: ' || r.place || '-е место',
                'uz', 'Yil yarim finali: ' || r.place || '-o‘rin',
                'en', 'Semifinal of the year: place ' || r.place)
            else jsonb_build_object(
                'ru', (home.names ->> 'ru') || ': ' || r.place || '-е место за год',
                'uz', coalesce(home.names ->> 'uz', home.names ->> 'ru') || ': yil yakunida ' || r.place || '-o‘rin',
                'en', coalesce(home.names ->> 'en', home.names ->> 'ru') || ': place ' || r.place || ' this year')
        end,
        case p_sum when 5
            then jsonb_build_object(
                'ru', (home.names ->> 'ru') || ' на экваторе года. До 31 декабря ещё можно подняться выше!',
                'uz', coalesce(home.names ->> 'uz', home.names ->> 'ru') || ' yilning yarmida. 31-dekabrgacha yana yuqoriga chiqish mumkin!',
                'en', coalesce(home.names ->> 'en', home.names ->> 'ru') || ' at the middle of the year. There is time to climb until December 31!')
            else jsonb_build_object(
                'ru', 'Итоги ' || p_year || ' года по всем странам уже в приложении. Спасибо, что играли!',
                'uz', p_year || '-yil yakunlari barcha mamlakatlar bo‘yicha ilovada. O‘ynaganingiz uchun rahmat!',
                'en', 'The results of ' || p_year || ' for all countries are in the app. Thank you for playing!')
        end,
        jsonb_build_object('year', p_year, 'period', p_sum, 'place', r.place)
    from public.country_results r
    join public.countries home on home.id = r.country_id
    join public.cities c on c.country_id = r.country_id
    join public.districts d on d.city_id = c.id
    join public.district_members m on m.district_id = d.id and m.left_at is null
    where r.year = p_year and r.quarter = p_sum and r.participants > 1;
end;
$$;

-- Closes the quarters that are over, and with the fourth one the year. Returns the number of closed quarters.
create or replace function public._advance_countries()
returns integer
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_today date := (now() at time zone 'utc')::date;
    p public.country_periods;
    v_closed integer := 0;
    v_year integer;
    v_quarter integer;
begin
    if exists (select 1 from public.country_periods where closed_at is null and ends_on > v_today) then
        return 0;
    end if;
    perform pg_advisory_xact_lock(hashtext('beast.countries'));
    loop
        select * into p from public.country_periods where closed_at is null;
        exit when p.year is null or p.ends_on > v_today;

        insert into public.country_results (year, quarter, country_id, place, participants, score, people)
        select p.year, p.quarter, t.country_id, t.place, t.participants, t.score, t.people
        from public._country_table(p.starts_on, p.ends_on) t;
        update public.country_periods set closed_at = now() where year = p.year and quarter = p.quarter;
        perform public._award_trophies('quarter', r.year, r.quarter, r.place, r.participants, r.country_id, null, p.starts_on, p.ends_on)
        from public.country_results r
        where r.year = p.year and r.quarter = p.quarter and r.place <= 5 and r.participants > 1 and r.score > 0;
        v_closed := v_closed + 1;

        -- A year that was joined in the middle has no first half to add up.
        if p.quarter = 2 and exists (select 1 from public.country_periods q where q.year = p.year and q.quarter = 1) then
            perform public._close_sum(p.year, 5);
        elsif p.quarter = 4 then
            perform public._close_sum(p.year, 0);
        end if;

        v_year := p.year + (p.quarter / 4);
        v_quarter := p.quarter % 4 + 1;
        insert into public.country_periods (year, quarter, starts_on, ends_on)
        values (v_year, v_quarter, p.ends_on, case v_quarter when 4 then make_date(v_year, 12, 31) else make_date(v_year, v_quarter * 3 + 1, 1) end);
    end loop;
    return v_closed;
end;
$$;

-- What the page of the tournament shows about countries: the open quarter with the points of the own country only, and what
-- is finished: the quarters and the semifinal of this year with their five best countries, the last year with all of them.
create or replace function public._countries_json(p_country uuid)
returns jsonb
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'year', o.year,
        'quarter', o.quarter,
        'ends_at', o.ends_on::timestamp at time zone 'utc',
        'mine', (select jsonb_build_object('place', t.place, 'participants', t.participants, 'score', t.score, 'people', t.people)
                 from public._country_table(o.starts_on, o.ends_on) t where t.country_id = p_country),
        'results', coalesce((
            select jsonb_agg(jsonb_build_object(
                'year', p.year,
                'quarter', nullif(p.quarter % 5, 0),
                'half', p.quarter = 5,
                'mine', (select jsonb_build_object('place', r.place, 'participants', r.participants, 'score', r.score)
                         from public.country_results r where r.year = p.year and r.quarter = p.quarter and r.country_id = p_country),
                'winners', coalesce((
                    select jsonb_agg(jsonb_build_object('place', r.place, 'id', x.id, 'names', x.names, 'score', r.score) order by r.place)
                    from public.country_results r join public.countries x on x.id = r.country_id
                    where r.year = p.year and r.quarter = p.quarter and r.score > 0 and (p.quarter = 0 or r.place <= 5)
                ), '[]'::jsonb)
            ) order by p.ends_on desc, p.quarter % 5)
            from public.country_periods p
            where p.closed_at is not null
              and (p.year = o.year or (p.year = o.year - 1 and (p.quarter = 0 or (p.quarter = 4 and o.quarter = 1))))
        ), '[]'::jsonb)
    )
    from public.country_periods o where o.closed_at is null;
$$;

revoke execute on function public._country_table(date, date) from public, anon, authenticated;
revoke execute on function public._award_trophies(text, integer, integer, integer, integer, uuid, uuid, date, date) from public, anon, authenticated;
revoke execute on function public._award_stage(integer, text) from public, anon, authenticated;
revoke execute on function public._close_sum(integer, integer) from public, anon, authenticated;
revoke execute on function public._advance_countries() from public, anon, authenticated;
revoke execute on function public._countries_json(uuid) from public, anon, authenticated;
grant execute on function public._country_table(date, date), public._award_trophies(text, integer, integer, integer, integer, uuid, uuid, date, date),
    public._award_stage(integer, text), public._close_sum(integer, integer), public._advance_countries(), public._countries_json(uuid) to service_role;

-- The first quarter is the one of today. In the last days of December it is already the first of the new year: a quarter
-- of three days would crown somebody by accident.
insert into public.country_periods (year, quarter, starts_on, ends_on)
select y, q, d, case q when 4 then make_date(y, 12, 31) else make_date(y, q * 3 + 1, 1) end
from (
    select t.d,
           case when to_char(t.d, 'MM') = '12' then extract(year from t.d)::integer + 1 else extract(year from t.d)::integer end as y,
           case when to_char(t.d, 'MM') = '12' then 1 else extract(quarter from t.d)::integer end as q
    from (select (now() at time zone 'utc')::date as d) t
) first
where not exists (select 1 from public.country_periods);

do $$
declare
    change record;
    body text;
begin
    for change in
        select * from (values
            ('public._advance_tournament()',
             'update public.tournament_stages set closed_at = now() where season = s.season and stage = s.stage;',
             E'update public.tournament_stages set closed_at = now() where season = s.season and stage = s.stage;\n        perform public._award_stage(s.season, s.stage);'),
            ('public.get_tournament()', 'perform public._advance_tournament();',
             E'perform public._advance_tournament();\n    perform public._advance_countries();'),
            ('public.get_tournament()', '''country_names'', (select names', '''quarter'', public._countries_json(v_country),' || E'\n        ' || '''country_names'', (select names'),
            ('public.get_profile_stats()', '''activity'', v_activity', '''activity'', v_activity,
        ''trophies'', coalesce((
            select jsonb_agg(jsonb_build_object(
                ''id'', t.id, ''kind'', t.kind, ''year'', t.year, ''number'', t.number, ''place'', t.place, ''participants'', t.participants,
                ''xp'', t.xp, ''city_names'', t.city_names, ''country_names'', t.country_names
            ) order by t.earned_at desc, t.year desc, t.kind)
            from public.user_trophies t where t.user_id = v_uid
        ), ''[]''::jsonb)')
        ) as c(func, old_text, new_text)
    loop
        body := pg_get_functiondef(change.func::regprocedure);
        if position(change.new_text in body) = 0 then
            if position(change.old_text in body) = 0 then
                raise exception '% has changed', change.func;
            end if;
            execute replace(body, change.old_text, change.new_text);
        end if;
    end loop;
end
$$;

-- Results come in the morning: at midnight UTC it is five o'clock in Tashkent.
do $$
begin
    if exists (select 1 from pg_extension where extname = 'pg_cron') then
        perform cron.schedule('beast-tournament', '1 4-16 * * *', 'select public._advance_tournament(), public._advance_countries()');
    end if;
end
$$;
