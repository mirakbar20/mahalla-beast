# Mahalla Beast — runbook деплоя и приёмки

> ## Статус текущего деплоя (24.12.2026)
>
> Проект: `hzrtyicxloghxkxrsiln` — https://hzrtyicxloghxkxrsiln.supabase.co (eu-west-1, PostgreSQL 17).
>
> Уже выполнено: 8 миграций + `seed.sql` (37 таблиц, 79 функций, 48 публичных RPC, 1 страна / 8 городов / 14 районов / 6 видов / 21 задание / 3 события / 12 товаров / 8 достижений), приватный бакет `task-proofs`, история миграций в `supabase_migrations.schema_migrations`, 4 Edge Functions (`ACTIVE`: `finalize-voting`, `process-events`, `send-push-notifications`, `verify-play-purchase`), секрет `CRON_SECRET`, 3 cron-задачи (`cron.job` + `net.http_post`, проверено ответом 200), Auth Redirect URLs (`mahallabeast://auth-callback`), `android/local.properties` и `admin/.env` заполнены URL и legacy anon-ключом. `scripts/live-acceptance.mjs`: **LIVE ACCEPTANCE PASSED (22 checks)**, тестовые данные удалены (0 пользователей, 14 районов).
>
> Осталось (нужны ваши внешние аккаунты/ключи): товары и сервисный аккаунт Google Play + секреты `GOOGLE_PLAY_PACKAGE_NAME` / `GOOGLE_SERVICE_ACCOUNT_EMAIL` / `GOOGLE_PRIVATE_KEY`; `android/app/google-services.json` + секреты `FCM_PROJECT_ID` / `FCM_SERVICE_ACCOUNT_EMAIL` / `FCM_PRIVATE_KEY`; первый пользователь с `role = 'admin'`; кастомный SMTP для production-писем; релизный keystore и AAB в Play Console.

Пошаговая инструкция, как поднять проект «под ключ»: Supabase, Edge Functions, cron, OAuth, Firebase, Play Billing, Android-сборка, админ-панель и живая приёмка.

## 0. Что понадобится

- Аккаунт Supabase и проект (регион ближе к Узбекистану, например `ap-southeast-1` / `eu-central-1`).
- Google Cloud / Firebase проект, Play Console (для покупок и внутреннего тестирования).
- JDK 17, Android SDK 35 (platform + build-tools), Node.js 22+.
- Supabase CLI (`npm i -g supabase` или `npx supabase`), `psql` (или Supabase SQL Editor).

## 1. Supabase

```bash
supabase login
supabase link --project-ref <project-ref>
supabase db push                                   # все миграции из supabase/migrations
psql "$DATABASE_URL" -f supabase/seed.sql          # или SQL Editor: содержимое seed.sql
supabase functions deploy finalize-voting --no-verify-jwt
supabase functions deploy process-events --no-verify-jwt
supabase functions deploy send-push-notifications --no-verify-jwt
supabase functions deploy verify-play-purchase     # JWT пользователя обязателен
```

Migration `20261224000100_proof_storage_and_validation.sql` сама создаёт приватный бакет `task-proofs` и RLS-политики для `storage.objects` — отдельно создавать бакет не нужно.

### Секреты Edge Functions

`supabase secrets set ...` (или Dashboard → Edge Functions → Secrets):

| Секрет | Назначение |
|---|---|
| `CRON_SECRET` | Проверка заголовка `x-cron-secret` в `finalize-voting`, `process-events`, `send-push-notifications` |
| `GOOGLE_PLAY_PACKAGE_NAME` | `uz.mahalla.beast` |
| `GOOGLE_SERVICE_ACCOUNT_EMAIL`, `GOOGLE_PRIVATE_KEY` | Сервисный аккаунт с Android Publisher API (и Firebase Messaging, если используется fallback) |
| `CRYSTAL_PACK_MAP` | Опционально: `{"crystals_50":50,"crystals_120":120,"crystals_300":300,"crystals_700":700}` |
| `FCM_PROJECT_ID`, `FCM_SERVICE_ACCOUNT_EMAIL`, `FCM_PRIVATE_KEY` | Отправка push через FCM HTTP v1 (без них fallback на `GOOGLE_*`) |

`SUPABASE_URL` и `SUPABASE_SERVICE_ROLE_KEY` Edge Functions получают автоматически — в приложение и админку их передавать нельзя.

### Cron (Dashboard → Integrations → Cron)

| Функция | Расписание | Заголовок |
|---|---|---|
| `finalize-voting` | каждые 10 минут | `x-cron-secret: <CRON_SECRET>` |
| `process-events` | каждый час | `x-cron-secret: <CRON_SECRET>` |
| `send-push-notifications` | каждые 5 минут | `x-cron-secret: <CRON_SECRET>` |

