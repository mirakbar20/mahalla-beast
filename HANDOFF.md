# Mahalla Beast — передача проекта (HANDOFF)

Дата: 24.12.2026
Репозиторий: https://github.com/mirakbar20/mahalla-beast
ТЗ: `mahalla_best.md`

Документ для разработчика, который продолжит проект: что уже готово и проверено, что осталось сделать (нужны внешние аккаунты Google/Firebase/Play), как запускать и деплоить.

---

## 1. Что это

Mahalla Beast — Android-приложение (Kotlin, Jetpack Compose, Clean Architecture) + Supabase backend (PostgreSQL, RLS, RPC, Edge Functions) + веб-админ-панель (React/Vite/TS). Жители одной махалли вместе растят зверя: задания, голосование за вид, уровни/стадии, коллективные цели, события, рейтинги, дневник, магазин косметики, гости, достижения, push-уведомления.

Структура репозитория:

```
android/     — Android-проект (Gradle root, 22 модуля)
supabase/    — миграции, seed.sql, 4 Edge Functions (Deno TS), config.toml
admin/       — админ-панель (React 18 + Vite 6 + TypeScript 5)
scripts/     — PGlite-тесты SQL (scripts/sql), live-acceptance.mjs, setup-cron.mjs
docs/        — BACKEND.md, DEPLOY.md
.github/workflows/ci.yml — CI (SQL, admin build, Android tests + debug/release)
README.md    — обзор, быстрый старт, статус, проверки
```

---

## 2. Живой Supabase (уже задеплоено)

- Dashboard: https://supabase.com/dashboard/project/hzrtyicxloghxkxrsiln
- URL: `https://hzrtyicxloghxkxrsiln.supabase.co`
- Регион: `eu-west-1`, PostgreSQL 17.12, проект создан 24.12.2026.

Что применено на проекте:

| Что | Статус |
|---|---|
| 8 SQL-миграций (`supabase/migrations/*`) + `seed.sql` | ✅ 37 таблиц, 79 функций (48 публичных RPC), 1 страна / 8 городов / 14 районов / 6 видов / 21 задание / 3 события / 12 товаров / 8 достижений |
| Приватный бакет `task-proofs` + RLS-политики | ✅ создан миграцией `20261224000100_…` |
| История миграций `supabase_migrations.schema_migrations` | ✅ 8 версий вставлены вручную (миграции применялись через Management SQL API, без DB-пароля) |
| 4 Edge Functions | ✅ `ACTIVE`: `finalize-voting`, `process-events`, `send-push-notifications` (`verify_jwt=false`), `verify-play-purchase` (`verify_jwt=true`) |
| Секрет `CRON_SECRET` | ✅ установлен в Edge Functions secrets (значение в репозитории отсутствует) |
| Cron (pg_cron + pg_net) | ✅ `pg_cron 1.6.4`, `pg_net 0.20.4`; задачи `mahalla-finalize-voting` (`*/10 * * * *`), `mahalla-process-events` (`0 * * * *`), `mahalla-send-push` (`*/5 * * * *`); путь cron → `net.http_post` → функция проверен (HTTP 200) |
| Auth Redirect URLs | ✅ `site_url = mahallabeast://auth-callback`, `uri_allow_list = mahallabeast://auth-callback,mahallabeast://auth-callback*` |
| Тестовые данные после live-acceptance | ✅ удалены: 0 пользователей в `auth.users`, 14 районов (сид), 0 тестовых заявок/районов |
| Секреты Google Play / FCM | ❌ не заданы (нужны ваши сервисные аккаунты) |
| Google OAuth provider | ✅ включён 28.12.2026: проект Google Cloud `mahalla-beast`, в Supabase указан Web Client ID, Client Secret не задан (для входа по ID token он не нужен) |
| Apple OAuth provider | ❌ выключен (нужен платный Apple Developer Program) |

**Ключи не лежат в репозитории.** На машине, где делался деплой, они были записаны в `android/local.properties` и `admin/.env` (оба в `.gitignore`). На новой машине возьмите legacy **anon key** (и при необходимости **service_role**) в Dashboard → Project Settings → API Keys (в проекте есть ключи нового формата `sb_publishable_…` / `sb_secret_…` и legacy JWT `anon` / `service_role`; приложение на supabase-kt 2.1.3 использует legacy-ключи).

