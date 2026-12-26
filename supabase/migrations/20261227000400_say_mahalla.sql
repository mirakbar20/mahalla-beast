-- A resident lives in a mahalla. "District" now means the administrative district above it, so the texts of tasks,
-- achievements, items, events and notifications say "mahalla" too. Texts edited in the admin panel stay as they are:
-- only a text equal to the old one is replaced.

do $$
declare
    pair record;
    place record;
begin
    for pair in
        select * from (values
            ('ru', 'Район мастерских и чайхан, где каждый вечер пахнет свежим хлебом.', 'Махалля мастерских и чайхан, где каждый вечер пахнет свежим хлебом.'),
            ('uz', 'Ustaxonalar va choyxonalar tumani, har kechda yangi non hidi keladi.', 'Ustaxonalar va choyxonalar mahallasi, har kechda yangi non hidi keladi.'),
            ('en', 'A district of workshops and chaikhanas, smelling of fresh bread every evening.', 'A mahalla of workshops and chaikhanas, smelling of fresh bread every evening.'),
            ('ru', 'Большой и дружный район, где дворы превращаются в общие гостиные.', 'Большая и дружная махалля, где дворы превращаются в общие гостиные.'),
            ('uz', 'Katta va ahil tuman, hovlilari umumiy mehmonxonaga aylanadi.', 'Katta va ahil mahalla, hovlilari umumiy mehmonxonaga aylanadi.'),
            ('en', 'A big, close-knit district whose courtyards turn into shared living rooms.', 'A big, close-knit mahalla whose courtyards turn into shared living rooms.'),
            ('ru', 'Район у великой площади, где тени куполов ложатся на утренний хлеб.', 'Махалля у великой площади, где тени куполов ложатся на утренний хлеб.'),
            ('uz', 'Buyuk maydon yonidagi tuman, gumbazlar soyasi tonggi nonga tushadi.', 'Buyuk maydon yonidagi mahalla, gumbazlar soyasi tonggi nonga tushadi.'),
            ('en', 'A district by the great square where dome shadows fall on morning bread.', 'A mahalla by the great square where dome shadows fall on morning bread.'),
            ('ru', 'Район садов и поэзии, где любят и работать, и читать стихи.', 'Махалля садов и поэзии, где любят и работать, и читать стихи.'),
            ('uz', 'Bog‘lar va she’riyat tumani, bu yerda ishlashni ham, she’r o‘qishni ham yaxshi ko‘radilar.', 'Bog‘lar va she’riyat mahallasi, bu yerda ishlashni ham, she’r o‘qishni ham yaxshi ko‘radilar.'),
            ('en', 'A district of gardens and poetry where people love work and verse alike.', 'A mahalla of gardens and poetry where people love work and verse alike.'),
            ('ru', 'Самый весенний район города: здесь первыми накрывают дастархан.', 'Самая весенняя махалля города: здесь первыми накрывают дастархан.'),
            ('uz', 'Shaharning eng bahoriy tumani: bu yerda dasturxonni birinchi bo‘lib yozadilar.', 'Shaharning eng bahoriy mahallasi: bu yerda dasturxonni birinchi bo‘lib yozadilar.'),
            ('en', 'The most spring-like district: the first to spread the dastarkhan.', 'The most spring-like mahalla: the first to spread the dastarkhan.'),
            ('ru', 'Южный район у древних стен, известный гостеприимством.', 'Южная махалля у древних стен, известная гостеприимством.'),
            ('uz', 'Qadimiy devorlar yonidagi jonubiy tuman, mehmondo‘stligi bilan mashhur.', 'Qadimiy devorlar yonidagi janubiy mahalla, mehmondo‘stligi bilan mashhur.'),
            ('en', 'A southern district by ancient walls, famous for hospitality.', 'A southern mahalla by ancient walls, famous for hospitality.'),
            ('ru', 'Свежий воздух и шаги, которые считаются в пользу района.', 'Свежий воздух и шаги, которые считаются в пользу махалли.'),
            ('uz', 'Toza havo va tuman foydasiga hisoblanadigan qadamlar.', 'Toza havo va mahalla foydasiga hisoblanadigan qadamlar.'),
            ('en', 'Fresh air and steps that count towards your district.', 'Fresh air and steps that count towards your mahalla.'),
            ('ru', 'Двести тысяч шагов за сезон вместе с районом.', 'Двести тысяч шагов за сезон вместе с махаллей.'),
            ('uz', 'Tuman bilan birga mavsumda ikki yuz ming qadam.', 'Mahalla bilan birga mavsumda ikki yuz ming qadam.'),
            ('en', 'Two hundred thousand steps this season with your district.', 'Two hundred thousand steps this season with your mahalla.'),
            ('ru', 'Узнайте одну историю о районе и сохраните её для соседей.', 'Узнайте одну историю о махалле и сохраните её для соседей.'),
            ('uz', 'Tuman haqida bitta hikoyani bilib, qo‘shnilar uchun saqlab qo‘ying.', 'Mahalla haqida bitta hikoyani bilib, qo‘shnilar uchun saqlab qo‘ying.'),
            ('en', 'Learn one story about your district and keep it for your neighbours.', 'Learn one story about your mahalla and keep it for your neighbours.'),
            ('ru', 'Расспросите старших о прошлом района и запишите короткий рассказ.', 'Расспросите старших о прошлом махалли и запишите короткий рассказ.'),
            ('uz', 'Keksalar bilan tuman o‘tmishi haqida suhbatlashing va qisqa hikoya yozing.', 'Keksalar bilan mahalla o‘tmishi haqida suhbatlashing va qisqa hikoya yozing.'),
            ('en', 'Ask elders about the district’s past and write a short story.', 'Ask elders about the mahalla’s past and write a short story.'),
            ('ru', 'Шаги всего района', 'Шаги всей махалли'),
            ('uz', 'Butun tuman qadamlari', 'Butun mahalla qadamlari'),
            ('en', 'The whole district’s steps', 'The whole mahalla’s steps'),
            ('ru', '100 глав района', '100 глав махалли'),
            ('uz', 'Tumanning 100 bobi', 'Mahallaning 100 bobi'),
            ('en', '100 chapters of the district', '100 chapters of the mahalla'),
            ('ru', 'Неделя активных районов', 'Неделя активных махаллей'),
            ('uz', 'Faol tumanlar haftaligi', 'Faol mahallalar haftaligi'),
            ('en', 'Active districts week', 'Active mahallas week'),
            ('ru', 'Венец для зверя, чей район не сдаётся.', 'Венец для зверя, чья махалля не сдаётся.'),
            ('uz', 'Tumani taslim bo‘lmaydigan maxluq uchun toj.', 'Mahallasi taslim bo‘lmaydigan maxluq uchun toj.'),
            ('en', 'A crown for the beast of a district that never gives up.', 'A crown for the beast of a mahalla that never gives up.'),
            ('ru', 'В районе вылупился первый зверь.', 'В махалле вылупился первый зверь.'),
            ('uz', 'Tumanda birinchi maxluq tug‘ildi.', 'Mahallada birinchi maxluq tug‘ildi.'),
            ('en', 'The first beast hatched in the district.', 'The first beast hatched in the mahalla.'),
            ('ru', 'В районе десять активных жителей.', 'В махалле десять активных жителей.'),
            ('uz', 'Tumanda o‘nta faol aholi bor.', 'Mahallada o‘nta faol aholi bor.'),
            ('en', 'The district has ten active residents.', 'The mahalla has ten active residents.'),
            ('ru', 'В районе пятьдесят активных жителей.', 'В махалле пятьдесят активных жителей.'),
            ('uz', 'Tumanda ellikta faol aholi bor.', 'Mahallada ellikta faol aholi bor.'),
            ('en', 'The district has fifty active residents.', 'The mahalla has fifty active residents.'),
            ('ru', 'Район накопил 500 очков опыта.', 'Махалля накопила 500 очков опыта.'),
            ('uz', 'Tuman 500 tajriba balli to‘pladi.', 'Mahalla 500 tajriba balli to‘pladi.'),
            ('en', 'The district earned 500 experience points.', 'The mahalla earned 500 experience points.'),
            ('ru', 'Сильный район', 'Сильная махалля'),
            ('uz', 'Kuchli tuman', 'Kuchli mahalla'),
            ('en', 'Strong district', 'Strong mahalla'),
            ('ru', 'Район накопил 2000 очков опыта.', 'Махалля накопила 2000 очков опыта.'),
            ('uz', 'Tuman 2000 tajriba balli to‘pladi.', 'Mahalla 2000 tajriba balli to‘pladi.'),
            ('en', 'The district earned 2,000 experience points.', 'The mahalla earned 2,000 experience points.'),
            ('ru', 'Район накопил 10 000 очков опыта.', 'Махалля накопила 10 000 очков опыта.'),
            ('uz', 'Tuman 10 000 tajriba balli to‘pladi.', 'Mahalla 10 000 tajriba balli to‘pladi.'),
            ('en', 'The district earned 10,000 experience points.', 'The mahalla earned 10,000 experience points.'),
            ('ru', 'Зверь района достиг 5 уровня.', 'Зверь махалли достиг 5 уровня.'),
            ('uz', 'Tuman maxluqi 5-darajaga chiqdi.', 'Mahalla maxluqi 5-darajaga chiqdi.'),
            ('en', 'The district beast reached level 5.', 'The mahalla beast reached level 5.'),
            ('ru', 'Зверь района достиг 10 уровня.', 'Зверь махалли достиг 10 уровня.'),
            ('uz', 'Tuman maxluqi 10-darajaga chiqdi.', 'Mahalla maxluqi 10-darajaga chiqdi.'),
            ('en', 'The district beast reached level 10.', 'The mahalla beast reached level 10.')
        ) as v(lang, old_text, new_text)
    loop
        for place in
            select c.table_name, c.column_name
            from information_schema.columns c
            where c.table_schema = 'public'
              and c.data_type = 'jsonb'
              and c.table_name in ('districts', 'tasks', 'events', 'catalog_items', 'achievements')
        loop
            execute format(
                'update public.%1$I set %2$I = jsonb_set(%2$I, array[$1], to_jsonb($3)) where %2$I ->> $1 = $2',
                place.table_name, place.column_name
            ) using pair.lang, pair.old_text, pair.new_text;
        end loop;
    end loop;
end
$$;

-- The notifications are written by functions. Only their words change, so the current body is taken and saved again.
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
          and p.prosrc ~ 'Район|район|[Tt]uman'
    loop
        body := pg_get_functiondef(func.oid);
        for pair in
            select * from (values
                ('Зверь вашего района', 'Зверь вашей махалли'),
                ('Tumaningiz maxluqi', 'Mahallangiz maxluqi'),
                ('Your district beast', 'Your mahalla beast'),
                ('Район справился с общим заданием.', 'Махалля справилась с общим заданием.'),
                ('Tuman umumiy vazifani', 'Mahalla umumiy vazifani'),
                ('Your district completed a collective task.', 'Your mahalla completed a collective task.'),
                ('Район завершил общее задание.', 'Махалля завершила общее задание.'),
                ('The district finished a collective task.', 'The mahalla finished a collective task.'),
                ('В вашем районе появился', 'В вашей махалле появился'),
                ('Tumaningizda ', 'Mahallangizda '),
                ('appeared in your district', 'appeared in your mahalla')
            ) as v(old_text, new_text)
        loop
            body := replace(body, pair.old_text, pair.new_text);
        end loop;
        execute body;
    end loop;
end
$$;
