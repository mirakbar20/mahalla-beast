-- Mahalla Beast — seed data (idempotent)
-- Localized content: ru / uz / en

-- ---------------------------------------------------------------------------
-- Geography
-- ---------------------------------------------------------------------------

insert into public.countries (id, code, names, is_active) values
('10000000-0000-4000-8000-000000000001', 'uz',
 '{"ru":"Узбекистан","uz":"O‘zbekiston","en":"Uzbekistan"}', true)
on conflict (code) do nothing;

-- Regions, cities and districts come with migration 20261227000300_places_of_uzbekistan.sql.

-- Every one of them gets its district, where a beast lives, from migration 20261228000700_one_beast_per_district.sql.

-- ---------------------------------------------------------------------------
-- Beast species
-- ---------------------------------------------------------------------------

insert into public.beast_species (id, code, names, descriptions, rarity, palette, traits, is_active) values
('30000000-0000-4000-8000-000000000001', 'qumtosh',
 '{"ru":"Кумтош","uz":"Qumtosh","en":"Qumtosh"}',
 '{"ru":"Песчаный дух района: терпеливый, тёплый и очень преданный.","uz":"Tumanning qum ruhi: sabrli, iliq va juda sodiq.","en":"The sand spirit of the district: patient, warm and deeply loyal."}',
 'common',
 '{"primary":"#D9A253","secondary":"#8A5A2B","accent":"#FBE9C8","glow":"#F3C77A"}',
 '{"horn":"curved","ears":"pointy","tail":"fluffy","pattern":"stripes","eyes":"round"}', true),
('30000000-0000-4000-8000-000000000002', 'zumrad',
 '{"ru":"Зумрад","uz":"Zumrad","en":"Zumrad"}',
 '{"ru":"Изумрудный хранитель арыков и зелёных дворов.","uz":"Ariq va yashil hovlilarning zumrad qo‘riqchisi.","en":"Jade guardian of streams and green courtyards."}',
 'rare',
 '{"primary":"#2F7D5B","secondary":"#E3B23C","accent":"#EAF4DC","glow":"#8FE0A8"}',
 '{"horn":"crown","ears":"round","tail":"stub","pattern":"diamonds","eyes":"round"}', true),
('30000000-0000-4000-8000-000000000003', 'lochin',
 '{"ru":"Лочин","uz":"Lochin","en":"Lochin"}',
 '{"ru":"Степной сокол: смелый, быстрый и всегда первый на помощь.","uz":"Dasht lochini: jasur, tez va doim birinchi bo‘lib yordamga keladi.","en":"Steppe falcon: brave, fast and always first to help."}',
 'rare',
 '{"primary":"#3E6FA3","secondary":"#E0A43B","accent":"#F3E6CC","glow":"#9CC9F0"}',
 '{"horn":"single","ears":"tufted","tail":"long","pattern":"spots","eyes":"round"}', true),
('30000000-0000-4000-8000-000000000004', 'olov',
 '{"ru":"Олов","uz":"Olov","en":"Olov"}',
 '{"ru":"Дух огня и тёплых встреч у тандыра.","uz":"Olov va tandir yonidagi iliq uchrashuvlar ruhi.","en":"Spirit of fire and warm gatherings by the tandoor."}',
 'epic',
 '{"primary":"#B8452D","secondary":"#F2B33D","accent":"#FFE3C2","glow":"#FF9A5A"}',
 '{"horn":"twin","ears":"pointy","tail":"flame","pattern":"gradient","eyes":"round"}', true),
('30000000-0000-4000-8000-000000000005', 'suv',
 '{"ru":"Сув","uz":"Suv","en":"Suv"}',
 '{"ru":"Тихий водный дух, который освежает и успокаивает.","uz":"Tiniq va xotirjamlik bag‘ishlaydigan suv ruhi.","en":"A calm water spirit that refreshes and soothes."}',
 'common',
 '{"primary":"#2C8A9A","secondary":"#B8ECE6","accent":"#E8FAF8","glow":"#7FE3E0"}',
 '{"horn":"none","ears":"long","tail":"long","pattern":"spots","eyes":"round"}', true),
