-- Four neighbours join the game: Kazakhstan, Kyrgyzstan, Tajikistan and Turkmenistan, 33 teams in all.
-- As in Uzbekistan, a region and its main city are one team, and a large city without a region of its own takes the region
-- around it: Astana plays for Akmola, Osh for its region, Dushanbe for the districts of republican subordination.
-- Jalal-Abad has been called Manas since autumn 2025; the region keeps its name, and the search knows both.
-- Sources: en.wikipedia.org, "Regions of Kazakhstan", "Regions of Kyrgyzstan", "Regions of Tajikistan", "Regions of
-- Turkmenistan". The file can be run again: it changes nothing the second time.

insert into public.countries (id, code, names, is_active)
select v.id::uuid, v.code, v.names, true
from (values
('46c837f0-8628-5c82-ad28-2b6c3abf6b96', 'kz', '{"ru":"Казахстан","uz":"Qozog‘iston","en":"Kazakhstan"}'::jsonb),
('ed773dc0-9bdf-5929-b581-c34888cf84d8', 'kg', '{"ru":"Кыргызстан","uz":"Qirg‘iziston","en":"Kyrgyzstan"}'::jsonb),
('0089c451-8515-5192-873f-98334fb8b8b1', 'tj', '{"ru":"Таджикистан","uz":"Tojikiston","en":"Tajikistan"}'::jsonb),
('149eaa35-5ea4-502b-8371-25df6092cb33', 'tm', '{"ru":"Туркменистан","uz":"Turkmaniston","en":"Turkmenistan"}'::jsonb)
) as v(id, code, names)
on conflict (code) do nothing;