Запрос: `POST https://<ref>.supabase.co/functions/v1/<function>` с заголовком секрета.

### Auth

1. Authentication → URL Configuration: Site URL и Redirect URLs — `mahallabeast://auth-callback`.
2. Authentication → Providers → Email: включить; при желании подтверждение email (`enable_confirmations`). Шаблон письма по умолчанию подходит: Supabase добавит `#access_token=...&type=recovery|signup` к `redirect_to`, приложение обработает через `AuthDeepLinkHandler`.
3. Authentication → Providers → Google: включить и указать Web Client ID (Client Secret не нужен). Apple: см. `HANDOFF.md`, 4.2.1, затем `APPLE_SIGN_IN=true`.
4. Google Cloud → Credentials: создать Android OAuth 2.0 Client ID для package `uz.mahalla.beast` и SHA-1 релизного/дебажного ключа; Web Client ID продублировать в `android/local.properties` (`GOOGLE_WEB_CLIENT_ID`).

### Первый администратор

Создайте пользователя в Authentication → Users (или зарегистрируйтесь в приложении), затем в SQL Editor:

```sql
update public.profiles set role = 'admin' where id = '<user-uuid>';
```

## 2. Firebase (push, Analytics, Crashlytics)

1. Создать Firebase-проект (можно тот же Google Cloud проект, что и Play).
2. Добавить Android-приложение `uz.mahalla.beast`, указать SHA-1 и SHA-256 релизного ключа.
3. Скачать `google-services.json` в `android/app/google-services.json`.
4. Включить Cloud Messaging API (V1) и создать сервисный аккаунт с ролями Firebase Messaging / Android Publisher.
5. Gradle автоматически применит плагины `google-services` и `firebase-crashlytics`, только если файл `android/app/google-services.json` существует. Без файла аналитика пишет в Logcat, push-клиент не регистрирует токен, приложение работает штатно.

## 3. Google Play Billing

1. Play Console → приложение `uz.mahalla.beast` → Монетизация → Продукты → Товары внутри приложения: создать `crystals_50`, `crystals_120`, `crystals_300`, `crystals_700` (тип «потребляемый»).
2. Play Console → API-доступ: создать сервисный аккаунт, выдать права на Android Publisher API (и Firebase Messaging, если один ключ на всё), скачать JSON-ключ.
3. Значения ключа положить в секреты Edge Functions (см. таблицу выше).
4. Покупка проходит только на подписанной сборке, загруженной в Play Console (Internal testing), установленной из Google Play на устройстве с аккаунтом тестировщика.
5. Поток: `BillingManager` → `verify-play-purchase` → проверка `purchaseState == 0` → `_credit_purchase` (идемпотентно по токену) → consume → обновление кошелька в UI.

## 4. Android: ключ, сборка, внутреннее тестирование

```powershell
# Генерация релизного ключа (храните keystore и пароли в менеджере секретов!)
& "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -v -keystore D:\keys\mahalla-beast.jks `
  -alias mahalla -keyalg RSA -keysize 2048 -validity 10000
```

`android/local.properties` (не коммитится):

```properties
sdk.dir=D\:\\toolchains\\android-sdk
SUPABASE_URL=https://<ref>.supabase.co
SUPABASE_ANON_KEY=<anon-key>
GOOGLE_WEB_CLIENT_ID=<web-client-id>.apps.googleusercontent.com
RELEASE_STORE_FILE=D\:\\keys\\mahalla-beast.jks
RELEASE_STORE_PASSWORD=<store-password>
RELEASE_KEY_ALIAS=mahalla
RELEASE_KEY_PASSWORD=<key-password>
```

Сборка:

```powershell
cd android
.\gradlew.bat --no-daemon :app:assembleDebug            # debug APK (27 МБ)
.\gradlew.bat --no-daemon :app:assembleRelease          # подписанный release APK (R8, ~5 МБ)
.\gradlew.bat --no-daemon :app:bundleRelease            # AAB для загрузки в Play Console
```

Загрузите `app-release.aab` (или APK) в Play Console → Internal testing, добавьте тестировщиков, установите сборку из Play. Проверьте: вход Email/Google, онбординг и вступление в район, задания (авто, фото, Health Connect), голосование/зверь, рейтинг, события, магазин и покупку кристаллов, гостевой профиль из рейтинга, push-уведомления.

## 5. Админ-панель

```bash
cd admin
cp .env.example .env      # VITE_SUPABASE_URL, VITE_SUPABASE_ANON_KEY (только anon-ключ)
npm install
npm run build             # dist/
```

Разместите `dist/` на Netlify / Vercel / Cloudflare Pages / S3+CDN. В env хостинга — `VITE_SUPABASE_URL`, `VITE_SUPABASE_ANON_KEY`. Вход — пользователем с `role = 'admin'`.

## 6. Живая приёмка (после деплоя)

Скрипт создаёт двух временных пользователей и тестовый район, проходит весь основной сценарий через реальные RPC (включая anon-доступ `get_guest_district`) и удаляет тестовые данные:

```bash
SUPABASE_URL="https://<ref>.supabase.co" \
SUPABASE_SERVICE_ROLE_KEY="<service-role-key>" \
SUPABASE_ANON_KEY="<anon-key>" \
node scripts/live-acceptance.mjs
```

Ожидаемый результат: `LIVE ACCEPTANCE PASSED (N checks)`. Service-role ключ используется только локально скриптом и не покидает вашу машину.

Локальные проверки без Supabase:

```bash
cd scripts/sql && npm install && npm test     # все миграции + seed + проверки в PGlite
cd admin && npm run build                     # tsc + vite
cd android && ./gradlew --no-daemon :domain:test :core:common:testDebugUnitTest :data:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

