-- A region and its main city are one team. Khiva and the villages around it play for Urgench, the Tashkent region plays for
-- Tashkent: 13 teams instead of 178 places, and the place is chosen in one step. Towns and districts are switched off, not
-- deleted, and the search still knows them. The file can be run again: it changes nothing the second time.

alter table public.cities add column if not exists joined_city_id uuid references public.cities(id) on delete set null;
comment on column public.cities.joined_city_id is 'The main city this town or district plays for.';
create index if not exists cities_joined_city_idx on public.cities (joined_city_id) where joined_city_id is not null;

-- 1. Which city stands for which region.
do $$
declare
    team record;
begin
    -- Tashkent is a region of its own on paper, with another one around it.
    update public.cities c set region_id = town.id
    from public.regions town, public.regions around
    where town.slug = 'tashkent_city' and around.slug = 'tashkent' and c.region_id = around.id;
    update public.regions set is_active = false where slug = 'tashkent' and is_active;
    update public.regions
    set names = '{"ru":"Ташкент и область","uz":"Toshkent va viloyati","en":"Tashkent and region"}'::jsonb
    where slug = 'tashkent_city';

    for team in
        select r.id as region, v.city::uuid as city from (values
            ('tashkent_city', '11000000-0000-4000-8000-000000000001'),
            ('samarkand', '11000000-0000-4000-8000-000000000002'),
            ('bukhara', '11000000-0000-4000-8000-000000000003'),
            ('andijan', '11000000-0000-4000-8000-000000000004'),
            ('namangan', '11000000-0000-4000-8000-000000000005'),
            ('fergana', '11000000-0000-4000-8000-000000000006'),
            ('karakalpakstan', '11000000-0000-4000-8000-000000000007'),
            ('surkhandarya', '11000000-0000-4000-8000-000000000008'),
            ('jizzakh', '6e05fe44-fca1-59cb-8c90-d6663c2301c9'),
            ('navoi', 'e434b36a-3e07-532c-95e1-de34d148469b'),
            ('kashkadarya', 'ef98d5c8-661c-538c-a991-8f05c81df0d6'),
            ('syrdarya', '43dddcaa-d8fb-5dff-b3db-392ca05fd123'),
            ('khorezm', 'c877cc97-2d4c-5757-9381-accf4c9f44d8')
        ) v(slug, city)
        join public.regions r on r.slug = v.slug
        join public.cities c on c.id = v.city::uuid and c.region_id = r.id and c.is_active
    loop
        update public.cities set is_active = false, joined_city_id = team.city
        where region_id = team.region and id <> team.city and (is_active or joined_city_id is distinct from team.city);
        update public.districts d set city_id = team.city
        from public.cities t where t.id = d.city_id and t.joined_city_id = team.city;
        update public.profiles p set city_id = team.city
        from public.cities t where t.id = p.city_id and t.joined_city_id = team.city;
    end loop;
end
$$;

-- 2. One beast in every team, and what people earned goes with them.
do $$
declare
    place record;
    v_keep uuid;
    v_xp integer;
begin
    for place in select c.id, c.names from public.cities c where c.is_active loop
        -- Residents keep their beast: the liveliest mahalla becomes the district.
        select d.id into v_keep
        from public.districts d
        left join lateral (
            select count(*) as members from public.district_members m where m.district_id = d.id and m.left_at is null
        ) m on true
        where d.city_id = place.id and d.is_active and d.deleted_at is null and (m.members > 0 or d.total_xp > 0)
        order by m.members desc, d.total_xp desc, d.created_at, d.id
        limit 1;

        if v_keep is null then
            v_keep := place.id;
            insert into public.districts (id, city_id, slug, names, egg_threshold)
            values (place.id, place.id, 'place-' || place.id, place.names, 20)
            on conflict (id) do nothing;
        end if;

        -- Everybody else who lives in the same city moves in with their experience.
        update public.district_members m set district_id = v_keep
        from public.districts d
        where d.id = m.district_id and d.city_id = place.id and d.id <> v_keep and m.left_at is null;

        update public.profiles p set district_id = v_keep
        from public.districts d
        where d.id = p.district_id and d.city_id = place.id and d.id <> v_keep;

        insert into public.user_contributions as mine (user_id, district_id, contrib_date, xp, tasks_completed, coins)
        select uc.user_id, v_keep, uc.contrib_date, sum(uc.xp), sum(uc.tasks_completed), sum(uc.coins)
        from public.user_contributions uc
        join public.districts d on d.id = uc.district_id
        where d.city_id = place.id and d.id <> v_keep
        group by uc.user_id, uc.contrib_date
        on conflict (user_id, district_id, contrib_date) do update
        set xp = mine.xp + excluded.xp, tasks_completed = mine.tasks_completed + excluded.tasks_completed, coins = mine.coins + excluded.coins;
        delete from public.user_contributions uc using public.districts d
        where d.id = uc.district_id and d.city_id = place.id and d.id <> v_keep;

        select coalesce(sum(d.total_xp), 0) into v_xp
        from public.districts d
        where d.city_id = place.id and d.id <> v_keep and d.is_active and d.deleted_at is null;

        update public.districts d set is_active = false
        where d.city_id = place.id and d.id <> v_keep and d.is_active;

        update public.districts d
        set names = place.names, description = '{}'::jsonb, created_by = null, is_active = true, deleted_at = null, total_xp = d.total_xp + v_xp,
            level = public.district_level_for_xp(d.total_xp + v_xp)
        where d.id = v_keep
          and (d.names, d.description, d.is_active, v_xp) is distinct from (place.names, '{}'::jsonb, true, 0);
    end loop;
end
$$;

-- 3. Somebody from Khiva types "Khiva" and finds the team it plays for.
do $$
declare
    body text := pg_get_functiondef('public.search_districts(text)'::regprocedure);
    old_text text := 'or exists (select 1 from jsonb_each_text(r.names) n where public._mahalla_key(n.value) like v_like)';
begin
    if position('joined_city_id' in body) = 0 then
        if position(old_text in body) = 0 then
            raise exception 'search_districts has changed';
        end if;
        execute replace(body, old_text, old_text || E'\n              or exists (select 1 from public.cities town cross join lateral jsonb_each_text(town.names) n where town.joined_city_id = c.id and public._mahalla_key(n.value) like v_like)');
    end if;
end
$$;