**Cron-секрет** хранится в SQL-тексте задач `cron.job` (так работает pg_cron). Для ротации:
```bash
npx supabase secrets set CRON_SECRET=<new> --project-ref hzrtyicxloghxkxrsiln --yes
SUPABASE_ACCESS_TOKEN=... CRON_SECRET=<new> node scripts/setup-cron.mjs
```

---

## 3. Что уже сделано

### Android (21 модуль, Kotlin 2.1.0, Compose, Hilt 2.54, Room, DataStore, WorkManager)
- **Ядро**: `core:common` (AppError, валидаторы, язык приложения), `core:designsystem` (одна тёмно-фиолетовая тема, Inter, картинки `MBIllustration` (своих нарисованных иконок нет), компоненты, фотографии зверя `BeastArt` и вещей на нём `Outfit`, свет за зверем `BeastStage`), `core:ui` (карточки, общие для экранов), `core:uitest` (снимки экранов в тестах), `core:navigation` (маршруты, нижнее меню с подписями), `core:network` (Supabase-kt 2.1.3: gotrue/postgrest/storage/functions, DTO, snake_case Json, ErrorMapper, deep links), `core:database` (Room: кэш дашборда/заданий, очередь `pending_submissions`), `core:datastore`, `core:analytics` (Firebase Analytics + Crashlytics с фолбэком в Logcat), `core:notifications` (каналы, FCM-сервис).
- **domain** (чистый Kotlin): модели, `LevelMath`, репозитории-интерфейсы, use cases. **data**: реализации Supabase + Room + DataStore, `PendingSubmissionSyncWorker`, мапперы.
- **Фичи**: `auth` (Email, Google ID Token через Credential Manager, сброс/обновление пароля, подтверждение email, deep link), `onboarding` (язык → профиль → страна → область → город или район, поиск по всей стране, «Добавить махаллю» → вступление, кулдаун 30 дней), `home` (район, яйцо/зверь, цель, дневник, активные соседи, ссылки на события/магазин), `beast` (голосование, питомец, черты, дневник), `tasks` (категории, auto/health_connect/фото-подтверждение через приватный Storage с EXIF-коррекцией и сжатием, коллективные цели, офлайн-очередь), `ranking` (районы/соседи, периоды; тап по району открывает гостевой профиль), `profile` (статистика, достижения, активность 30 дней, дата регистрации, приватность, уведомления по категориям, язык/графика, выход), `events` (участие, прогресс, награда), `inventory` (магазин, инвентарь, экипировка, покупка кристаллов через Google Play Billing + `verify-play-purchase`), `guest` (публичный профиль района для гостя: зверь/яйцо, достижения, дневник, гостевые события).
- **Локализация**: ru (дефолт), uz, en — строки, ошибки, контент БД, письма/push (jsonb `{ru,uz,en}`), язык хранится в настройках, применяет его только `MainActivity`; при первом запуске берётся язык телефона.
- **Офлайн-первый режим**: кэш профиля с районом, дашборда и ленты заданий (без сети открываются Главная и Задания), выход из аккаунта без сети, при сетевой ошибке отправка задания кладётся в очередь с идемпотентным ключом; награды начисляет только сервер.
- **Релиз**: R8 + shrinkResources, опциональная подпись из `local.properties` (`RELEASE_*`). `assembleRelease` проходит: ~4.7 МБ unsigned APK, mapping.txt.

### Supabase backend
- **10 миграций** (`supabase/migrations/`): схема (37 таблиц), RLS на всех таблицах, SECURITY DEFINER RPC с `set search_path`, бакет `task-proofs` + проверка proof-пути и наличия объекта, валидация Health Connect (`source`, `value >= target`, верхний предел), push-токены, гостевой режим (`events.guest_allowed`, публичный `get_guest_district`).
- **48 публичных RPC** (контракт в `docs/BACKEND.md`): контекст, профиль/настройки, поиск/вступление в район, дашборд, зверь/взаимодействие, голосование/финализация, дневник, задания/отправка/модерация, рейтинги, статистика, события/награды, магазин/покупка/экипировка, жалобы, push-токены, админские CRUD + роли + обзор.
- **Безопасность**: RLS везде, клиентам разрешены только чтение и узкие own-row записи; rate limits (10/час и 30/день на задания, 30/день и 1/3с на зверя, 5/час на жалобы); идемпотентность отправок/покупок/наград; `service_role` только в Edge Functions.
- **4 Edge Functions**: `finalize-voting` (голосование → детерминированный победитель, DNA, дневник), `process-events` (итоги событий + уведомления), `verify-play-purchase` (Google Play Developer API, идемпотентное начисление кристаллов, затем consume), `send-push-notifications` (FCM HTTP v1, локализация, учёт `enabled/tasks/events/district`, удаление невалидных токенов).