('30000000-0000-4000-8000-000000000006', 'yulduz',
 '{"ru":"Юлдуз","uz":"Yulduz","en":"Yulduz"}',
 '{"ru":"Звёздный покровитель ночных районов и добрых мечтаний.","uz":"Tungi tumanlar va ezgu orzularning yulduz homiysi.","en":"Starry patron of night districts and kind dreams."}',
 'legendary',
 '{"primary":"#5B4B9A","secondary":"#F2D16B","accent":"#EDE7FF","glow":"#C7B8FF"}',
 '{"horn":"antlers","ears":"tufted","tail":"fluffy","pattern":"diamonds","eyes":"round"}', true)
on conflict (code) do nothing;

-- ---------------------------------------------------------------------------
-- Tasks
-- ---------------------------------------------------------------------------

insert into public.tasks (id, code, category, scope, title, description, instructions, verification_type, target_value, unit, xp_reward, coin_reward, icon_key, min_level, is_active) values
('40000000-0000-4000-8000-000000000001', 'daily_water', 'physical', 'daily',
 '{"ru":"Стакан воды","uz":"Bir stakan suv","en":"A glass of water"}',
 '{"ru":"Начните день с простой заботы о себе.","uz":"Kunni o‘zingizga oddiy g‘amxo‘rlik bilan boshlang.","en":"Start the day with a simple act of self-care."}',
 '{"ru":"Выпейте стакан чистой воды и отметьте шаг.","uz":"Bir stakan toza suv iching va qadamni belgilang.","en":"Drink a glass of clean water and mark the step."}',
 'auto', 1, 'glasses', 20, 3, 'water', 1, true),
('40000000-0000-4000-8000-000000000002', 'daily_stretch', 'physical', 'daily',
 '{"ru":"Утренняя разминка","uz":"Tonggi mashq","en":"Morning stretch"}',
 '{"ru":"Пять минут движения, чтобы проснуться телом и мыслями.","uz":"Tana va fikr uyg‘onishi uchun besh daqiqa harakat.","en":"Five minutes of movement to wake your body and mind."}',
 '{"ru":"Разомните шею, плечи и спину.","uz":"Bo‘yin, yelka va belni qizdiring.","en":"Loosen your neck, shoulders and back."}',
 'auto', 1, 'times', 25, 5, 'stretch', 1, true),
('40000000-0000-4000-8000-000000000003', 'daily_walk', 'physical', 'daily',
 '{"ru":"Десять минут прогулки","uz":"O‘n daqiqa sayr","en":"Ten-minute walk"}',
 '{"ru":"Свежий воздух и шаги, которые считаются в пользу района.","uz":"Toza havo va tuman foydasiga hisoblanadigan qadamlar.","en":"Fresh air and steps that count towards your district."}',
 '{"ru":"Прогуляйтесь 10 минут без телефона в руках.","uz":"10 daqiqa qo‘lingizda telefonni ushlamasdan sayr qiling.","en":"Walk for 10 minutes without holding your phone."}',
 'auto', 10, 'minutes', 30, 5, 'walk', 1, true),
('40000000-0000-4000-8000-000000000004', 'daily_read', 'intellectual', 'daily',
 '{"ru":"Десять страниц книги","uz":"O‘n bet kitob","en":"Ten pages of a book"}',
 '{"ru":"Немного чтения каждый день — и мысли становятся шире.","uz":"Har kuni ozgina o‘qish — fikrlar kengayadi.","en":"A little reading every day widens your thinking."}',
 '{"ru":"Прочитайте 10 страниц бумажной или электронной книги.","uz":"Qog‘oz yoki elektron kitobdan 10 bet o‘qing.","en":"Read 10 pages of a paper or e-book."}',
 'auto', 10, 'pages', 25, 5, 'book', 1, true),
