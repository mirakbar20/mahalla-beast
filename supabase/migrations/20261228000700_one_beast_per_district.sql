-- A person chooses a region and then a city or a district, and that is where the beast lives. The mahalla below it is
-- gone: children were lost in one more list of names. A row of `districts` is from now on the beast of one city or district.
-- Mahallas are switched off, not deleted. The file can be run again: it changes nothing the second time.

-- 1. A city is one team. Tashkent has twelve districts on paper, and Urgench with the villages around it is "Город Ургенч"
-- and "Ургенчский район". For a child these are one name, so they become one place, called just by its name.
do $$
declare
    pair record;
begin
    -- On an older server the row of Tashkent is there, switched off since its districts were listed one by one.
    insert into public.cities (id, country_id, region_id, kind, names, is_active)
    select '11000000-0000-4000-8000-000000000001', r.country_id, r.id, 'city', '{"ru":"Ташкент","uz":"Toshkent","en":"Tashkent"}'::jsonb, true
    from public.regions r where r.slug = 'tashkent_city'
    on conflict (id) do update set region_id = excluded.region_id, kind = 'city', names = excluded.names, is_active = true;

    for pair in
        select c.id as city, t.id as around
        from public.regions r
        join public.cities t on t.region_id = r.id and t.kind = 'district' and t.is_active
        join public.cities c on c.id = '11000000-0000-4000-8000-000000000001'
        where r.slug = 'tashkent_city'
        union all
        select c.id as city, t.id as around
        from public.cities c
        join public.cities t on t.region_id = c.region_id and t.kind = 'district' and t.is_active
        where c.kind = 'city' and c.is_active
          and regexp_replace(c.names ->> 'uz', ' shahri$', '') = regexp_replace(t.names ->> 'uz', ' tumani$', '')
    loop
        update public.districts set city_id = pair.city where city_id = pair.around;
        update public.profiles set city_id = pair.city where city_id = pair.around;
        update public.cities set is_active = false where id = pair.around;
    end loop;

    update public.cities c
    set names = jsonb_build_object(
        'ru', regexp_replace(c.names ->> 'ru', '^Город ', ''),
        'uz', regexp_replace(c.names ->> 'uz', ' shahri$', ''),
        'en', regexp_replace(c.names ->> 'en', ' City$', '')
    )
    where c.kind = 'city' and c.region_id is not null and c.names ->> 'ru' like 'Город %';
end
$$;

-- 2. One beast in every city and district.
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

        select coalesce(sum(d.total_xp), 0) into v_xp
        from public.districts d
        where d.city_id = place.id and d.id <> v_keep and d.is_active and d.deleted_at is null;

        update public.districts d set is_active = false
        where d.city_id = place.id and d.id <> v_keep and d.is_active;

        update public.districts d
        set names = place.names, description = '{}'::jsonb, created_by = null, is_active = true, deleted_at = null, total_xp = d.total_xp + v_xp
        where d.id = v_keep
          and (d.names, d.description, d.is_active, v_xp) is distinct from (place.names, '{}'::jsonb, true, 0);
    end loop;
end
$$;

-- 3. Nobody adds places any more.
drop function if exists public.add_mahalla(uuid, text);

-- 4. The city is named only when it is something else than the place itself.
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
        'city_name', nullif(c.names, p.names),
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

-- 5. A search for a region shows everything in it, after the places that have the word in their own name.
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
                exists (select 1 from jsonb_each_text(d.names) n where public._mahalla_key(n.value) = v_query) desc,
                exists (select 1 from jsonb_each_text(d.names) n where public._mahalla_key(n.value) like v_like) desc,
                d.total_xp desc,
                d.names ->> 'ru',
                d.id
        ) as n
        from public.districts d
        join public.cities c on c.id = d.city_id and c.is_active
        left join public.regions r on r.id = c.region_id
        where d.is_active and d.deleted_at is null
          and (
              exists (select 1 from jsonb_each_text(d.names) n where public._mahalla_key(n.value) like v_like)
              or exists (select 1 from jsonb_each_text(r.names) n where public._mahalla_key(n.value) like v_like)
          )
        order by n
        limit 50
    ) t;

    return v_result;
end;
$$;