### Админ-панель (`admin/`)
- Вход через Supabase Auth, проверка `is_admin` через `get_my_context`; экран «Доступ запрещён» с SQL-подсказкой.
- Обзор (`get_admin_overview`), модерация заявок с превью фото через signed URL (1 час), подтверждение/отклонение с причиной, жалобы.
- Контент: задания, события (вкл. флаг `guest_allowed`), товары магазина, районы, виды зверей (палитра/черты), пользователи (смена роли через `admin_set_user_role`). Все изменения пишутся в `audit_logs`.
- Сборка: `npm run build` (tsc + vite) успешна.

### Тесты и CI
- 27 JVM-тестов: 13 `domain`, 5 `core:common`, 9 `data`-мапперы.
- `scripts/sql/`: PGlite — все 9 миграций + seed + 75+ функциональных проверок, `SMOKE TEST PASSED`.
- `scripts/live-acceptance.mjs`: на живом проекте **22/22 проверки** (создание пользователей → онбординг → район → яйцо → голосование → вылупление → задание/идемпотентность → рейтинги → гостевой anon-доступ без PII → push-токены → админка), тестовые данные удаляются.
- `.github/workflows/ci.yml`: SQL, admin build, Android unit-тесты + debug + release.
- Проверенные сборки: debug APK ~27 МБ, release unsigned ~4.7 МБ, admin dist ~440 КБ JS.

---

## 4. Что осталось сделать (пошагово)

### 4.1. Первый администратор (5 минут)
1. Зарегистрируйтесь в приложении (или создайте пользователя в Supabase → Authentication → Users).
2. В SQL Editor / Management API:
```sql
update public.profiles set role = 'admin'
where id = (select id from auth.users where email = 'ВАШ_EMAIL');
```
3. Войдите в админ-панель этим пользователем.