('40000000-0000-4000-8000-000000000005', 'daily_words', 'intellectual', 'daily',
 '{"ru":"Новые слова","uz":"Yangi so‘zlar","en":"New words"}',
 '{"ru":"Пополните словарный запас на несколько слов.","uz":"Lug‘atingizni bir necha so‘z bilan boyiting.","en":"Add a few words to your vocabulary."}',
 '{"ru":"Выучите пять новых слов или фраз.","uz":"Beshta yangi so‘z yoki iborani yodlang.","en":"Learn five new words or phrases."}',
 'auto', 5, 'words', 20, 3, 'words', 1, true),
('40000000-0000-4000-8000-000000000006', 'daily_gratitude', 'social', 'daily',
 '{"ru":"Скажите спасибо","uz":"Rahmat ayting","en":"Say thank you"}',
 '{"ru":"Доброе слово соседу или близкому возвращается сторицей.","uz":"Qo‘shni yoki yaqiningizga aytilgan yaxshi so‘z qaytib keladi.","en":"A kind word to a neighbour or loved one comes back tenfold."}',
 '{"ru":"Поблагодарите человека, который сегодня вам помог.","uz":"Bugun sizga yordam bergan insonga rahmat ayting.","en":"Thank someone who helped you today."}',
 'auto', 1, 'times', 15, 3, 'heart', 1, true),
('40000000-0000-4000-8000-000000000007', 'daily_meditation', 'intellectual', 'daily',
 '{"ru":"Минута тишины","uz":"Bir daqiqa sukunat","en":"A minute of quiet"}',
 '{"ru":"Пауза, чтобы услышать себя и успокоить мысли.","uz":"O‘zingizni eshitish va fikrlarni tinchlantirish uchun tanaffus.","en":"A pause to hear yourself and calm your thoughts."}',
 '{"ru":"Посидите минуту с закрытыми глазами и ровным дыханием.","uz":"Bir daqiqa ko‘zingizni yumib, bir tekis nafas oling.","en":"Sit for a minute with closed eyes and steady breathing."}',
 'auto', 1, 'minutes', 20, 3, 'calm', 1, true),
('40000000-0000-4000-8000-000000000008', 'daily_no_sugar', 'physical', 'daily',
 '{"ru":"День без лишнего сахара","uz":"Ortiqcha shakarsiz kun","en":"A day without extra sugar"}',
 '{"ru":"Выберите воду или чай без сахара вместо сладкого напитка.","uz":"Shirin ichimlik o‘rniga shakarli bo‘lmagan suv yoki choy tanlang.","en":"Choose water or unsweetened tea instead of a sugary drink."}',
 '{"ru":"Откажитесь от сладких напитков на весь день.","uz":"Kun davomida shirin ichimliklardan voz keching.","en":"Skip sugary drinks for the whole day."}',
 'auto', 1, 'days', 25, 5, 'leaf', 1, true),
('40000000-0000-4000-8000-000000000009', 'daily_smile', 'social', 'daily',
 '{"ru":"Улыбка соседу","uz":"Qo‘shniga tabassum","en":"Smile to a neighbour"}',
 '{"ru":"Тёплый взгляд и улыбка делают двор добрее.","uz":"Iliq nigoh va tabassum hovlini yanada mehribon qiladi.","en":"A warm look and a smile make the courtyard kinder."}',
 '{"ru":"Поздоровайтесь и улыбнитесь соседу.","uz":"Qo‘shniga salom bering va tabassum qiling.","en":"Greet a neighbour and smile."}',
 'auto', 1, 'times', 10, 2, 'smile', 1, true),
('40000000-0000-4000-8000-000000000010', 'weekly_steps', 'physical', 'weekly',
 '{"ru":"30 000 шагов за неделю","uz":"Haftada 30 000 qadam","en":"30,000 steps a week"}',
 '{"ru":"Большая цель движения, которую можно разбить на каждый день.","uz":"Har kunga bo‘lib tashlash mumkin bo‘lgan katta harakat maqsadi.","en":"A big movement goal you can split across the days."}',
 '{"ru":"Синхронизируйте шаги из Health Connect и отправьте результат.","uz":"Health Connect’dan qadamlarni sinxronlab, natijani yuboring.","en":"Sync steps from Health Connect and submit the result."}',
 'health_connect', 30000, 'steps', 80, 20, 'steps', 1, true),