-- 6. Under the name of a district its rating shows the region: the city would be the same name twice.
do $$
declare
    func regprocedure;
    pair record;
    body text;
    v_old constant text := 'coalesce(c.names ->> v_lang, c.names ->> ''ru'', '''')';
    v_new constant text := 'coalesce(r.names ->> v_lang, r.names ->> ''ru'', '''')';
begin
    foreach func in array array[
        'public.get_rankings(text, text, integer, integer, uuid, text)'::regprocedure,
        'public.get_league(integer)'::regprocedure
    ] loop
        body := pg_get_functiondef(func);
        continue when position(v_new in body) > 0;
        for pair in
            select * from (values
                (v_old, v_new, true),
                ('join public.cities c on c.id = d.city_id', E'join public.cities c on c.id = d.city_id\n            left join public.regions r on r.id = c.region_id', true),
                ('group by d.id, d.names, c.names,', 'group by d.id, d.names, r.names,', func = 'public.get_rankings(text, text, integer, integer, uuid, text)'::regprocedure)
            ) as v(old_text, new_text, needed)
        loop
            if pair.needed and position(pair.old_text in body) = 0 then
                raise exception '% has changed: "%" is not there', func, pair.old_text;
            end if;
            body := replace(body, pair.old_text, pair.new_text);
        end loop;
        execute body;
    end loop;
end
$$;

-- The dashboard of the admin panel counts the places that are switched on.
do $$
declare
    body text := pg_get_functiondef('public.get_admin_overview()'::regprocedure);
begin
    body := replace(body, 'from public.districts where deleted_at is null', 'from public.districts where is_active and deleted_at is null');
    if position('from public.districts where is_active and deleted_at is null' in body) = 0 then
        raise exception 'get_admin_overview has changed';
    end if;
    execute body;
end
$$;

-- 7. The word itself. Only a text equal to the old one is replaced: what was edited in the admin panel stays.
do $$
declare
    pair record;
    place record;