### 4.2. Google OAuth (нужен Google Cloud)
Настроено 28.12.2026 в проекте Google Cloud `mahalla-beast`: клиент **Web** (его ID знают приложение и Supabase) и клиент **Android** (package `uz.mahalla.beast`, SHA-1 релизного ключа).
1. `android/local.properties`: `GOOGLE_WEB_CLIENT_ID=362680918971-dgmp0hoollfsmfjsbmgkj5siuc3oa9al.apps.googleusercontent.com` (это не секрет, он есть в каждом APK).
2. Для сборки с другим ключом (debug, Google Play App Signing) добавить ещё один Android-клиент с SHA-1 этого ключа, иначе Google откажет во входе.
3. Статус публикации в Google Auth Platform остаётся «Тестирование»: приложения, которые просят только имя, почту и профиль, [это не ограничивает](https://support.google.com/cloud/answer/15549945). Название и логотип на экране Google появятся только после проверки бренда, для неё нужны сайт и политика конфиденциальности.
4. Проверить вход на реальном телефоне (Credential Manager → ID token с nonce → Supabase).

### 4.2.1. Вход через Apple (нужен Apple Developer Program, 99 USD в год)
Код готов, кнопка скрыта, пока `APPLE_SIGN_IN` не равно `true`. На Android вход идёт через браузер.
1. Apple Developer: App ID с Sign in with Apple, Services ID с адресом возврата `https://hzrtyicxloghxkxrsiln.supabase.co/auth/v1/callback`, ключ `.p8`.
2. Supabase → Authentication → Providers → Apple: Services ID и секрет, который создают из ключа (его надо обновлять каждые 6 месяцев).
3. `android/local.properties`: `APPLE_SIGN_IN=true`, собрать приложение.

### 4.3. Google Play Billing
1. Play Console → товары внутри приложения: `crystals_50`, `crystals_120`, `crystals_300`, `crystals_700` (потребляемые).
2. Google Cloud → сервисный аккаунт с доступом к Android Publisher API; скачать JSON-ключ.
3. Задать секреты Edge Functions:
```bash
npx supabase secrets set GOOGLE_PLAY_PACKAGE_NAME=uz.mahalla.beast \
  GOOGLE_SERVICE_ACCOUNT_EMAIL=<email> GOOGLE_PRIVATE_KEY="<pem>" \
  --project-ref hzrtyicxloghxkxrsiln --yes
```
4. Собрать подписанный AAB (`:app:bundleRelease`), загрузить в Play Console → Internal testing, установить из Play, проверить покупку.
5. Сейчас `verify-play-purchase` без JWT отвечает 401 — это нормально.

### 4.4. Firebase / FCM / Analytics / Crashlytics
1. Firebase-проект → Android-приложение `uz.mahalla.beast` (SHA-1/SHA-256 релизного ключа) → скачать `google-services.json` в `android/app/google-services.json`.
2. Включить Cloud Messaging API (V1); сервисный аккаунт с правом Firebase Messaging (можно тот же, что для Play).
3. Секреты:
```bash
npx supabase secrets set FCM_PROJECT_ID=<project-id> \
  FCM_SERVICE_ACCOUNT_EMAIL=<email> FCM_PRIVATE_KEY="<pem>" \
  --project-ref hzrtyicxloghxkxrsiln --yes
```
4. Сейчас `send-push-notifications` возвращает `fcm_not_configured` — после секретов начнёт отправлять. Проверить: разрешение `POST_NOTIFICATIONS`, вход, токен в `push_tokens`, тестовое уведомление/крон.
5. `google-services.json` автоматически включает плагины `google-services` и `firebase-crashlytics` в Gradle.

### 4.5. SMTP и письма
- Сейчас `mailer_autoconfirm=false` (подтверждение email включено), используется встроенный SMTP Supabase (лимиты для тестов). Для продакшена: Authentication → SMTP Settings — свой SMTP (Resend/SendGrid/Postmark), проверить шаблоны Confirm signup / Reset password (редирект `mahallabeast://auth-callback` уже разрешён).

### 4.6. Релиз в Play Console
1. Сгенерировать keystore (`keytool -genkeypair ...`), прописать `RELEASE_*` в `android/local.properties` (шаблон — `android/local.properties.example`).
2. Собрать `:app:bundleRelease` (AAB), загрузить в Internal testing, добавить тестировщиков.
3. Заполнить карточку приложения, Data safety, политику конфиденциальности (особенно Health Connect: `READ_STEPS` + activity-alias для rationale уже в манифесте).
4. Проверить на устройстве: Email/Google вход, онбординг, задания (auto/фото/Health Connect), зверь/голосование, события, магазин/покупка, рейтинг→гостевой район, push, смену языка, офлайн-режим.

### 4.7. Опциональные доработки / известные ограничения
- Миграция `…0300` сама создаёт задачи pg_cron `mahalla-announce` (новости о заданиях и событиях, 9:00–21:00 по Ташкенту) и `beast-tournament` (закрытие этапов турнира, раз в час). Без pg_cron этап закрывается при первом открытии турнира. Недельные лиги отключены.
- **Турнир** (`20261228000900`): сезон = календарный месяц. С 1-го по 21-е все города страны играют между собой, первый представляет страну в финале до конца месяца, потом объявляются топ-5 стран, а каждый видит место своей. Каждый этап с нуля, в счёт идут 50 самых активных жителей; срок и число лежат в `tournament_settings`. Опыт и уровни не сбрасываются. Дни считаются по UTC.
- **Кварталы и год** (`20261228001000`): очки всех жителей страны складываются за квартал. 1 июля первые два квартала дают полуфинал года (никто не вылетает), 31 декабря четыре квартала дают итог года со всеми странами; новый год игры начинается 31 декабря. Первый квартал начинается в день обновления сервера.
- **Страны** (`20270102000100`): Узбекистан 13 команд, Казахстан 17, Кыргызстан 7, Таджикистан 4, Туркменистан 5. Везде область играет одной командой со своим главным городом. Страна без жителей места не занимает, поэтому в квартале и году «из скольких» считается по странам, где уже кто-то живёт. Поиск в онбординге показывает только города выбранной страны.
- **Мои победы** (`user_trophies`): чемпион страны и места 1–5 в мире, квартале, полуфинале и году остаются у каждого, кто заработал очки. Имена города и страны копируются, поэтому переезд ничего не меняет. Одинокий город или страна без соперников наград не получает.
- **Чужие очки скрыты** (`20261228000800`): сервер отдаёт опыт только своего города (`sees_score`), прямое чтение таблиц закрыто RLS. Результаты видны после конца этапа.
- **Скриншоты и запись экрана** запрещены флагом `FLAG_SECURE` в `MainActivity`.
- Аватар выбирается из 12 мордочек (профиль → «Изменить профиль»), в `profiles.avatar_url` хранится код вида `beast:irbis`; загрузки своего фото в Storage нет.
- Пожаловаться можно на соседа (тап по строке в Топ-100) и на район (флажок на её странице). Причины приходят в админку кодами `name|cheating|spam|other`.
- Достижения открываются по полю `condition` (`beast_exists`, `xp`, `members`, `beast_level`, `tasks`), новые заводятся в админке. Подарки за задания хранятся в `task_rewards` и меняются через `admin_set_task_gifts`.
- Realtime: главная и зверь слушают таблицы `beasts` и `district_eggs` своего района, пока экран открыт (`LiveUpdatesRepositoryImpl`). На живом Realtime не проверено.
- Health Connect закреплён на `1.1.0-alpha10`: стабильная 1.1.0 требует compileSdk 36 + AGP 8.9.1; при обновлении AGP/SDK можно перейти.
- **Живой проект:** 28.12.2026 применены все миграции до `20261228001100` включительно (`20270102000100` с соседними странами ещё не применена) и новые версии `process-events` и `send-push-notifications`; `verify-play-purchase` обновлена 27.12.2026.
- **Проверить в Supabase:** Authentication → Sign In / Providers → Email: «Confirm email» включено, «Allow unverified email sign-ins» выключено.
- Уровня «махалля» больше нет (миграция `20261228000700`): потом каждая область объединена с главным городом (`20261228001100`): 13 команд, Ташкентская область играет за Ташкент. Города и районы области выключены, `cities.joined_city_id` ведёт к главному, поиск их находит (Хива → Ургенч). Прежние махалли выключены, а не удалены; жители переехали вместе с опытом и очками.
- `process-events` вставляет уведомления один раз (по отсутствию `event_results`), без уникального ограничения по уведомлениям.
- `supabase config.toml` обновлён под CLI 3.x (удалён `inbucket`, `auth.email.enabled`), но config не пушился в hosted-проект.
- На хосте сборки путь содержит кириллицу: Gradle запускался через junction `D:\work\mahalla-beast` + `android.overridePathCheck=true`; на латинском пути это не нужно.
- Использованный Personal Access Token и ключи, переданные в чат, стоит отозвать/ротировать после передачи.

---

## 5. Как продолжать локально

Требования: JDK 17, Android SDK Platform 35 + Build-Tools 35.0.0, Node.js 22+, `npx supabase` (CLI 3.x), опционально Docker для локального Supabase.

```powershell
# Android
cd android
copy local.properties.example local.properties   # заполнить SUPABASE_URL, SUPABASE_ANON_KEY, GOOGLE_WEB_CLIENT_ID
.\gradlew.bat --no-daemon :domain:test :core:common:testDebugUnitTest :data:testDebugUnitTest :app:assembleDebug
.\gradlew.bat --no-daemon :app:assembleRelease
```

```bash
# Админка
cd admin && cp .env.example .env   # VITE_SUPABASE_URL, VITE_SUPABASE_ANON_KEY (только anon!)
npm install && npm run dev         # http://localhost:5173
npm run build                      # dist/
```

```bash
# SQL-тесты (PGlite, без Supabase)
cd scripts/sql && npm install && npm test

# Живая приёмка (создаёт и удаляет тестовые данные)
SUPABASE_URL="https://hzrtyicxloghxkxrsiln.supabase.co" \
SUPABASE_ANON_KEY="<anon>" \
SUPABASE_SERVICE_ROLE_KEY="<service_role>" \
node scripts/live-acceptance.mjs

# Деплой функций и секретов (нужен PAT: https://supabase.com/dashboard/account/tokens)
SUPABASE_ACCESS_TOKEN=... npx supabase functions deploy <name> --project-ref hzrtyicxloghxkxrsiln --yes [--no-verify-jwt]
SUPABASE_ACCESS_TOKEN=... npx supabase secrets set KEY=value --project-ref hzrtyicxloghxkxrsiln --yes
```

Новые SQL-миграции: добавлять файлы в `supabase/migrations/` и применять либо `supabase link --project-ref hzrtyicxloghxkxrsiln` + `supabase db push` (попросит пароль БД), либо Management API (`POST https://api.supabase.com/v1/projects/hzrtyicxloghxkxrsiln/database/query`) + вручную вставлять версию в `supabase_migrations.schema_migrations` (как было сделано для 8 миграций).

Полезные ссылки: `README.md`, `docs/DEPLOY.md` (полный runbook и чек-лист раздела 31 ТЗ), `docs/BACKEND.md` (RPC-контракт, безопасность, деплой), `admin/README.md`, `mahalla_best.md` (ТЗ).
