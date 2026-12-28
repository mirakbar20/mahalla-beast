# Mahalla Beast

Android-приложение (Kotlin, Jetpack Compose, Clean Architecture) + Supabase backend, где жители одного города или района вместе растят общего зверя: задания, голосования, уровни, коллективные цели, события, рейтинги, косметика и достижения.

Полное ТЗ — `mahalla_best.md`.

Передача проекта (что сделано, что осталось, как продолжить) — `HANDOFF.md`.

## Текущий статус

Собрано и проверено:

| Блок | Статус |
|---|---|
| Мультимодульный Android-проект (21 модуль, Gradle 8.11.1, AGP 8.7.3, Kotlin 2.1.0, Hilt 2.54) | ✅ `:app:assembleDebug` — APK 27.1 МБ; `:app:assembleRelease` (R8) — 4.7 МБ |
| Дизайн-система (одна тёмно-фиолетовая тема, Inter, настоящие предметы вместо иконок, компоненты, локализация ru/uz/en) | ✅ |
| Фотографии шести видов зверей, одежда и яйцо, свет за зверем на Compose Canvas (дыхание, реакция на тап, настроения) | ✅ |
| Авторизация: Email/пароль, регистрация, сброс/обновление пароля, подтверждение email, Google ID Token (Credential Manager, nonce), Apple (через браузер, скрыт до `APPLE_SIGN_IN=true`), deep link `mahallabeast://auth-callback` | ✅ |
| Онбординг: язык, профиль (имя/ник), страна → область (играет за свой главный город) с поиском, кулдаун 30 дней | ✅ |
| Экраны: Главная (район, яйцо/зверь, цель района, дневник, активные соседи, быстрые ссылки), Зверь (голосование, питомец, черты, дневник), Задания (категории, отправка авто-заданий, коллективные цели, офлайн-очередь), Рейтинг (турнир городов и стран, кварталы, полуфинал и итог года, топ-100 соседей), Профиль (статистика, мои победы, достижения, настройки языка/графики, приватность, уведомления, выход), События, Магазин/Инвентарь | ✅ |
| Фото-подтверждения заданий: Photo Picker → EXIF-ориентация → JPEG до 1600px без метаданных → приватный Supabase Storage `task-proofs/<uid>/<uuid>.jpg` → `submit_task` → модерация; сервер проверяет путь и наличие файла | ✅ |
| Health Connect: запрос разрешения `READ_STEPS`, агрегация шагов за период задания, отправка `health_connect`-метаданных; сервер проверяет `source`, достижение цели и диапазон значения | ✅ |
| Google Play Billing: пакеты кристаллов `crystals_50/120/300/700`, BillingClient, серверная проверка через Edge Function `verify-play-purchase`, обновление кошелька | ✅ (реальные покупки требуют товаров и подписанного билда в Play Console) |
| Push-уведомления: запрос `POST_NOTIFICATIONS`, FCM-сервис, регистрация токена (`register_push_token`), Edge Function `send-push-notifications` (FCM HTTP v1, локализация ru/uz/en) | ✅ (нужны `google-services.json` и секреты Firebase) |
| Админ-панель (React 18 + Vite 6 + TypeScript + Supabase JS): вход через Supabase Auth с проверкой `is_admin`, обзор `get_admin_overview`, модерация фото-заявок через signed URL и жалоб, CRUD заданий/событий/товаров/районов/видов зверей, управление ролями пользователей | ✅ `npm run build` (tsc + vite) успешен |
| Профиль и уведомления: дата регистрации, история активности за 30 дней, переключатели категорий уведомлений; Edge Function `send-push-notifications` учитывает `enabled/tasks/events/district` | ✅ |
| Гостевой режим и путешествия: `get_guest_district` для `anon` и авторизованных (без PII жителей), экран города по тапу из итогов турнира (зверь/яйцо, достижения, дневник, гостевые события), участие в событиях с `guest_allowed`; флаг «Доступно гостям» в админке | ✅ |
| Аналитика и релиз: `FirebaseAnalyticsTracker` (Firebase Analytics + Crashlytics при наличии `google-services.json`, иначе лог в Logcat), события и screen-view во ViewModel, R8 + `shrinkResources`, опциональная подпись из `local.properties` | ✅ release-сборка и `lintVitalRelease` пройдены |
| Локальная БД (Room): кэш дашборда и ленты заданий, очередь отложенных отправок; DataStore: язык/графика/онбординг | ✅ |
| Supabase: 40+ таблиц, RLS на всех таблицах, 48 public-функций (RPC), бакет `task-proofs` с политиками, сиды, 4 Edge Functions (finalize-voting, process-events, verify-play-purchase, send-push-notifications) | ✅ проверено в PGlite + функциональный smoke-test всех ключевых RPC и триггеров |
| Тесты | ✅ 27 JVM-тестов без падений (13 domain + 5 core:common + 9 data-мапперы), SQL smoke-test (75+ проверок) |
| Инфраструктура качества | ✅ `docs/DEPLOY.md` (runbook + чек-лист готовности), `scripts/live-acceptance.mjs`, `.github/workflows/ci.yml` (SQL + admin + Android) |
| Живой Supabase-проект `hzrtyicxloghxkxrsiln` | ✅ 8 миграций + seed, 4 Edge Functions ACTIVE, 3 cron-задачи (pg_cron + pg_net), redirect `mahallabeast://auth-callback`, `CRON_SECRET`; `scripts/live-acceptance.mjs` — 22/22 проверок, тестовые данные удалены |