begin
    for pair in
        select * from (values
            ('ru', 'Песчаный дух махалли: терпеливый, тёплый и очень преданный.', 'Песчаный дух района: терпеливый, тёплый и очень преданный.'),
            ('uz', 'Mahallaning qum ruhi: sabrli, iliq va juda sodiq.', 'Tumanning qum ruhi: sabrli, iliq va juda sodiq.'),
            ('en', 'The sand spirit of the mahalla: patient, warm and deeply loyal.', 'The sand spirit of the district: patient, warm and deeply loyal.'),
            ('ru', 'Звёздный покровитель ночных махаллей и добрых мечтаний.', 'Звёздный покровитель ночных районов и добрых мечтаний.'),
            ('uz', 'Tungi mahallalar va ezgu orzularning yulduz homiysi.', 'Tungi tumanlar va ezgu orzularning yulduz homiysi.'),
            ('en', 'Starry patron of night mahallas and kind dreams.', 'Starry patron of night districts and kind dreams.'),
            ('ru', 'Свежий воздух и шаги, которые считаются в пользу махалли.', 'Свежий воздух и шаги, которые считаются в пользу района.'),
            ('uz', 'Toza havo va mahalla foydasiga hisoblanadigan qadamlar.', 'Toza havo va tuman foydasiga hisoblanadigan qadamlar.'),
            ('en', 'Fresh air and steps that count towards your mahalla.', 'Fresh air and steps that count towards your district.'),
            ('ru', 'Двести тысяч шагов за сезон вместе с махаллей.', 'Двести тысяч шагов за сезон вместе с районом.'),
            ('uz', 'Mahalla bilan birga mavsumda ikki yuz ming qadam.', 'Tuman bilan birga mavsumda ikki yuz ming qadam.'),
            ('en', 'Two hundred thousand steps this season with your mahalla.', 'Two hundred thousand steps this season with your district.'),
            ('ru', 'История своей махалли', 'История своего района'),
            ('uz', 'O‘z mahallangiz tarixi', 'O‘z tumaningiz tarixi'),
            ('en', 'History of your mahalla', 'History of your district'),
            ('ru', 'Узнайте одну историю о махалле и сохраните её для соседей.', 'Узнайте одну историю о районе и сохраните её для соседей.'),
            ('uz', 'Mahalla haqida bitta hikoyani bilib, qo‘shnilar uchun saqlab qo‘ying.', 'Tuman haqida bitta hikoyani bilib, qo‘shnilar uchun saqlab qo‘ying.'),
            ('en', 'Learn one story about your mahalla and keep it for your neighbours.', 'Learn one story about your district and keep it for your neighbours.'),
            ('ru', 'Расспросите старших о прошлом махалли и запишите короткий рассказ.', 'Расспросите старших о прошлом района и запишите короткий рассказ.'),
            ('uz', 'Keksalar bilan mahalla o‘tmishi haqida suhbatlashing va qisqa hikoya yozing.', 'Keksalar bilan tuman o‘tmishi haqida suhbatlashing va qisqa hikoya yozing.'),
            ('en', 'Ask elders about the mahalla’s past and write a short story.', 'Ask elders about the district’s past and write a short story.'),
            ('ru', 'Шаги всей махалли', 'Шаги всего района'),
            ('uz', 'Butun mahalla qadamlari', 'Butun tuman qadamlari'),
            ('en', 'The whole mahalla’s steps', 'The whole district’s steps'),
            ('ru', '100 глав махалли', '100 глав района'),
            ('uz', 'Mahallaning 100 bobi', 'Tumanning 100 bobi'),
            ('en', '100 chapters of the mahalla', '100 chapters of the district'),
            ('ru', 'Неделя активных махаллей', 'Неделя активных районов'),
            ('uz', 'Faol mahallalar haftaligi', 'Faol tumanlar haftaligi'),
            ('en', 'Active mahallas week', 'Active districts week'),
            ('ru', 'День махалли', 'День района'),
            ('uz', 'Mahalla kuni', 'Tuman kuni'),
            ('en', 'Mahalla Day', 'District Day'),
            ('ru', 'Уютный платок в цветах махалли.', 'Уютный платок в цветах района.'),
            ('uz', 'Mahalla ranglaridagi shinam ro‘mol.', 'Tuman ranglaridagi shinam ro‘mol.'),
            ('en', 'A cosy scarf in mahalla colours.', 'A cosy scarf in district colours.'),
            ('ru', 'Венец махалли', 'Венец района'),
            ('uz', 'Mahalla toji', 'Tuman toji'),
            ('en', 'Mahalla crown', 'District crown'),
            ('ru', 'Венец для зверя, чья махалля не сдаётся.', 'Венец для зверя, чей район не сдаётся.'),
            ('uz', 'Mahallasi taslim bo‘lmaydigan maxluq uchun toj.', 'Tumani taslim bo‘lmaydigan maxluq uchun toj.'),
            ('en', 'A crown for the beast of a mahalla that never gives up.', 'A crown for the beast of a district that never gives up.'),
            ('ru', 'Ночная махалля', 'Ночной район'),
            ('uz', 'Tungi mahalla', 'Tungi tuman'),
            ('en', 'Night mahalla', 'Night district'),
            ('ru', 'В махалле вылупился первый зверь.', 'В районе вылупился первый зверь.'),
            ('uz', 'Mahallada birinchi maxluq tug‘ildi.', 'Tumanda birinchi maxluq tug‘ildi.'),
            ('en', 'The first beast hatched in the mahalla.', 'The first beast hatched in the district.'),
            ('ru', 'В махалле десять активных жителей.', 'В районе десять активных жителей.'),
            ('uz', 'Mahallada o‘nta faol aholi bor.', 'Tumanda o‘nta faol aholi bor.'),
            ('en', 'The mahalla has ten active residents.', 'The district has ten active residents.'),
            ('ru', 'Большая махалля', 'Большой район'),
            ('uz', 'Katta mahalla', 'Katta tuman'),
            ('en', 'Big mahalla', 'Big district'),
            ('ru', 'В махалле пятьдесят активных жителей.', 'В районе пятьдесят активных жителей.'),
            ('uz', 'Mahallada ellikta faol aholi bor.', 'Tumanda ellikta faol aholi bor.'),
            ('en', 'The mahalla has fifty active residents.', 'The district has fifty active residents.'),
            ('ru', 'Махалля накопила 500 очков опыта.', 'Район накопил 500 очков опыта.'),
            ('uz', 'Mahalla 500 tajriba balli to‘pladi.', 'Tuman 500 tajriba balli to‘pladi.'),
            ('en', 'The mahalla earned 500 experience points.', 'The district earned 500 experience points.'),
            ('ru', 'Сильная махалля', 'Сильный район'),
            ('uz', 'Kuchli mahalla', 'Kuchli tuman'),
            ('en', 'Strong mahalla', 'Strong district'),
            ('ru', 'Махалля накопила 2000 очков опыта.', 'Район накопил 2000 очков опыта.'),
            ('uz', 'Mahalla 2000 tajriba balli to‘pladi.', 'Tuman 2000 tajriba balli to‘pladi.'),
            ('en', 'The mahalla earned 2,000 experience points.', 'The district earned 2,000 experience points.'),
            ('ru', 'Легенда махалли', 'Легенда района'),
            ('uz', 'Mahalla afsonasi', 'Tuman afsonasi'),
            ('en', 'Mahalla legend', 'District legend'),
            ('ru', 'Махалля накопила 10 000 очков опыта.', 'Район накопил 10 000 очков опыта.'),
            ('uz', 'Mahalla 10 000 tajriba balli to‘pladi.', 'Tuman 10 000 tajriba balli to‘pladi.'),
            ('en', 'The mahalla earned 10,000 experience points.', 'The district earned 10,000 experience points.'),
            ('ru', 'Зверь махалли достиг 5 уровня.', 'Зверь района достиг 5 уровня.'),
            ('uz', 'Mahalla maxluqi 5-darajaga chiqdi.', 'Tuman maxluqi 5-darajaga chiqdi.'),
            ('en', 'The mahalla beast reached level 5.', 'The district beast reached level 5.'),
            ('ru', 'Зверь махалли достиг 10 уровня.', 'Зверь района достиг 10 уровня.'),
            ('uz', 'Mahalla maxluqi 10-darajaga chiqdi.', 'Tuman maxluqi 10-darajaga chiqdi.'),
            ('en', 'The mahalla beast reached level 10.', 'The district beast reached level 10.')
        ) as v(lang, old_text, new_text)
    loop
        for place in
            select c.table_name, c.column_name
            from information_schema.columns c
            where c.table_schema = 'public'
              and c.data_type = 'jsonb'
              and c.table_name in ('tasks', 'events', 'catalog_items', 'achievements', 'beast_species')
        loop
            execute format(
                'update public.%1$I set %2$I = jsonb_set(%2$I, array[$1], to_jsonb($3)) where %2$I ->> $1 = $2',
                place.table_name, place.column_name
            ) using pair.lang, pair.old_text, pair.new_text;
        end loop;
    end loop;