insert into public.regions (id, country_id, slug, names)
select v.id::uuid, c.id, v.slug, v.names
from (values
('e9b1befb-11d9-5a4a-bb82-0b4efe1350ac', 'kz', 'kz_astana', '{"ru":"Астана и Акмолинская область","uz":"Ostona va Aqmola viloyati","en":"Astana and Akmola Region"}'::jsonb),
('e29fea37-1897-5e05-9bb5-4cbe6e710617', 'kz', 'kz_almaty', '{"ru":"Алматы и область","uz":"Olmaota va viloyati","en":"Almaty and region"}'::jsonb),
('0105a77c-b93f-58c8-9c39-ab9d9b768f67', 'kz', 'kz_shymkent', '{"ru":"Шымкент и Туркестанская область","uz":"Chimkent va Turkiston viloyati","en":"Shymkent and Turkistan Region"}'::jsonb),
('35af7d34-6aae-5012-944b-f331aadb247a', 'kz', 'kz_aktobe', '{"ru":"Актюбинская область","uz":"Aqto‘be viloyati","en":"Aktobe Region"}'::jsonb),
('b3a7f09d-7110-564f-a363-87590cc360a3', 'kz', 'kz_atyrau', '{"ru":"Атырауская область","uz":"Atirau viloyati","en":"Atyrau Region"}'::jsonb),
('be8504fa-d44a-5dd8-aba1-592be84fb84e', 'kz', 'kz_west', '{"ru":"Западно-Казахстанская область","uz":"G‘arbiy Qozog‘iston viloyati","en":"West Kazakhstan Region"}'::jsonb),
('fee6347e-22fd-5e61-a97c-a33fcb0b5a9a', 'kz', 'kz_zhambyl', '{"ru":"Жамбылская область","uz":"Jambil viloyati","en":"Jambyl Region"}'::jsonb),
('b5e20635-e65d-55ec-ad9e-61287d5cfad3', 'kz', 'kz_zhetysu', '{"ru":"Область Жетысу","uz":"Jetisuv viloyati","en":"Jetisu Region"}'::jsonb),
('b9a999a5-daf1-54c6-a390-043d45d91b66', 'kz', 'kz_karaganda', '{"ru":"Карагандинская область","uz":"Qarag‘anda viloyati","en":"Karaganda Region"}'::jsonb),
('5d47f810-c5dc-5e82-b932-bb729092369c', 'kz', 'kz_kostanay', '{"ru":"Костанайская область","uz":"Qostanay viloyati","en":"Kostanay Region"}'::jsonb),
('8148bfa9-b90e-565c-b3ba-8c6bdd5de965', 'kz', 'kz_kyzylorda', '{"ru":"Кызылординская область","uz":"Qizilo‘rda viloyati","en":"Kyzylorda Region"}'::jsonb),
('e5342942-4538-5eb5-9a22-9cc8b872980d', 'kz', 'kz_mangystau', '{"ru":"Мангистауская область","uz":"Mang‘istau viloyati","en":"Mangystau Region"}'::jsonb),
('eda36d2b-386d-5406-a7bc-4ad854edf7b0', 'kz', 'kz_pavlodar', '{"ru":"Павлодарская область","uz":"Pavlodar viloyati","en":"Pavlodar Region"}'::jsonb),
('38d3b3f6-373e-55ad-9e14-df3092a45ded', 'kz', 'kz_north', '{"ru":"Северо-Казахстанская область","uz":"Shimoliy Qozog‘iston viloyati","en":"North Kazakhstan Region"}'::jsonb),
('f5daa29e-87c8-5cbe-9a88-4321a1ce0092', 'kz', 'kz_east', '{"ru":"Восточно-Казахстанская область","uz":"Sharqiy Qozog‘iston viloyati","en":"East Kazakhstan Region"}'::jsonb),
('374e7b56-4041-55d0-9587-38acfcb46e68', 'kz', 'kz_abai', '{"ru":"Область Абай","uz":"Abay viloyati","en":"Abai Region"}'::jsonb),
('57b72166-cdaf-55bb-836f-e074b89e7c8d', 'kz', 'kz_ulytau', '{"ru":"Область Улытау","uz":"Ulitau viloyati","en":"Ulytau Region"}'::jsonb),
('596df1e6-1d44-5654-9960-5dc690ff1fc9', 'kg', 'kg_bishkek', '{"ru":"Бишкек и Чуйская область","uz":"Bishkek va Chuy viloyati","en":"Bishkek and Chuy Region"}'::jsonb),
('a0a1fb40-b968-51d4-b4ad-6f00072580a3', 'kg', 'kg_osh', '{"ru":"Ош и область","uz":"O‘sh va viloyati","en":"Osh and region"}'::jsonb),
('bb3eb937-5257-5e03-9bf8-255edeb63bae', 'kg', 'kg_jalal_abad', '{"ru":"Джалал-Абадская область","uz":"Jalolobod viloyati","en":"Jalal-Abad Region"}'::jsonb),
('3f11d702-eec0-5745-980f-2aade6d0bc3c', 'kg', 'kg_issyk_kul', '{"ru":"Иссык-Кульская область","uz":"Issiqko‘l viloyati","en":"Issyk-Kul Region"}'::jsonb),
('0d65ef9b-a175-5950-9597-6437a217472c', 'kg', 'kg_naryn', '{"ru":"Нарынская область","uz":"Norin viloyati","en":"Naryn Region"}'::jsonb),
('78b8231f-1a88-5734-85fa-f9a9cd097fdc', 'kg', 'kg_talas', '{"ru":"Таласская область","uz":"Talas viloyati","en":"Talas Region"}'::jsonb),
('2ae2d3f6-f8e4-5f6c-bdec-e6d428d778b6', 'kg', 'kg_batken', '{"ru":"Баткенская область","uz":"Botken viloyati","en":"Batken Region"}'::jsonb),
('4b67bbfd-3908-58ce-8092-676a77ded9a7', 'tj', 'tj_dushanbe', '{"ru":"Душанбе и районы вокруг","uz":"Dushanbe va atrofidagi tumanlar","en":"Dushanbe and the districts around"}'::jsonb),
('48b8cd5e-ad0d-526e-b3f3-6cc15f76452c', 'tj', 'tj_sughd', '{"ru":"Согдийская область","uz":"So‘g‘d viloyati","en":"Sughd Region"}'::jsonb),
('a5e9ad3a-19f2-578c-8f51-f49d28b88909', 'tj', 'tj_khatlon', '{"ru":"Хатлонская область","uz":"Xatlon viloyati","en":"Khatlon Region"}'::jsonb),
('513d3313-4d64-51d5-b470-940ba2c6278e', 'tj', 'tj_badakhshan', '{"ru":"Горный Бадахшан","uz":"Tog‘li Badaxshon","en":"Gorno-Badakhshan"}'::jsonb),
('87304131-f296-5550-9157-a4cc50585bb7', 'tm', 'tm_ashgabat', '{"ru":"Ашхабад и Ахалский велаят","uz":"Ashxobod va Ahal viloyati","en":"Ashgabat and Ahal Region"}'::jsonb),
('3b31eb25-8c55-521a-8dff-b8c42b554666', 'tm', 'tm_balkan', '{"ru":"Балканский велаят","uz":"Bolqon viloyati","en":"Balkan Region"}'::jsonb),
('72a4aceb-d97e-56c2-98f2-9333cea75007', 'tm', 'tm_dashoguz', '{"ru":"Дашогузский велаят","uz":"Toshhovuz viloyati","en":"Dashoguz Region"}'::jsonb),
('c8fc524e-3b86-50ca-a0b4-b6bf15247c33', 'tm', 'tm_lebap', '{"ru":"Лебапский велаят","uz":"Lebap viloyati","en":"Lebap Region"}'::jsonb),
('537c92d7-b4c4-58a7-8bd2-bd2e76331f08', 'tm', 'tm_mary', '{"ru":"Марыйский велаят","uz":"Mari viloyati","en":"Mary Region"}'::jsonb)
) as v(id, code, slug, names)
join public.countries c on c.code = v.code
on conflict (slug) do nothing;