В процессе / следующие этапы (нужны внешние аккаунты и ключи владельца):

- Google OAuth: включён, Web Client ID и порядок настройки в `HANDOFF.md`, 4.2. Вход через Apple: код готов, нужен Apple Developer Program (`HANDOFF.md`, 4.2.1).
- Google Play Billing: товары `crystals_50/120/300/700`, сервисный аккаунт и секреты `GOOGLE_PLAY_PACKAGE_NAME`, `GOOGLE_SERVICE_ACCOUNT_EMAIL`, `GOOGLE_PRIVATE_KEY` для `verify-play-purchase`.
- FCM: `google-services.json` в `android/app/`, секреты `FCM_PROJECT_ID`, `FCM_SERVICE_ACCOUNT_EMAIL`, `FCM_PRIVATE_KEY` для `send-push-notifications`.
- Первый администратор (создать пользователя и выдать `role = 'admin'`), кастомный SMTP для production-писем, релизный keystore и подписанный AAB для Play internal testing.
- Опционально: Firebase Performance Monitoring, расширение инструментальных/Compose UI-тестов.

## Структура репозитория

```
.
├── mahalla_best.md                  # ТЗ
├── android/                         # Android-проект (Gradle root)
│   ├── app/                         # Application, MainActivity, root navigation, DI
│   ├── core/
│   │   ├── common/                  # AppError, валидаторы, LanguageManager, строки ошибок
│   │   ├── designsystem/            # Тема, типографика, компоненты, BeastArt, BeastStage
│   │   ├── navigation/              # Routes, MainTab, MBBottomBar
│   │   ├── network/                 # SupabaseGateway, DTO, ErrorMapper, deep link handler
│   │   ├── database/                # Room: кэш и очередь отправок
│   │   ├── datastore/               # UserPreferencesStore
│   │   ├── analytics/               # AnalyticsTracker + Firebase Analytics/Crashlytics адаптер
│   │   └── notifications/           # Каналы + FirebaseMessagingService
│   ├── domain/                      # Чистый Kotlin: модели, LevelMath, интерфейсы, use cases
│   ├── data/                        # Реализации репозиториев (Supabase + Room + DataStore), SyncWorker
│   └── feature/
│       ├── auth/                    # Welcome, Login, SignUp, Forgot, Reset, VerifyEmail
│       ├── onboarding/              # Язык → профиль → локация → район → вступление
│       ├── home/                    # Дашборд района
│       ├── beast/                   # Яйцо/голосование/зверь/дневник
│       ├── tasks/                   # Лента заданий, фото-подтверждения, Health Connect
│       ├── ranking/                 # Рейтинги
│       ├── profile/                 # Профиль и настройки
│       ├── events/                  # События: участие, прогресс, награды
│       ├── inventory/               # Магазин, инвентарь, экипировка
│       └── guest/                   # Гостевой визит в другой район: зверь, достижения, дневник, гостевые события
├── supabase/
│   ├── config.toml
│   ├── migrations/                  # 9 SQL-миграций (схема, RLS, RPC, админка, storage/валидация, push, гости)
│   ├── seed.sql                     # Узбекистан, 8 городов, 14 районов, 6 видов, 21 задание, 3 события, 12 предметов, 8 достижений
│   └── functions/                   # finalize-voting, process-events, verify-play-purchase, send-push-notifications (Deno TS)
├── admin/                           # Админ-панель (React 18 + Vite 6 + TypeScript + Supabase JS)
│   ├── src/pages/                   # Login, Dashboard, Moderation, Content (задания, события, магазин, районы, виды, пользователи)
│   └── README.md                    # Запуск, выдача роли admin, деплой
├── scripts/
│   ├── sql/                         # PGlite-проверка миграций/seed и функциональный smoke-test
│   └── live-acceptance.mjs          # Приёмочный скрипт для живого Supabase (RPC end-to-end)
├── .github/workflows/ci.yml         # CI: SQL (PGlite), сборка админки, Android-тесты + debug/release
└── docs/
    ├── BACKEND.md                   # Архитектура backend, RPC-контракт, деплой, секреты, валидация
    └── DEPLOY.md                    # Полный runbook деплоя, настройки сервисов и приёмки
```