end
$$;

do $$
declare
    func record;
    pair record;
    body text;
begin
    for func in
        select p.oid
        from pg_proc p
        where p.pronamespace = 'public'::regnamespace
          and p.prokind = 'f'
          and p.prosrc ~ 'ахалл|[Mm]ahalla'
    loop
        body := pg_get_functiondef(func.oid);
        for pair in
            select * from (values
                ('Зверь вашей махалли', 'Зверь вашего района'),
                ('Mahallangiz maxluqi', 'Tumaningiz maxluqi'),
                ('Your mahalla beast', 'Your district beast'),
                ('Махалля справилась с общим заданием.', 'Район справился с общим заданием.'),
                ('Mahalla umumiy vazifani', 'Tuman umumiy vazifani'),
                ('Your mahalla completed a collective task.', 'Your district completed a collective task.'),
                ('Махалля завершила общее задание.', 'Район завершил общее задание.'),
                ('The mahalla finished a collective task.', 'The district finished a collective task.'),
                ('В вашей махалле появился', 'В вашем районе появился'),
                ('Mahallangizda ', 'Tumaningizda '),
                ('appeared in your mahalla', 'appeared in your district'),
                ('Махалля поднялась в лиге!', 'Район поднялся в лиге!'),
                ('Mahalla ligada ko‘tarildi!', 'Tuman ligada ko‘tarildi!'),
                ('Your mahalla moved up!', 'Your district moved up!')
            ) as v(old_text, new_text)
        loop
            body := replace(body, pair.old_text, pair.new_text);
        end loop;
        execute body;
    end loop;
end
$$;