('40000000-0000-4000-8000-000000000011', 'weekly_sport', 'physical', 'weekly',
 '{"ru":"Три тренировки","uz":"Uch mashg‘ulot","en":"Three workouts"}',
 '{"ru":"Любимая активность три раза за неделю.","uz":"Sevimli faoliyat haftada uch marta.","en":"Your favourite activity three times a week."}',
 '{"ru":"Выполните три тренировки и отметьте неделю.","uz":"Uchta mashg‘ulot bajaring va haftani belgilang.","en":"Complete three workouts and mark the week."}',
 'auto', 3, 'times', 60, 15, 'sport', 1, true),
('40000000-0000-4000-8000-000000000012', 'weekly_book', 'intellectual', 'weekly',
 '{"ru":"Глава книги за неделю","uz":"Haftada bir bob kitob","en":"A book chapter a week"}',
 '{"ru":"Одна глава, которая останется с вами надолго.","uz":"Uzoq vaqt xotiringizda qoladigan bitta bob.","en":"One chapter that stays with you for a long time."}',
 '{"ru":"Прочитайте главу и поделитесь одной мыслью с близким.","uz":"Bobni o‘qib, bir fikrni yaqiningiz bilan o‘rtoqlashing.","en":"Read a chapter and share one idea with someone close."}',
 'auto', 1, 'chapters', 60, 15, 'book', 1, true),
('40000000-0000-4000-8000-000000000013', 'weekly_eco', 'social', 'weekly',
 '{"ru":"Эко-привычка недели","uz":"Haftaning eko-odati","en":"Eco habit of the week"}',
 '{"ru":"Маленькое дело для чистоты двора и улицы.","uz":"Hovli va ko‘cha tozaligi uchun kichik ish.","en":"A small act for a cleaner courtyard and street."}',
 '{"ru":"Соберите мусор во дворе или сдайте вторсырьё. Фото подтвердит выполнение.","uz":"Hovlidagi chiqindini yig‘ing yoki ikkilamchi xomashyo topshiring. Foto tasdiqlaydi.","en":"Collect litter in the yard or recycle. A photo confirms the task."}',
 'photo', 1, 'times', 50, 10, 'eco', 1, true),
('40000000-0000-4000-8000-000000000014', 'seasonal_marathon', 'physical', 'seasonal',
 '{"ru":"Сезонный марафон шагов","uz":"Mavsumiy qadam marafoni","en":"Seasonal step marathon"}',
 '{"ru":"Двести тысяч шагов за сезон вместе с районом.","uz":"Tuman bilan birga mavsumda ikki yuz ming qadam.","en":"Two hundred thousand steps this season with your district."}',
 '{"ru":"Накапливайте шаги и отправьте данные Health Connect один раз в сезон.","uz":"Qadamlarni to‘plang va mavsumda bir marta Health Connect ma’lumotlarini yuboring.","en":"Accumulate steps and submit Health Connect data once per season."}',
 'health_connect', 200000, 'steps', 250, 60, 'marathon', 1, true),
('40000000-0000-4000-8000-000000000015', 'seasonal_history', 'intellectual', 'seasonal',
 '{"ru":"История своего района","uz":"O‘z tumaningiz tarixi","en":"History of your district"}',
 '{"ru":"Узнайте одну историю о районе и сохраните её для соседей.","uz":"Tuman haqida bitta hikoyani bilib, qo‘shnilar uchun saqlab qo‘ying.","en":"Learn one story about your district and keep it for your neighbours."}',
 '{"ru":"Расспросите старших о прошлом района и запишите короткий рассказ.","uz":"Keksalar bilan tuman o‘tmishi haqida suhbatlashing va qisqa hikoya yozing.","en":"Ask elders about the district’s past and write a short story."}',
 'auto', 1, 'stories', 150, 40, 'history', 1, true),