## Быстрый старт: Android

Требования: JDK 17, Android SDK Platform 35 + Build-Tools 35.0.0.

1. `android/local.properties` (не коммитится, уже есть шаблон):

```properties
sdk.dir=D\:\\toolchains\\android-sdk
SUPABASE_URL=https://<project-ref>.supabase.co
SUPABASE_ANON_KEY=<anon-key>
GOOGLE_WEB_CLIENT_ID=<web-client-id>.apps.googleusercontent.com
```

2. Сборка и тесты:

```powershell
cd android
$env:JAVA_HOME = "D:\toolchains\jdk17"
$env:ANDROID_HOME = "D:\toolchains\android-sdk"
$env:GRADLE_USER_HOME = "D:\toolchains\gradle-home"
.\gradlew.bat --no-daemon :app:assembleDebug
.\gradlew.bat --no-daemon :domain:test
```

> В текущем окружении путь к проекту содержит кириллицу, поэтому сборка запускается через ASCII-junction `D:\work\mahalla-beast` → `android/` и в `gradle.properties` включён `android.overridePathCheck=true`. На обычном пути с латиницей это не требуется. Для ограниченной RAM выставлены `org.gradle.jvmargs=-Xmx2g`, `org.gradle.workers.max=2`, `kotlin.compiler.execution.strategy=in-process`.

3. Debug APK: `android/app/build/outputs/apk/debug/app-debug.apk`.

4. Релизная сборка (R8 + `shrinkResources`):

```powershell
# Опционально: подпись через android/local.properties (шаблон закомментирован там же)
# RELEASE_STORE_FILE=D\:\\keys\\mahalla-beast.jks
# RELEASE_STORE_PASSWORD=...
# RELEASE_KEY_ALIAS=...
# RELEASE_KEY_PASSWORD=...
.\gradlew.bat --no-daemon :app:assembleRelease
```

- Выход: `android/app/build/outputs/apk/release/` (`app-release.apk` при заданном keystore, иначе `app-release-unsigned.apk`), mapping — `android/app/build/outputs/mapping/release/mapping.txt`.
- Без `google-services.json` сборка работает, аналитика/крашлитикс пишут в Logcat; с файлом Gradle автоматически подключает плагины `google-services` и `firebase-crashlytics`, события уходят в Firebase.