insert into public.cities (id, country_id, region_id, kind, names)
select v.id::uuid, r.country_id, r.id, 'city', v.names
from (values
('cfc189dd-2b89-579c-8227-0c7d319dcaf5', 'kz_astana', '{"ru":"Астана","uz":"Ostona","en":"Astana"}'::jsonb),
('73acafdf-d0ba-5439-9dbc-e578f855b5eb', 'kz_almaty', '{"ru":"Алматы","uz":"Olmaota","en":"Almaty"}'::jsonb),
('973deafa-891e-5ba1-ae92-c833fc230109', 'kz_shymkent', '{"ru":"Шымкент","uz":"Chimkent","en":"Shymkent"}'::jsonb),
('b849001b-a0c8-586e-ba18-b0886a108b09', 'kz_aktobe', '{"ru":"Актобе","uz":"Aqto‘be","en":"Aktobe"}'::jsonb),
('49337c00-ce3b-56c5-b726-966fe3f64af7', 'kz_atyrau', '{"ru":"Атырау","uz":"Atirau","en":"Atyrau"}'::jsonb),
('cf4d0fea-01e3-52ea-af9b-b665e9f6de17', 'kz_west', '{"ru":"Уральск","uz":"Oral","en":"Oral"}'::jsonb),
('a9f67569-069e-5e9c-8b47-1c836a17a787', 'kz_zhambyl', '{"ru":"Тараз","uz":"Taroz","en":"Taraz"}'::jsonb),
('297eeeca-92ac-5838-8636-3062dd59433e', 'kz_zhetysu', '{"ru":"Талдыкорган","uz":"Taldiqo‘rg‘on","en":"Taldykorgan"}'::jsonb),
('6e647492-bd60-533d-9223-2cc53e4e6ede', 'kz_karaganda', '{"ru":"Караганда","uz":"Qarag‘anda","en":"Karaganda"}'::jsonb),
('01461154-326b-58b7-b839-b613665e6cd6', 'kz_kostanay', '{"ru":"Костанай","uz":"Qostanay","en":"Kostanay"}'::jsonb),
('b5c9469e-d648-5f58-a813-775c1c61dc98', 'kz_kyzylorda', '{"ru":"Кызылорда","uz":"Qizilo‘rda","en":"Kyzylorda"}'::jsonb),
('3317cbb4-49a3-5d64-ad3d-f1ad3cfcd4ef', 'kz_mangystau', '{"ru":"Актау","uz":"Aqtau","en":"Aktau"}'::jsonb),
('d1e6a639-1971-5465-8062-4827e0635cbc', 'kz_pavlodar', '{"ru":"Павлодар","uz":"Pavlodar","en":"Pavlodar"}'::jsonb),
('09a85a46-a9c4-52f5-acb3-f8f1b2535e04', 'kz_north', '{"ru":"Петропавловск","uz":"Petropavl","en":"Petropavl"}'::jsonb),
('b4457b9d-d49c-5cb0-bc9d-56648ae56ac0', 'kz_east', '{"ru":"Усть-Каменогорск","uz":"O‘skaman","en":"Oskemen"}'::jsonb),
('f04186ab-cce4-5f03-ac5b-730426650f17', 'kz_abai', '{"ru":"Семей","uz":"Semey","en":"Semey"}'::jsonb),
('10f71129-6e23-5ad5-9dca-cd9adc78af8c', 'kz_ulytau', '{"ru":"Жезказган","uz":"Jezqazg‘an","en":"Zhezkazgan"}'::jsonb),
('a5469bf4-4d3e-58a0-b491-c652255b8b65', 'kg_bishkek', '{"ru":"Бишкек","uz":"Bishkek","en":"Bishkek"}'::jsonb),
('db632871-2a92-5f0f-93dc-7226a300edf0', 'kg_osh', '{"ru":"Ош","uz":"O‘sh","en":"Osh"}'::jsonb),
('e42167cd-6473-5983-89fb-977487710f84', 'kg_jalal_abad', '{"ru":"Манас","uz":"Manas","en":"Manas"}'::jsonb),
('e424b959-524e-55ee-90e1-09feb492c852', 'kg_issyk_kul', '{"ru":"Каракол","uz":"Qorako‘l","en":"Karakol"}'::jsonb),
('d9db6b83-6817-515e-af3a-518a9b664ecd', 'kg_naryn', '{"ru":"Нарын","uz":"Norin","en":"Naryn"}'::jsonb),
('acfceee1-b4b6-543d-84c2-b274b230d7b4', 'kg_talas', '{"ru":"Талас","uz":"Talas","en":"Talas"}'::jsonb),
('a5bedc27-70b9-5162-99d3-fac6230a0394', 'kg_batken', '{"ru":"Баткен","uz":"Botken","en":"Batken"}'::jsonb),
('79b870bf-73c0-52e8-97c6-d18246714b44', 'tj_dushanbe', '{"ru":"Душанбе","uz":"Dushanbe","en":"Dushanbe"}'::jsonb),
('411e72a5-b4f5-5010-a5bd-ee66f5dd6f52', 'tj_sughd', '{"ru":"Худжанд","uz":"Xo‘jand","en":"Khujand"}'::jsonb),
('b152a824-1975-5057-b8ae-9b69751f6ee5', 'tj_khatlon', '{"ru":"Бохтар","uz":"Boxtar","en":"Bokhtar"}'::jsonb),
('3b3d8641-0c40-5557-b0b4-f0592b4a5af4', 'tj_badakhshan', '{"ru":"Хорог","uz":"Xorug‘","en":"Khorugh"}'::jsonb),
('db3f6c12-81b0-5f0d-b3d1-52a87ffc2c3f', 'tm_ashgabat', '{"ru":"Ашхабад","uz":"Ashxobod","en":"Ashgabat"}'::jsonb),
('c67f9d01-0613-54a4-8dda-0bcac72eb911', 'tm_balkan', '{"ru":"Балканабад","uz":"Bolqonobod","en":"Balkanabat"}'::jsonb),
('8dbf2bc4-85d5-5d6a-93ba-199cdf3783dc', 'tm_dashoguz', '{"ru":"Дашогуз","uz":"Toshhovuz","en":"Dashoguz"}'::jsonb),
('3afcec94-404b-537f-874d-007cecd5adc1', 'tm_lebap', '{"ru":"Туркменабад","uz":"Turkmanobod","en":"Turkmenabat"}'::jsonb),
('6c815779-8678-50ee-8a90-596b15041f34', 'tm_mary', '{"ru":"Мары","uz":"Mari","en":"Mary"}'::jsonb)
) as v(id, slug, names)
join public.regions r on r.slug = v.slug
on conflict (id) do nothing;