('40000000-0000-4000-8000-000000000016', 'seasonal_garden', 'creative', 'seasonal',
 '{"ru":"Зелёный уголок","uz":"Yashil burchak","en":"A green corner"}',
 '{"ru":"Посадите растение во дворе или на подоконнике.","uz":"Hovlida yoki deraza tokchasida o‘simlik ekib qo‘ying.","en":"Plant something in the yard or on your windowsill."}',
 '{"ru":"Посадите и полейте растение, затем сделайте фото.","uz":"O‘simlik ekib, sug‘orib, foto oling.","en":"Plant and water a plant, then take a photo."}',
 'photo', 1, 'times', 120, 35, 'plant', 1, true),
('40000000-0000-4000-8000-000000000017', 'group_steps', 'collective', 'group',
 '{"ru":"Шаги всего района","uz":"Butun tuman qadamlari","en":"The whole district’s steps"}',
 '{"ru":"Общая цель: вместе пройти 500 отметок активности за неделю.","uz":"Umumiy maqsad: haftada birgalikda 500 faollik belgisini bosib o‘tish.","en":"Collective goal: 500 activity check-ins together this week."}',
 '{"ru":"Каждый житель может внести один вклад в день.","uz":"Har bir aholi kunda bitta hissa qo‘shishi mumkin.","en":"Every resident can contribute once a day."}',
 'auto', 500, 'contributions', 50, 10, 'collective', 1, true),
('40000000-0000-4000-8000-000000000018', 'group_cleanup', 'collective', 'group',
 '{"ru":"Чистый двор вместе","uz":"Hovilni birgalikda tozalash","en":"Clean courtyard together"}',
 '{"ru":"Общий субботник: 30 вкладов до конца недели.","uz":"Umumiy hashar: hafta oxirigacha 30 hissa.","en":"Community clean-up: 30 contributions by the end of the week."}',
 '{"ru":"Уберите свою часть двора и отметьте вклад.","uz":"Hovlida o‘z qismingizni tozalab, hissani belgilang.","en":"Tidy your part of the courtyard and mark a contribution."}',
 'auto', 30, 'contributions', 60, 15, 'broom', 1, true),
('40000000-0000-4000-8000-000000000019', 'group_read', 'collective', 'group',
 '{"ru":"100 глав района","uz":"Tumanning 100 bobi","en":"100 chapters of the district"}',
 '{"ru":"Общее чтение: вместе прочитать 100 глав за неделю.","uz":"Birgalikda o‘qish: haftada 100 bob o‘qish.","en":"Reading together: 100 chapters this week."}',
 '{"ru":"Прочитайте несколько страниц и отметьте вклад один раз в день.","uz":"Bir necha bet o‘qib, kunda bir marta hissa belgilang.","en":"Read a few pages and mark one contribution per day."}',
 'auto', 100, 'contributions', 50, 10, 'book', 1, true),
('40000000-0000-4000-8000-000000000020', 'event_spring', 'creative', 'event',
 '{"ru":"Весеннее настроение","uz":"Bahoriy kayfiyat","en":"Spring mood"}',
 '{"ru":"Сделайте что-то доброе для двора этой весной.","uz":"Bu bahor hovlingiz uchun yaxshi bir ish qiling.","en":"Do something kind for your courtyard this spring."}',
 '{"ru":"Посадите цветок, помогите соседу или украсьте подъезд.","uz":"Gul ekib, qo‘shniga yordam bering yoki kirish joyni bezang.","en":"Plant a flower, help a neighbour or decorate the entrance."}',
 'auto', 1, 'times', 40, 10, 'flower', 1, true),
('40000000-0000-4000-8000-000000000021', 'event_neighbors', 'social', 'event',
 '{"ru":"Соседская помощь","uz":"Qo‘shniga yordam","en":"Neighbourly help"}',
 '{"ru":"Помогите тому, кому сейчас нужна поддержка.","uz":"Hozir yordamga muhtoj kishiga ko‘maklashing.","en":"Help someone who needs support right now."}',
 '{"ru":"Спросите соседей, нужна ли помощь, и сделайте доброе дело.","uz":"Qo‘shnilardan yordam kerakligini so‘rab, yaxshi ish qiling.","en":"Ask neighbours if they need help and do a good deed."}',
 'auto', 1, 'times', 35, 8, 'hands', 1, true)
