-- The beasts are photographs now, so the items for the fur became a light around the beast. Texts edited in the
-- admin panel stay as they are: only a text equal to the old one is replaced.

update public.catalog_items as item
set name = case when item.name = new.old_name then new.name else item.name end,
    description = case when item.description = new.old_description then new.description else item.description end
from (values
    ('skin_sand',
     '{"ru":"Песчаный узор","uz":"Qum naqshi","en":"Sand pattern"}'::jsonb,
     '{"ru":"Песчаное сияние","uz":"Qum yog‘dusi","en":"Sand glow"}'::jsonb,
     '{"ru":"Тёплый узор для зверя, вдохновлённый песками Кызылкума.","uz":"Qizilqum qumlaridan ilhomlangan iliq naqsh.","en":"A warm pattern inspired by the Kyzylkum sands."}'::jsonb,
     '{"ru":"Тёплый свет вокруг зверя, как пески Кызылкума на закате.","uz":"Maxluq atrofida shom paytidagi Qizilqum qumlaridek iliq nur.","en":"A warm light around your beast, like the Kyzylkum sands at sunset."}'::jsonb),
    ('skin_emerald',
     '{"ru":"Изумрудная аура","uz":"Zumrad aura","en":"Emerald aura"}'::jsonb,
     '{"ru":"Изумрудное сияние","uz":"Zumrad yog‘dusi","en":"Emerald glow"}'::jsonb,
     '{"ru":"Зелёное свечение и узор из ромбов для особых дней.","uz":"Maxsus kunlar uchun yashil yog‘du va romb naqsh.","en":"A green glow and diamond pattern for special days."}'::jsonb,
     '{"ru":"Зелёный свет вокруг зверя для особых дней.","uz":"Maxsus kunlar uchun maxluq atrofida yashil nur.","en":"A green light around your beast for special days."}'::jsonb),
    ('skin_sky',
     '{"ru":"Небесный плащ","uz":"Osmoniy chopon","en":"Sky cloak"}'::jsonb,
     '{"ru":"Небесное сияние","uz":"Osmon yog‘dusi","en":"Sky glow"}'::jsonb,
     '{"ru":"Голубая палитра, будто утреннее небо над куполами.","uz":"Gumbazlar ustidagi tong osmonidek moviy palitra.","en":"A blue palette like the morning sky above the domes."}'::jsonb,
     '{"ru":"Голубой свет вокруг зверя, будто утреннее небо над куполами.","uz":"Maxluq atrofida gumbazlar ustidagi tong osmonidek moviy nur.","en":"A blue light around your beast, like the morning sky above the domes."}'::jsonb)
) as new(code, old_name, name, old_description, description)
where item.code = new.code;
