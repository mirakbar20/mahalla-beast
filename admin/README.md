# Mahalla Beast — админ-панель

React 18 + Vite 6 + TypeScript + `@supabase/supabase-js`. Работает напрямую с Supabase (Auth + RPC + Storage), без собственного backend.

## Возможности

- **Вход**: Supabase Auth (email + пароль). Доступ только для профилей с `role = 'admin'` (проверка через RPC `get_my_context`).
- **Обзор**: `get_admin_overview()` — счётчики (профили, районы, звери, активные задания/события, заявки, жалобы), последние заявки и жалобы, топ районов по XP.
- **Модерация**:
  - очередь `task_submissions` со статусом `pending` (фото/модерация);
  - превью фото через приватные signed URL бакета `task-proofs` (действуют 1 час; доступ даёт RLS-политика для модераторов/админов);
  - подтверждение (`review_submission` → `approve`, награды начисляются сервером) и отклонение с причиной (`reject`);
  - открытые жалобы (`moderation_reports`) → «Решено» / «Отклонить» (`admin_resolve_report`).
- **Контент** (все изменения пишутся в `audit_logs`):
  - задания — `admin_upsert_task` (категория, охват, проверка, цели, награды, локализация ru/uz/en, окно дат, активность);
  - события — `admin_upsert_event` (тип, окно, цель, награда, локализация, флаг «Доступно гостям» → `guest_allowed`);
  - товары магазина — `admin_upsert_catalog_item` (категория, редкость, валюта, цена, локализация);
  - районы — `admin_upsert_district` (город, slug, названия/описание, порог яйца, активность);
  - виды зверей — `admin_upsert_species` (код, редкость, палитра, черты, локализация, активность);
  - пользователи — список профилей, смена роли (`admin_set_user_role`, audit_logs).

## Запуск

```bash
cd admin
cp .env.example .env
# заполнить VITE_SUPABASE_URL и VITE_SUPABASE_ANON_KEY (публичный anon-ключ!)
npm install
npm run dev      # http://localhost:5173
npm run build    # tsc --noEmit && vite build → dist/
```

> Никогда не кладите в `VITE_*` service-role key: он попадёт в браузерный бандл. Достаточно anon-ключа — доступ ограничивают RLS-политики и проверка `is_admin()` внутри RPC.

## Как получить доступ администратора

1. В Supabase → Authentication → Users создайте пользователя (email + пароль) или зарегистрируйтесь через приложение.
2. В SQL Editor выдайте роль:

```sql
update public.profiles
set role = 'admin'
where id = '<user-uuid>';
```

3. Войдите в панель под этим email.

## Деплой

Любой статический хостинг: Netlify / Vercel / Cloudflare Pages / S3+CDN.

- Build command: `npm run build`
- Output directory: `dist`
- Env: `VITE_SUPABASE_URL`, `VITE_SUPABASE_ANON_KEY`
- Для SPA достаточно одного `index.html` (навигация внутри приложения без роутера).

## Структура

```
admin/
├── index.html
├── .env.example
├── package.json
├── tsconfig.json
├── vite.config.ts
└── src/
    ├── main.tsx
    ├── App.tsx                 # сессия → проверка is_admin → вкладки
    ├── styles.css              # палитра и компоненты Mahalla Beast
    ├── lib/
    │   ├── supabase.ts         # клиент из VITE_* переменных
    │   ├── types.ts            # типы строк БД и ответов RPC
    │   └── format.ts           # локализация, даты, ошибки
    ├── components/
    │   ├── Layout.tsx          # сайдбар + топбар
    │   ├── Modal.tsx
    │   ├── LocalizedInputs.tsx # три поля ru/uz/en
    │   └── Badge.tsx           # бейджи и баннеры
    └── pages/
        ├── Login.tsx
        ├── Dashboard.tsx
        ├── Moderation.tsx
        ├── Content.tsx
        └── content/
            ├── TasksPanel.tsx
            ├── EventsPanel.tsx
            ├── CatalogPanel.tsx
            └── DistrictsPanel.tsx
```