on conflict (code) do nothing;

insert into public.task_rewards (task_id, kind, amount)
select t.id, 'coins', 10
from public.tasks t
where t.code = 'weekly_steps'
  and not exists (select 1 from public.task_rewards tr where tr.task_id = t.id and tr.kind = 'coins' and tr.amount = 10);

-- ---------------------------------------------------------------------------
-- Events
-- ---------------------------------------------------------------------------

insert into public.events (id, code, type, title, description, starts_at, ends_at, goal_type, goal_target, reward, conditions, is_active, guest_allowed) values
('50000000-0000-4000-8000-000000000001', 'weekly_competition', 'weekly',
 '{"ru":"Неделя активных районов","uz":"Faol tumanlar haftaligi","en":"Active districts week"}',
 '{"ru":"Наберите 200 XP за неделю и получите награду.","uz":"Haftada 200 XP to‘plab, mukofot oling.","en":"Earn 200 XP this week and claim a reward."}',
 now() - interval '2 days', now() + interval '5 days', 'xp', 200,
 '{"xp":50,"coins":30}'::jsonb, '{}'::jsonb, true, false),
('50000000-0000-4000-8000-000000000002', 'spring_navruz', 'seasonal',
 '{"ru":"Весенний Навруз","uz":"Bahorgi Navro‘z","en":"Spring Navruz"}',
 '{"ru":"Сезонная цель: 800 XP, 120 XP и 80 монет в награду.","uz":"Mavsumiy maqsad: 800 XP, mukofot 120 XP va 80 tanga.","en":"Seasonal goal: 800 XP, reward 120 XP and 80 coins."}',
 now() - interval '10 days', now() + interval '45 days', 'xp', 800,
 '{"xp":120,"coins":80}'::jsonb, '{}'::jsonb, true, true),
('50000000-0000-4000-8000-000000000003', 'mahalla_day', 'special',
 '{"ru":"День района","uz":"Tuman kuni","en":"District Day"}',
 '{"ru":"Специальное событие: 300 XP за неделю, награда 60 монет и 40 XP.","uz":"Maxsus voqea: haftada 300 XP, mukofot 60 tanga va 40 XP.","en":"Special event: 300 XP in a week, reward 60 coins and 40 XP."}',
 now() - interval '1 day', now() + interval '6 days', 'xp', 300,
 '{"xp":40,"coins":60}'::jsonb, '{}'::jsonb, true, true)
on conflict (code) do update set
    starts_at = excluded.starts_at,
    ends_at = excluded.ends_at,
    is_active = excluded.is_active,
    guest_allowed = excluded.guest_allowed;

-- ---------------------------------------------------------------------------
-- Catalog items (cosmetic only)
-- ---------------------------------------------------------------------------

insert into public.catalog_items (id, code, category, rarity, name, description, currency, price, preview_key, metadata, is_active) values
('60000000-0000-4000-8000-000000000001', 'skin_sand', 'skin', 'common',
 '{"ru":"Песчаное сияние","uz":"Qum yog‘dusi","en":"Sand glow"}',
 '{"ru":"Тёплый свет вокруг зверя, как пески Кызылкума на закате.","uz":"Maxluq atrofida shom paytidagi Qizilqum qumlaridek iliq nur.","en":"A warm light around your beast, like the Kyzylkum sands at sunset."}',
 'coins', 150, 'skin_sand', '{"slot":"skin"}', true),
('60000000-0000-4000-8000-000000000002', 'skin_emerald', 'skin', 'rare',
 '{"ru":"Изумрудное сияние","uz":"Zumrad yog‘dusi","en":"Emerald glow"}',
 '{"ru":"Зелёный свет вокруг зверя для особых дней.","uz":"Maxsus kunlar uchun maxluq atrofida yashil nur.","en":"A green light around your beast for special days."}',
 'coins', 320, 'skin_emerald', '{"slot":"skin"}', true),