-- Towns that play for the main city of their region. They cannot be chosen, only found by name.
insert into public.cities (id, country_id, region_id, kind, names, is_active, joined_city_id)
select v.id::uuid, r.country_id, r.id, 'city', v.names, false, v.main::uuid
from (values
('7aabc6c8-8eb1-55ca-982e-ca437f3a230f', 'kz_astana', 'cfc189dd-2b89-579c-8227-0c7d319dcaf5', '{"ru":"Кокшетау","uz":"Ko‘kshetau","en":"Kokshetau"}'::jsonb),
('3d9e4ed6-0696-558e-a809-23902ac2d2e6', 'kz_astana', 'cfc189dd-2b89-579c-8227-0c7d319dcaf5', '{"ru":"Степногорск","uz":"Stepnogorsk","en":"Stepnogorsk"}'::jsonb),
('f1056055-019f-50a4-b1ce-1e0ba9348f51', 'kz_astana', 'cfc189dd-2b89-579c-8227-0c7d319dcaf5', '{"ru":"Щучинск","uz":"Shchuchinsk","en":"Shchuchinsk"}'::jsonb),
('cfc3268f-e6e5-5981-91ef-ea1bf8ce79ac', 'kz_almaty', '73acafdf-d0ba-5439-9dbc-e578f855b5eb', '{"ru":"Конаев","uz":"Qo‘nayev","en":"Konaev"}'::jsonb),
('a2c827f0-f5fc-5d49-a9b4-eff17a66202f', 'kz_almaty', '73acafdf-d0ba-5439-9dbc-e578f855b5eb', '{"ru":"Талгар","uz":"Talg‘ar","en":"Talgar"}'::jsonb),
('9caa6005-9858-5194-821a-03125a62a35f', 'kz_almaty', '73acafdf-d0ba-5439-9dbc-e578f855b5eb', '{"ru":"Каскелен","uz":"Qaskelen","en":"Kaskelen"}'::jsonb),
('835a7720-c797-5d90-81c6-5f2875972ed5', 'kz_shymkent', '973deafa-891e-5ba1-ae92-c833fc230109', '{"ru":"Туркестан","uz":"Turkiston","en":"Turkistan"}'::jsonb),
('68051716-ffd1-573a-a8fa-170304dc62a1', 'kz_shymkent', '973deafa-891e-5ba1-ae92-c833fc230109', '{"ru":"Кентау","uz":"Kentau","en":"Kentau"}'::jsonb),
('5f0c5798-a5a3-5b08-baf5-286202da96ad', 'kz_shymkent', '973deafa-891e-5ba1-ae92-c833fc230109', '{"ru":"Сарыагаш","uz":"Sariog‘och","en":"Saryagash"}'::jsonb),
('a4067f2f-bd70-5439-830c-c4732058f080', 'kz_zhetysu', '297eeeca-92ac-5838-8636-3062dd59433e', '{"ru":"Жаркент","uz":"Jarkent","en":"Zharkent"}'::jsonb),
('d9a7f0aa-4ffd-502d-b3bb-67bc707505e7', 'kz_karaganda', '6e647492-bd60-533d-9223-2cc53e4e6ede', '{"ru":"Темиртау","uz":"Temirtau","en":"Temirtau"}'::jsonb),
('aa7c83da-fec2-59a9-aa98-4cb575917603', 'kz_karaganda', '6e647492-bd60-533d-9223-2cc53e4e6ede', '{"ru":"Балхаш","uz":"Balxash","en":"Balkhash"}'::jsonb),
('8db0093e-d90f-5f19-8885-08a94bfa2873', 'kz_kostanay', '01461154-326b-58b7-b839-b613665e6cd6', '{"ru":"Рудный","uz":"Rudniy","en":"Rudny"}'::jsonb),
('f691de09-2875-5cb3-8358-7f6cd55f4d2a', 'kz_mangystau', '3317cbb4-49a3-5d64-ad3d-f1ad3cfcd4ef', '{"ru":"Жанаозен","uz":"Janao‘zen","en":"Zhanaozen"}'::jsonb),
('6bb6bd96-9ecb-5462-961b-f66302759900', 'kz_pavlodar', 'd1e6a639-1971-5465-8062-4827e0635cbc', '{"ru":"Экибастуз","uz":"Ekibastuz","en":"Ekibastuz"}'::jsonb),
('29d1e0b4-16d2-5510-a80c-501520d15eaa', 'kz_east', 'b4457b9d-d49c-5cb0-bc9d-56648ae56ac0', '{"ru":"Риддер","uz":"Ridder","en":"Ridder"}'::jsonb),
('f9d6c33b-8265-5fd4-bf9f-c3230816389c', 'kz_ulytau', '10f71129-6e23-5ad5-9dca-cd9adc78af8c', '{"ru":"Сатпаев","uz":"Satpayev","en":"Satbayev"}'::jsonb),
('aa4a6201-6d10-565d-91cc-985010ecbe97', 'kg_bishkek', 'a5469bf4-4d3e-58a0-b491-c652255b8b65', '{"ru":"Токмок","uz":"To‘qmoq","en":"Tokmok"}'::jsonb),
('3a15f70d-8bcb-5ab7-aaaa-6a0fbbfe0e44', 'kg_bishkek', 'a5469bf4-4d3e-58a0-b491-c652255b8b65', '{"ru":"Кара-Балта","uz":"Qorabolta","en":"Kara-Balta"}'::jsonb),
('a4b71299-4e42-57a9-9c4f-bca11e9147b9', 'kg_bishkek', 'a5469bf4-4d3e-58a0-b491-c652255b8b65', '{"ru":"Кант","uz":"Kant","en":"Kant"}'::jsonb),
('3fc4edd1-7f7e-5bb6-b10b-bd5cec2e647c', 'kg_osh', 'db632871-2a92-5f0f-93dc-7226a300edf0', '{"ru":"Узген","uz":"O‘zgan","en":"Uzgen"}'::jsonb),
('8cb871c9-331b-51dc-97c8-3b35a3d2aa73', 'kg_osh', 'db632871-2a92-5f0f-93dc-7226a300edf0', '{"ru":"Кара-Суу","uz":"Qorasuv","en":"Kara-Suu"}'::jsonb),
('f7bff272-46fa-5b5c-b717-28713ac0c2ef', 'kg_jalal_abad', 'e42167cd-6473-5983-89fb-977487710f84', '{"ru":"Джалал-Абад","uz":"Jalolobod","en":"Jalal-Abad"}'::jsonb),
('ba505688-a12e-5e60-84b7-d789bcbd8dba', 'kg_jalal_abad', 'e42167cd-6473-5983-89fb-977487710f84', '{"ru":"Таш-Кумыр","uz":"Toshko‘mir","en":"Tash-Kumyr"}'::jsonb),
('d7191d3e-ebda-5f60-ab32-c608038a4bc9', 'kg_issyk_kul', 'e424b959-524e-55ee-90e1-09feb492c852', '{"ru":"Балыкчы","uz":"Baliqchi","en":"Balykchy"}'::jsonb),
('e6ab8f57-db24-5ed6-a3cc-0594cdef71b4', 'kg_issyk_kul', 'e424b959-524e-55ee-90e1-09feb492c852', '{"ru":"Чолпон-Ата","uz":"Cho‘lponota","en":"Cholpon-Ata"}'::jsonb),
('eb14bebb-e58a-58b5-b969-748a50f9d570', 'kg_batken', 'a5bedc27-70b9-5162-99d3-fac6230a0394', '{"ru":"Кызыл-Кия","uz":"Qizilqiya","en":"Kyzyl-Kiya"}'::jsonb),
('7382aa02-7910-5218-b481-299090e7d345', 'kg_batken', 'a5bedc27-70b9-5162-99d3-fac6230a0394', '{"ru":"Сулюкта","uz":"Suluqta","en":"Sulukta"}'::jsonb),
('2942a144-0ccc-58c4-8773-c884a9948fde', 'tj_dushanbe', '79b870bf-73c0-52e8-97c6-d18246714b44', '{"ru":"Вахдат","uz":"Vahdat","en":"Vahdat"}'::jsonb),
('5a47743c-9915-57ce-bd4c-1fedfd7cdc04', 'tj_dushanbe', '79b870bf-73c0-52e8-97c6-d18246714b44', '{"ru":"Турсунзаде","uz":"Tursunzoda","en":"Tursunzoda"}'::jsonb),
('dff3c3ab-2c50-5ac6-b423-6759e0dbcc3a', 'tj_dushanbe', '79b870bf-73c0-52e8-97c6-d18246714b44', '{"ru":"Гиссар","uz":"Hisor","en":"Hisor"}'::jsonb),
('a914a92b-840d-5154-983e-876a78e2aaa8', 'tj_sughd', '411e72a5-b4f5-5010-a5bd-ee66f5dd6f52', '{"ru":"Истаравшан","uz":"Istaravshan","en":"Istaravshan"}'::jsonb),
('b7c10047-15c7-5be8-95d0-e64064b20e10', 'tj_sughd', '411e72a5-b4f5-5010-a5bd-ee66f5dd6f52', '{"ru":"Пенджикент","uz":"Panjakent","en":"Panjakent"}'::jsonb),
('4a426635-a926-5a0a-96f2-a06277489ff1', 'tj_sughd', '411e72a5-b4f5-5010-a5bd-ee66f5dd6f52', '{"ru":"Исфара","uz":"Isfara","en":"Isfara"}'::jsonb),
('03cdd18e-0ec9-52c5-b19b-83cddcae171e', 'tj_sughd', '411e72a5-b4f5-5010-a5bd-ee66f5dd6f52', '{"ru":"Канибадам","uz":"Konibodom","en":"Konibodom"}'::jsonb),
('82bdae2b-bfa4-58c7-afc0-058c2d36e137', 'tj_khatlon', 'b152a824-1975-5057-b8ae-9b69751f6ee5', '{"ru":"Куляб","uz":"Ko‘lob","en":"Kulob"}'::jsonb),
('1264c889-862b-51a0-8ab0-d12968367915', 'tj_khatlon', 'b152a824-1975-5057-b8ae-9b69751f6ee5', '{"ru":"Нурек","uz":"Norak","en":"Norak"}'::jsonb),
('b4086d37-f84b-5ddc-a651-91633aa08f3d', 'tm_ashgabat', 'db3f6c12-81b0-5f0d-b3d1-52a87ffc2c3f', '{"ru":"Аркадаг","uz":"Arkadag","en":"Arkadag"}'::jsonb),
('4c46b63c-57e8-5716-97ee-2c841c6d802e', 'tm_ashgabat', 'db3f6c12-81b0-5f0d-b3d1-52a87ffc2c3f', '{"ru":"Анау","uz":"Anau","en":"Anau"}'::jsonb),
('ec223e14-1820-50be-a041-057df4230c75', 'tm_ashgabat', 'db3f6c12-81b0-5f0d-b3d1-52a87ffc2c3f', '{"ru":"Теджен","uz":"Tejen","en":"Tejen"}'::jsonb),
('a30ccdf0-66e6-5301-87c3-6ae06a338af7', 'tm_balkan', 'c67f9d01-0613-54a4-8dda-0bcac72eb911', '{"ru":"Туркменбаши","uz":"Turkmanboshi","en":"Turkmenbashi"}'::jsonb),
('70cbe9ea-61a7-535d-961a-d96d1b498d09', 'tm_lebap', '3afcec94-404b-537f-874d-007cecd5adc1', '{"ru":"Керки","uz":"Karki","en":"Kerki"}'::jsonb),
('abef44a6-a2a1-5e3a-8478-ca606806899c', 'tm_mary', '6c815779-8678-50ee-8a90-596b15041f34', '{"ru":"Байрамали","uz":"Bayramali","en":"Bayramaly"}'::jsonb)
) as v(id, slug, main, names)
join public.regions r on r.slug = v.slug
on conflict (id) do nothing;

-- One beast in every city.
insert into public.districts (id, city_id, slug, names, egg_threshold)
select c.id, c.id, 'place-' || c.id, c.names, 20
from public.cities c
join public.countries x on x.id = c.country_id
where x.code in ('kz', 'kg', 'tj', 'tm') and c.is_active
  and not exists (select 1 from public.districts d where d.city_id = c.id)
on conflict (id) do nothing;

-- A country nobody lives in yet does not play, as it has always been with cities. Otherwise the only country with residents
-- would be "first of five" and get a trophy for beating nobody.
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
              and (d.total_xp > 0
                   or exists (select 1 from public.district_members m where m.district_id = d.id and m.left_at is null))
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
