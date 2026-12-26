-- Mahalla Beast — country, region, city or district, mahalla
--
-- "cities" holds everything one level above a mahalla: cities (shahar) and districts (tuman) of a region (viloyat).
-- "districts" stays the name of a mahalla.

create table if not exists public.regions (
    id uuid primary key default gen_random_uuid(),
    country_id uuid not null references public.countries(id) on delete cascade,
    slug text not null unique,
    names jsonb not null default '{}'::jsonb,
    is_active boolean not null default true,
    created_at timestamptz not null default now()
);
create index if not exists regions_country_idx on public.regions(country_id);

alter table public.regions enable row level security;
create policy regions_select on public.regions for select to authenticated using (is_active);
create policy regions_admin on public.regions for all to authenticated using (public.is_admin()) with check (public.is_admin());
revoke all on public.regions from anon, authenticated;
grant select on public.regions to authenticated;
grant all on public.regions to service_role;

alter table public.cities add column if not exists region_id uuid references public.regions(id);
alter table public.cities add column if not exists kind text not null default 'city';
alter table public.cities add constraint cities_kind_check check (kind in ('city', 'district'));
create index if not exists cities_region_idx on public.cities(region_id);

-- Who added a mahalla that was missing from the list; empty for the ones that came with the app.
alter table public.districts add column if not exists created_by uuid references public.profiles(id) on delete set null;
create index if not exists districts_created_by_idx on public.districts(created_by) where created_by is not null;

-- ---------------------------------------------------------------------------
-- Names
-- ---------------------------------------------------------------------------

-- The same word is typed with five different apostrophes, with ё or е, and with or without the word "mahalla".
create or replace function public._search_key(p_text text)
returns text
language sql
immutable
set search_path = public, pg_temp
as $$
    select btrim(regexp_replace(
        replace(regexp_replace(lower(coalesce(p_text, '')), '[''`‘’ʻʼ´"«»]', '', 'g'), 'ё', 'е'),
        '\s+', ' ', 'g'
    ));
$$;

create or replace function public._mahalla_key(p_text text)
returns text
language sql
immutable
set search_path = public, pg_temp
as $$
    select btrim(regexp_replace(
        regexp_replace(public._search_key(p_text), '(^|\s)(махалля|махалласи|маҳалла|маҳалласи|mahalla|mahallasi|мфй|mfy)(?=\s|$)', ' ', 'g'),
        '[\s-]+', ' ', 'g'
    ));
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
        'city_name', c.names,
        'region_name', r.names,
        'level', p.level,
        'total_xp', p.total_xp,
        'egg_threshold', p.egg_threshold,
        'members_count', (select count(*)::int from public.district_members m where m.district_id = p.id and m.left_at is null),
        'is_active', p.is_active,
        'created_at', p.created_at
    )
    from (select 1) one
    left join public.cities c on c.id = p.city_id
    left join public.regions r on r.id = c.region_id;
$$;

-- ---------------------------------------------------------------------------
-- Search over the whole country: a name can repeat in many places, so the answer says where each one is
-- ---------------------------------------------------------------------------

create or replace function public.search_districts(p_query text)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_query text := public._mahalla_key(p_query);
    v_like text;
    v_result jsonb;
begin
    if auth.uid() is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    if length(v_query) < 2 then
        return '[]'::jsonb;
    end if;
    v_like := '%' || replace(replace(replace(v_query, '\', '\\'), '%', '\%'), '_', '\_') || '%';

    select coalesce(jsonb_agg(public._district_json(t.d) order by t.n), '[]'::jsonb) into v_result
    from (
        select d, row_number() over (
            order by
                (public._mahalla_key(d.names ->> 'ru') = v_query or public._mahalla_key(d.names ->> 'uz') = v_query) desc,
                d.total_xp desc,
                d.names ->> 'ru',
                d.id
        ) as n
        from public.districts d
        join public.cities c on c.id = d.city_id and c.is_active
        where d.is_active and d.deleted_at is null
          and (
              public._mahalla_key(d.names ->> 'ru') like v_like
              or public._mahalla_key(d.names ->> 'uz') like v_like
              or public._mahalla_key(d.names ->> 'en') like v_like
          )
        order by n
        limit 50
    ) t;

    return v_result;
end;
$$;

-- ---------------------------------------------------------------------------
-- A mahalla that is missing from the list is added by the first neighbour
-- ---------------------------------------------------------------------------

create or replace function public.add_mahalla(p_city_id uuid, p_name text)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_name text := btrim(regexp_replace(coalesce(p_name, ''), '\s+', ' ', 'g'));
    v_key text := public._mahalla_key(p_name);
    d public.districts;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    if not exists (select 1 from public.profiles where id = v_uid and deleted_at is null) then
        raise exception 'profile not found' using errcode = 'P0001';
    end if;
    if not exists (select 1 from public.cities where id = p_city_id and is_active) then
        raise exception 'city not found' using errcode = 'P0001';
    end if;
    if length(v_name) > 40 or length(v_key) < 2
       or v_name !~ '^[[:alnum:]А-Яа-яЁёЎўҚқҒғҲҳ ''`‘’ʻʼ.№-]+$'
       or v_key !~ '[[:alpha:]А-Яа-яЁёЎўҚқҒғҲҳ]{2}' then
        raise exception 'invalid mahalla name' using errcode = 'P0001';
    end if;

    -- Two neighbours who add the same mahalla at the same moment must end up in one.
    perform pg_advisory_xact_lock(hashtextextended(p_city_id::text, 0));

    select * into d
    from public.districts x
    where x.city_id = p_city_id and x.deleted_at is null
      and v_key in (public._mahalla_key(x.names ->> 'ru'), public._mahalla_key(x.names ->> 'uz'), public._mahalla_key(x.names ->> 'en'))
    order by x.is_active desc, x.total_xp desc, x.created_at
    limit 1;
    if d.id is not null then
        -- An administrator has switched it off; adding it again must not bring it back.
        if not d.is_active then
            raise exception 'mahalla is not available' using errcode = 'P0001';
        end if;
        return public._district_json(d);
    end if;

    if not public.is_admin() and (
        select count(*) from public.districts x where x.created_by = v_uid and x.created_at > now() - interval '30 days'
    ) >= 3 then
        raise exception 'too many new mahallas' using errcode = 'P0001';
    end if;

    d.id := gen_random_uuid();
    insert into public.districts (id, city_id, slug, names, egg_threshold, created_by)
    values (d.id, p_city_id, 'm-' || replace(d.id::text, '-', ''), jsonb_build_object('ru', v_name, 'uz', v_name, 'en', v_name), 20, v_uid)
    returning * into d;

    return public._district_json(d);
end;
$$;

revoke execute on function public._search_key(text) from public, anon, authenticated;
revoke execute on function public._mahalla_key(text) from public, anon, authenticated;
revoke execute on function public.add_mahalla(uuid, text) from public, anon;
grant execute on function public.add_mahalla(uuid, text) to authenticated, service_role;

-- ---------------------------------------------------------------------------
-- Rankings: thousands of mahallas are known now, but only those where somebody lives take part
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