('60000000-0000-4000-8000-000000000003', 'skin_sky', 'skin', 'rare',
 '{"ru":"Небесное сияние","uz":"Osmon yog‘dusi","en":"Sky glow"}',
 '{"ru":"Голубой свет вокруг зверя, будто утреннее небо над куполами.","uz":"Maxluq atrofida gumbazlar ustidagi tong osmonidek moviy nur.","en":"A blue light around your beast, like the morning sky above the domes."}',
 'coins', 340, 'skin_sky', '{"slot":"skin"}', true),
('60000000-0000-4000-8000-000000000004', 'acc_scarf', 'accessory', 'common',
 '{"ru":"Полосатый платок","uz":"Chiziqli ro‘mol","en":"Striped scarf"}',
 '{"ru":"Уютный платок в цветах района.","uz":"Tuman ranglaridagi shinam ro‘mol.","en":"A cosy scarf in district colours."}',
 'coins', 120, 'acc_scarf', '{"slot":"accessory"}', true),
('60000000-0000-4000-8000-000000000005', 'acc_earring', 'accessory', 'common',
 '{"ru":"Золотая серьга","uz":"Oltin sirg‘a","en":"Golden earring"}',
 '{"ru":"Маленькая золотая деталь для выразительного образа.","uz":"Ifodali qiyofa uchun kichik oltin tafsilot.","en":"A small golden detail for a striking look."}',
 'coins', 140, 'acc_earring', '{"slot":"accessory"}', true),
('60000000-0000-4000-8000-000000000006', 'acc_crown', 'accessory', 'legendary',
 '{"ru":"Венец района","uz":"Tuman toji","en":"District crown"}',
 '{"ru":"Венец для зверя, чей район не сдаётся.","uz":"Tumani taslim bo‘lmaydigan maxluq uchun toj.","en":"A crown for the beast of a district that never gives up."}',
 'crystals', 45, 'acc_crown', '{"slot":"accessory"}', true),
('60000000-0000-4000-8000-000000000007', 'effect_fireflies','effect', 'common',
 '{"ru":"Светлячки двора","uz":"Hovli chiroqlari","en":"Courtyard fireflies"}',
 '{"ru":"Тёплые искорки, которые кружат рядом со зверем.","uz":"Maxluq atrofida aylanadigan iliq uchqunlar.","en":"Warm sparks circling around your beast."}',
 'coins', 200, 'effect_fireflies', '{"slot":"effect"}', true),
('60000000-0000-4000-8000-000000000008', 'effect_sparkle', 'effect', 'epic',
 '{"ru":"Искры радости","uz":"Quvonch uchqunlari","en":"Sparks of joy"}',
 '{"ru":"Яркие звёздочки на каждый уровень.","uz":"Har bir darajada yorqin yulduzchalar.","en":"Bright little stars for every level-up."}',
 'crystals', 25, 'effect_sparkle', '{"slot":"effect"}', true),
('60000000-0000-4000-8000-000000000009', 'decor_lantern', 'decoration', 'common',
 '{"ru":"Фонарь у ворот","uz":"Darvoza yonidagi chiroq","en":"Lantern by the gate"}',
 '{"ru":"Тёплый свет для вечерних встреч соседей.","uz":"Kechki qo‘shni uchrashuvlari uchun iliq yorug‘lik.","en":"Warm light for evening neighbour gatherings."}',
 'coins', 100, 'decor_lantern', '{"slot":"decoration"}', true),
('60000000-0000-4000-8000-000000000010', 'decor_tree', 'decoration', 'rare',
 '{"ru":"Дерево у дома","uz":"Uy yonidagi daraxt","en":"Tree by the house"}',
 '{"ru":"Зелёный символ дружного двора.","uz":"Ahil hovlining yashil ramzi.","en":"A green symbol of a friendly courtyard."}',
 'coins', 180, 'decor_tree', '{"slot":"decoration"}', true),
('60000000-0000-4000-8000-000000000011', 'theme_night', 'theme', 'special',
 '{"ru":"Ночной район","uz":"Tungi tuman","en":"Night district"}',
 '{"ru":"Тёмная тема с тёплым светом фонарей.","uz":"Iliq chiroq nurli qorong‘i mavzu.","en":"A dark theme with warm lantern light."}',
 'crystals', 40, 'theme_night', '{"slot":"theme"}', true),