### Конфигурация backend в приложении

`SupabaseConfig` собирается из `BuildConfig` (значения из `local.properties` или переменных окружения `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `GOOGLE_WEB_CLIENT_ID`). Если URL/ключ пустые, приложение не падает: экран приветствия показывает предупреждение, а репозитории возвращают `AppErrorKey.NOT_CONFIGURED`.

## Быстрый старт: Supabase

```bash
supabase login
supabase link --project-ref <ref>
supabase db push
psql "$DATABASE_URL" -f supabase/seed.sql
supabase functions deploy finalize-voting --no-verify-jwt
supabase functions deploy process-events --no-verify-jwt
supabase functions deploy verify-play-purchase
supabase functions deploy send-push-notifications --no-verify-jwt
```

Дальше:

- Authentication → URL Configuration: добавить `mahallabeast://auth-callback` (Site URL и Redirect URLs).
- Authentication → Providers → Google: включить, указать Web Client ID; тот же ID в `GOOGLE_WEB_CLIENT_ID`; в Google Cloud добавить Android OAuth клиент (package `uz.mahalla.beast`, SHA-1).
- Cron (Dashboard → Integrations → Cron): `finalize-voting` каждые 10 минут, `process-events` каждый час, `send-push-notifications` каждые 5 минут; секрет `CRON_SECRET` и заголовок `x-cron-secret`.
- Секреты Edge Functions `verify-play-purchase`: `GOOGLE_PLAY_PACKAGE_NAME=uz.mahalla.beast`, `GOOGLE_SERVICE_ACCOUNT_EMAIL`, `GOOGLE_PRIVATE_KEY` (и опционально `CRYSTAL_PACK_MAP`).
- Секреты Edge Functions `send-push-notifications`: `FCM_PROJECT_ID`, `FCM_SERVICE_ACCOUNT_EMAIL`, `FCM_PRIVATE_KEY` (или `GOOGLE_*` с правом Firebase Messaging).

### Play Billing и Firebase настройка

- **Play Console**: создать in-app продукты `crystals_50`, `crystals_120`, `crystals_300`, `crystals_700` (цены на усмотрение владельца); сервисный аккаунт с доступом к Android Publisher API (тот же ключ можно использовать для FCM, добавив право Firebase Messaging). Реальная покупка проходит только на подписанном билде, загруженном в Play Console (internal testing), с установленным Google Play.
- **Firebase**: добавить Android-приложение `uz.mahalla.beast` с SHA-1/SHA-256, скачать `google-services.json` в `android/app/` — Gradle подключит плагин автоматически при наличии файла; включить Cloud Messaging API (V1). Без файла приложение собирается и работает, push-часть мягко отключается (`FirebaseApp.getApps(context).isEmpty()` → no-op). Опционально добавить Crashlytics/Analytics.

## Быстрый старт: админ-панель

```bash
cd admin
cp .env.example .env   # VITE_SUPABASE_URL, VITE_SUPABASE_ANON_KEY (только anon-ключ, не service_role)
npm install
npm run dev            # http://localhost:5173
npm run build          # tsc --noEmit && vite build → dist/
```

Доступ открывается только профилям с `role = 'admin'`:
`update public.profiles set role = 'admin' where id = '<user-uuid>';`. Подробности и деплой — `admin/README.md`.

Подробности, RPC-контракт, правила античита и ограничения — в `docs/BACKEND.md`.

## Архитектура Android

- **Clean Architecture, 3 слоя**: `domain` (чистый Kotlin: модели, `LevelMath`, интерфейсы репозиториев, use cases), `data` (реализации на Supabase + Room + DataStore + WorkManager), `feature/*` (Compose + ViewModel, UI-состояние через `StateFlow`), `core/*` (инфраструктура и дизайн-система).
- **Supabase-kt 2.1.3** (`gotrue-kt`, `postgrest-kt`, `realtime-kt`, `storage-kt`), Ktor OkHttp 2.3.8. Все вызовы идут через `SupabaseGateway` (RPC raw JSON) и декодируются собственным `Json` со SnakeCase-стратегией в DTO (`core/network/dto`), поэтому JSON-ключи backend и DTO совпадают автоматически.
- **Офлайн-первый режим**: дашборд и лента заданий кэшируются в Room (при отсутствии сети возвращается кэш), отправка заданий при сетевой ошибке ставится в очередь `pending_submissions` с идемпотентным ключом и отправляется `PendingSubmissionSyncWorker` (WorkManager + Hilt), награды начисляются только после ответа сервера.
- **Навигация**: root-состояние (`Loading` → `Auth` → `Onboarding`/`Recovery` → `Main`) в `MainViewModel`; 5 вкладок с кастомным нижним баром; deep link `mahallabeast://auth-callback` обрабатывается `AuthDeepLinkHandler` (`handleDeeplinks`), recovery открывает экран сброса пароля.
- **Дизайн**: одна тёмно-фиолетовая тема, за зверем горит мягкий свет. Белая кнопка — главное действие, розовый — прогресс, сиреневый — второстепенное. Карточки стеклянные, без рамок. Шрифт Inter. Нарисованных иконок нет: в меню, кнопках и строках стоят собственные рендеры предметов (`MBIllustration`), аватар житель выбирает из 12 мордочек (`MBFace`, `MBAvatar`). Звери и аватары — настоящие фотографии животных с Wikimedia Commons (`BeastArt`, `MBFace`), одежда, награды и товары — собственные рендеры из реалистичных материалов (`Outfit`, `MBIllustration`), сгенерированных нейросетью картинок нет; поддерживаются настроения, реакция на тап и reduced-motion. Лицензии: `docs/THIRD_PARTY.md`.
- **Локализация**: `values/` (ru, по умолчанию), `values-uz/`, `values-en/` во всех фичах и ядре; переключение через `AppCompatDelegate.setApplicationLocales` + `localeConfig`.

## Проверки

| Команда | Результат |
|---|---|
| `gradlew --no-daemon :app:assembleDebug` | BUILD SUCCESSFUL, APK 27.1 МБ |
| `gradlew --no-daemon :domain:test :core:common:testDebugUnitTest :data:testDebugUnitTest` | BUILD SUCCESSFUL, 27 тестов, 0 падений (13 domain + 5 core:common + 9 data-мапперы) |
| `gradlew --no-daemon :app:assembleRelease` | BUILD SUCCESSFUL (R8 + shrinkResources + lintVitalRelease), `app-release-unsigned.apk` 4.7 МБ, `mapping.txt` создан |
| PGlite: миграции + seed | все 9 миграций и seed применились, 48 public-функций |
| PGlite: `smoke.mjs` | 75+ проверок: signup trigger, onboarding, join/voting/hatch, задачи/награды/идемпотентность, Health Connect (source/value/цель), фото-заявка + проверка пути и наличия объекта в Storage, модерация, рейтинги, события, магазин, экипировка, админка, покупка кристаллов, push-токены, гостевой доступ (anon, отсутствие PII, скрытие не-гостевых событий, вступление гостя из другого района в гостевой ивент) |
| `admin: npm run build` | `tsc --noEmit` + `vite build` успешно (dist: JS ~439 КБ / 120 КБ gzip, CSS ~13.2 КБ) |
| `scripts/sql: npm test` | PGlite: все 9 миграций + seed, 48 public-функций, `SMOKE TEST PASSED` |
| `scripts/live-acceptance.mjs` | готов; запускается после деплоя с `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `SUPABASE_ANON_KEY` и удаляет тестовые данные |

## Ближайшие шаги

1. Включить внешние интеграции в живом проекте `hzrtyicxloghxkxrsiln`: секреты Play Billing и FCM, `google-services.json`, создать первого администратора (см. `docs/DEPLOY.md`).
2. Собрать подписанный AAB и проверить покупки/push/Google-вход в Play internal testing.
3. Опционально: Firebase Performance Monitoring, инструментальные Compose UI-тесты.