CI (`.github/workflows/ci.yml`) выполняет все три набора на каждый push/PR.

## 7. Чек-лист готовности (по ТЗ, раздел 31)

- [x] Авторизация: Email, Google, сброс пароля, deep link, подтверждение email (код и конфигурация готовы; живая проверка — после деплоя).
- [x] Выбор махалли: страна → область → город или район → махалля с поиском, кулдаун 30 дней.
- [x] Районная система: яйцо, прогресс, участники, уровень, XP, достижения, дневник.
- [x] Голосование: автостарт при пороге, смена голоса, финализация cron/админом, вылупление с DNA.
- [x] Зверь: развитие по XP, стадии, настроение/энергия, взаимодействие, черты, дневник.
- [x] Задания: категории, охваты, auto/photo/moderation/health_connect, награды, модерация, коллективные цели, офлайн-очередь.
- [x] Синхронизация прогресса: серверное начисление наград, идемпотентность, рейтинги, события, push.
- [x] События: типы, условия, прогресс, награды, гостевые события, итоги (`process-events`).
- [x] Профиль: аватар-инициал, ник, район, дата регистрации, статистика, достижения, активность за 30 дней, приватность, уведомления по категориям, язык, тема, графика.
- [x] Три языка: ru/uz/en (интерфейс, ошибки, контент из БД, push).
- [x] Уведомления: FCM-токены, Edge Function отправки с учётом настроек пользователя, каналы Android, разрешение POST_NOTIFICATIONS.
- [x] Офлайн-кэширование: Room-кэш дашборда/заданий, очередь отправок WorkManager.
- [x] Backend защищён: RLS на всех таблицах, SECURITY DEFINER RPC с `search_path`, rate limits, идемпотентность, проверка proof-пути, приватный Storage, service-role только в Edge Functions.
- [x] Админ-панель: обзор, модерация с signed URL, жалобы, CRUD заданий/событий/товаров/районов/видов, управление ролями, audit_logs.
- [x] Тесты: 27 JVM-тестов, PGlite smoke (75+ проверок), live-acceptance скрипт, CI.
- [x] Интерфейс адаптирован: Compose-экраны, размеры в dp, тёмная/светлая тема, reduced motion.
- [ ] Живая проверка на реальном Supabase/Play/Firebase — выполняется по этому runbook (требует ваших аккаунтов и ключей).

## 8. Частые проблемы

| Симптом | Причина / решение |
|---|---|
| Edge Function отвечает `unauthorized` | Не совпадает `x-cron-secret` с `CRON_SECRET` или функция задеплоена с `verify_jwt=true` (для cron-функций нужен `--no-verify-jwt`) |
| `verify-play-purchase` → `purchase_not_completed` | Покупка ещё pending/отменена; для теста используйте лицензионных тестировщиков и internal testing |
| `google_play_not_configured` | Не заданы `GOOGLE_PLAY_PACKAGE_NAME` / сервисный аккаунт в секретах функции |
| Push не приходят | Нет `google-services.json` в `android/app`, не выдан `POST_NOTIFICATIONS`, не задеплоена `send-push-notifications`, не настроены FCM-секреты или cron |
| `send-push-notifications` → `fcm_not_configured` | Нет `FCM_PROJECT_ID` и ключа сервисного аккаунта |
| Deep link не открывает приложение | `mahallabeast://auth-callback` не добавлен в Redirect URLs Supabase или intent-filter не совпадает |
| `proof file not found` при фото-задании | Файл не загружен в `task-proofs/<uid>/…` или путь не совпадает с `proof_url` |
| Сборка падает на `checkDebugAarMetadata` | Обновите зависимости; Health Connect закреплён на `1.1.0-alpha10` под compileSdk 35 |
| Gradle не видит путь с кириллицей | Собирайте из ASCII-пути (junction) + `android.overridePathCheck=true` уже включён |