('60000000-0000-4000-8000-000000000012', 'theme_paper', 'theme', 'common',
 '{"ru":"Тёплая бумага","uz":"Iliq qog‘oz","en":"Warm paper"}',
 '{"ru":"Светлая тема в оттенках утреннего хлеба и чая.","uz":"Tonggi non va choy ranglaridagi yorug‘ mavzu.","en":"A light theme in the tones of morning bread and tea."}',
 'coins', 260, 'theme_paper', '{"slot":"theme"}', true)
on conflict (code) do nothing;

-- ---------------------------------------------------------------------------
-- Achievements
-- ---------------------------------------------------------------------------

insert into public.achievements (id, code, title, description, icon_key, condition, is_active) values
('70000000-0000-4000-8000-000000000001', 'first_hatch',
 '{"ru":"Первое дыхание","uz":"Birinchi nafas","en":"First breath"}',
 '{"ru":"В районе вылупился первый зверь.","uz":"Tumanda birinchi maxluq tug‘ildi.","en":"The first beast hatched in the district."}',
 'hatch', '{"type":"beast_exists"}', true),
('70000000-0000-4000-8000-000000000002', 'ten_members',
 '{"ru":"Десять соседей","uz":"O‘n qo‘shni","en":"Ten neighbours"}',
 '{"ru":"В районе десять активных жителей.","uz":"Tumanda o‘nta faol aholi bor.","en":"The district has ten active residents."}',
 'people', '{"type":"members","value":10}', true),
('70000000-0000-4000-8000-000000000003', 'fifty_members',
 '{"ru":"Большой район","uz":"Katta tuman","en":"Big district"}',
 '{"ru":"В районе пятьдесят активных жителей.","uz":"Tumanda ellikta faol aholi bor.","en":"The district has fifty active residents."}',
 'people', '{"type":"members","value":50}', true),
('70000000-0000-4000-8000-000000000004', 'district_xp_500',
 '{"ru":"Первые 500 XP","uz":"Birinchi 500 XP","en":"First 500 XP"}',
 '{"ru":"Район накопил 500 очков опыта.","uz":"Tuman 500 tajriba balli to‘pladi.","en":"The district earned 500 experience points."}',
 'xp', '{"type":"xp","value":500}', true),
('70000000-0000-4000-8000-000000000005', 'district_xp_2000',
 '{"ru":"Сильный район","uz":"Kuchli tuman","en":"Strong district"}',
 '{"ru":"Район накопил 2000 очков опыта.","uz":"Tuman 2000 tajriba balli to‘pladi.","en":"The district earned 2,000 experience points."}',
 'xp', '{"type":"xp","value":2000}', true),
('70000000-0000-4000-8000-000000000006', 'district_xp_10000',
 '{"ru":"Легенда района","uz":"Tuman afsonasi","en":"District legend"}',
 '{"ru":"Район накопил 10 000 очков опыта.","uz":"Tuman 10 000 tajriba balli to‘pladi.","en":"The district earned 10,000 experience points."}',
 'xp', '{"type":"xp","value":10000}', true),
('70000000-0000-4000-8000-000000000007', 'beast_level_5',
 '{"ru":"Зверь растёт","uz":"Maxluq o‘smoqda","en":"The beast grows"}',
 '{"ru":"Зверь района достиг 5 уровня.","uz":"Tuman maxluqi 5-darajaga chiqdi.","en":"The district beast reached level 5."}',
 'level', '{"type":"beast_level","value":5}', true),
('70000000-0000-4000-8000-000000000008', 'beast_level_10',
 '{"ru":"Взрослый зверь","uz":"Ulg‘aygan maxluq","en":"Adult beast"}',
 '{"ru":"Зверь района достиг 10 уровня.","uz":"Tuman maxluqi 10-darajaga chiqdi.","en":"The district beast reached level 10."}',
 'level', '{"type":"beast_level","value":10}', true)
on conflict (code) do nothing;
