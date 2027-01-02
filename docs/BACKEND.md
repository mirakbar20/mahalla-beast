# Mahalla Beast — backend (Supabase)

PostgreSQL + Row Level Security + SECURITY DEFINER RPC + Deno Edge Functions.

## Layout

```
supabase/
├── config.toml
├── seed.sql
├── migrations/
│   ├── 20261223000100_initial_schema.sql     # 40+ tables, constraints, indexes, signup trigger
│   ├── 20261223000200_rls.sql                # helpers, RLS policies, table/function grants
│   ├── 20261223000300_game_functions.sql     # core helpers, context, onboarding, dashboard, beast, voting
│   ├── 20261223000350_tasks_social_functions.sql # tasks, rankings, stats, events, inventory, reports
│   ├── 20261223000400_admin_functions.sql    # moderation, admin upserts, Google Play credit helper
│   ├── 20261224000100_proof_storage_and_validation.sql # private task-proofs bucket, RLS, proof/health triggers
│   ├── 20261224000200_push_notifications.sql # push token RPCs, notifications.push_sent_at queue marker
│   ├── 20261224000300_guest_mode.sql        # events.guest_allowed, public get_guest_district, guest events
│   ├── 20261226000100_lock_internal_functions.sql # internal functions closed to API clients, purchase crediting
│   ├── 20261226000200_count_open_tasks.sql       # Home counts only the tasks that are still open
│   ├── 20261227000100_require_confirmed_email.sql # check_request(): no API for an unconfirmed email
│   ├── 20261227000200_regions.sql                # regions, kinds of cities, search, add_mahalla
│   ├── 20261227000300_places_of_uzbekistan.sql   # 14 regions, 206 cities and districts, 2348 rural mahallas
│   ├── 20261227000400_say_mahalla.sql            # texts, taken back by 20261228000700
│   ├── 20261228000100 … 20261228000600           # leagues, news, admin tools, live updates, items
│   ├── 20261228000700_one_beast_per_district.sql # one beast per city, no mahallas, 178 places
│   ├── 20261228000800_secret_scores.sql          # the points of other cities do not leave the server
│   ├── 20261228000900_tournament.sql             # the month: cities for three weeks, then the final of countries
│   ├── 20261228001000_quarters_and_trophies.sql  # quarters, semifinal of the year, the year, lasting victories
│   ├── 20261228001100_one_team_per_region.sql    # a region plays for its main city, 13 teams
│   └── 20270102000100_neighbour_countries.sql    # Kazakhstan, Kyrgyzstan, Tajikistan, Turkmenistan: 33 teams
└── functions/
    ├── finalize-voting/index.ts              # cron: closes voting sessions, hatches beasts
    ├── process-events/index.ts               # cron: finalizes event results + notifications
    ├── verify-play-purchase/index.ts         # verifies Google Play purchase, credits crystals, consumes it
    └── send-push-notifications/index.ts      # cron: sends queued notifications via FCM HTTP v1
```

## Setup

```bash
supabase login
supabase link --project-ref <your-project-ref>
supabase db push                 # applies migrations/
psql "$DATABASE_URL" -f supabase/seed.sql   # or: supabase db reset (local)
supabase functions deploy finalize-voting --no-verify-jwt
supabase functions deploy process-events --no-verify-jwt
supabase functions deploy verify-play-purchase
supabase functions deploy send-push-notifications --no-verify-jwt
```

Configure cron (Dashboard → Integrations → Cron, or `pg_cron`):

- `finalize-voting` — every 10 minutes
- `process-events` — every hour
- `send-push-notifications` — every 5 minutes
- All three accept `x-cron-secret: <CRON_SECRET>`; set `CRON_SECRET` in function secrets.

### Confirmed email

Two locks, so that one wrong setting does not open the game to addresses nobody owns:

1. Supabase Auth: Authentication → Sign In / Providers → Email: "Confirm email" must be on and "Allow unverified email sign-ins" must be off.
2. The database: PostgREST calls `check_request()` before every request (`pgrst.db_pre_request` of the role `authenticator`) and refuses an account without a confirmed email. It works whatever the first setting is.

If the setting of the role is ever lost, bring it back with `alter role authenticator set pgrst.db_pre_request = 'public.check_request'; notify pgrst, 'reload config';`.

### Places

Country → region → its main city. A region is one team: 13 in all, the Tashkent region plays for Tashkent. The other towns and districts are switched off and point to the main city with `cities.joined_city_id`. Every active row of `cities` has exactly one active row in `districts`: the beast, its level and its residents. The mahallas that used to be below it are switched off (`is_active = false`), not deleted.
Regions, cities and districts come from open MIT data (`supabase/licenses/open-data.txt`). `search_districts` finds a city by its own name, by its region or by any town or district that plays for it and ignores case and apostrophes.

### Function secrets

| Secret | Used by | Meaning |
|---|---|---|
| `SUPABASE_URL` | all (auto) | Project URL |
| `SUPABASE_SERVICE_ROLE_KEY` | all (auto) | Service role key; never ship to the app |
| `CRON_SECRET` | finalize-voting, process-events, send-push-notifications | Shared secret checked in `x-cron-secret` |
| `GOOGLE_PLAY_PACKAGE_NAME` | verify-play-purchase | `uz.mahalla.beast` |
| `GOOGLE_SERVICE_ACCOUNT_EMAIL` | verify-play-purchase, send-push-notifications (fallback) | Play Console service account email with Android Publisher API access |
| `GOOGLE_PRIVATE_KEY` | verify-play-purchase, send-push-notifications (fallback) | Service account private key (PEM, `\n` may be escaped) |
| `CRYSTAL_PACK_MAP` | verify-play-purchase | Optional JSON map `{"crystals_50":50,"crystals_120":120,"crystals_300":300,"crystals_700":700}` |
| `FCM_PROJECT_ID` | send-push-notifications | Firebase project id |
| `FCM_SERVICE_ACCOUNT_EMAIL` / `FCM_PRIVATE_KEY` | send-push-notifications | Service account with Firebase Cloud Messaging API access (falls back to `GOOGLE_SERVICE_ACCOUNT_EMAIL` / `GOOGLE_PRIVATE_KEY`) |

### Auth configuration (Dashboard)

1. Authentication → URL Configuration → Site URL / Redirect URLs: add `mahallabeast://auth-callback`.
2. Providers → Google: enable, add Web Client ID. Put the same **Web Client ID** into `android/local.properties` as `GOOGLE_WEB_CLIENT_ID`. Also add the Android client (package `uz.mahalla.beast` + SHA-1) to the Google Cloud OAuth client used by Credential Manager.
3. Email templates: Supabase appends `#access_token=...&type=recovery` (or `type=signup`) to `redirect_to` automatically. Make sure the Redirect URL above is allow-listed. The Android app handles the link via `AuthDeepLinkHandler` and `supabase.handleDeeplinks(intent)`.
4. `enable_confirmations`: when ON, sign-up returns "check email" and the app opens the verification screen; when OFF, the app goes straight to onboarding.

## Security model

- RLS is enabled on **every** public table. Clients only have `SELECT` on read tables plus a few own-row writes (`user_settings`, `notifications`, `push_tokens`). All game mutations are `SECURITY DEFINER` RPCs with a locked `search_path = public, pg_temp`.
- Functions named `_*` are internal: `EXECUTE` is revoked from `anon` and `authenticated`. New functions get no client grant by default, so grant each new RPC explicitly.
- `auth.uid()` is validated in every RPC. `is_admin()` / `is_moderator()` guard admin/moderation RPCs.
- Client rate limits (DB-side, per user): task submissions 10/hour and 30/day, beast interactions 30/day and 1 per 3 s, content reports 5/hour.
- Idempotency: `submit_task` (user + idempotency key), `buy_item` (wallet transaction key), `_credit_purchase` (purchase token), `claim_event_reward` (once per participant), `join_event` (unique participant), voting (one vote per session, changeable), task periods (daily/weekly/seasonal/event/group-per-day).
- Cosmetics only in the shop; no pay-to-win. Premium currency (`crystals`) is credited only by `_credit_purchase` (service role only).
- No punishing mechanics: beast mood/energy never decay into penalties; interacting only adds.

## RPC contract (jsonb keys match Android DTOs in `core/network/dto`)

| RPC | Purpose |
|---|---|
| `get_my_context()` | profile, settings, wallet, district, membership, egg, voting, cooldown, is_admin, onboarded |
| `update_profile(p_username, p_display_name, p_avatar_url, p_is_profile_public)` | validated profile update, returns profile |
| `update_settings(p_language, p_theme, p_graphics_mode, p_notifications)` | validated settings, returns settings |
| `search_districts(p_query)` | jsonb array of districts (ru/uz/en names, case-insensitive) |
| `join_district(p_district_id)` | joins/changes district with 30-day cooldown, updates egg, starts voting at threshold |
| `get_district(p_district_id)` / `get_guest_district(p_district_id)` | public district card (no PII). `get_guest_district` is callable by `anon` and authenticated users: district aggregates, egg, beast, achievements, diary and `guest_events` (events with `guest_allowed = true`); returns `viewer_is_member`, `is_guest_session` |
| `get_home_dashboard(p_district_id)` | district, beast, egg, voting, counts, diary, goal, top contributors |
| `get_beast(p_district_id)` | `{beast, recent_diary, equipped_items}` (beast may be null) |
| `interact_with_beast(p_beast_id, p_action)` | `pet` / `cheer` / `wake`, rate-limited |
| `get_voting(p_district_id)` | active session + candidates + tallies + my vote |
| `ensure_voting_session(p_district_id)` | idempotently starts voting when egg threshold reached |
| `cast_vote(p_session_id, p_species_id)` | active member, one vote per session, changeable |
| `finalize_voting(p_session_id)` | service role / moderator / after `ends_at`; deterministic winner, hatches beast + DNA + diary |
| `get_beast_diary(p_beast_id, p_limit, p_offset)` | paginated diary |
| `get_tasks_feed(p_district_id)` | available tasks with per-period user state + collective progress |
| `submit_task(p_task_id, p_proof_url, p_metadata, p_idempotency_key)` | see rules below |
| `get_my_submissions(p_limit, p_offset)` | own submission history |
| `get_rankings(p_scope, p_period, p_limit, p_offset, p_district_id)` | users of the own city; daily/weekly/seasonal (this month)/all_time. Of cities only the own one is shown |
| `get_tournament()` | the month: stage, dates, own place and points, results of finished stages, top 5 countries; `quarter`: the quarter now, finished quarters, the semifinal and the year |
| `get_city_place(p_city_id)` | the place of a city for the picker, foreign points are zero |
| `get_profile_stats()` | total xp, tasks completed, streak, achievements, 30-day activity, `trophies` |
| `get_events(p_district_id)`, `join_event(p_event_id)`, `claim_event_reward(p_event_id)` | event list / join / claim reward |
| `get_inventory()`, `buy_item(p_item_id, p_idempotency_key)` | shop + wallet; atomic purchase |
| `equip_item(p_inventory_id, p_slot)`, `unequip_item(p_inventory_id)` | cosmetics equip + `beast_items` sync |
| `report_content(p_target_type, p_target_id, p_reason, p_details)` | moderation report |
| `register_push_token(p_token, p_platform)` / `unregister_push_token(p_token)` | FCM token registration for the current user (upsert by token, reassigns owner on conflict) |
| `review_submission(p_submission_id, p_decision, p_reason)` | moderator/admin approve or reject |
| `get_admin_overview()` | admin dashboard data |
| `admin_upsert_district/species/task/event/catalog_item/achievement(...)` | admin CRUD with `audit_logs` |
| `admin_set_user_role(p_user_id, p_role)`, `admin_resolve_report(...)` | admin actions |
| `_credit_purchase(...)` | service-role-only purchase credit (crystals) |

### Task verification rules

- `auto` and `health_connect` → auto-approved on submit. `health_connect` requires `p_metadata = {"source":"health_connect","value":<steps>}`; a BEFORE INSERT trigger validates source, numeric value, reached target (`value >= tasks.target_value`) and a sane upper bound (5,000,000).
- `photo` and `moderation` → require non-empty `p_proof_url`; submission stays `pending` until a moderator calls `review_submission`.
- Proof path security: `task-proofs` is a private bucket (5 MB, image/jpeg + image/png). Users may insert/select only inside `task-proofs/<auth.uid()>/…`; moderators/admins can read all and delete. A BEFORE INSERT trigger verifies that `proof_url` starts with the submitter's uid folder and that the object exists in `storage.objects`.
- Period uniqueness (pending/approved): daily — once per UTC day; weekly — once per ISO week; seasonal — once per task window; event — once per event window; group — once per UTC day per member, contributes `+1` to the district collective task (period = current week, completes at `target_value`).
- Rewards: coins via wallet transaction (idempotency `task-coins-<submission>`), beast XP with level-ups (`xp_to_next(level) = 100 + (level-1)*75`) and stages (`1–4 baby`, `5–9 young`, `10–19 adult`, `20+ advanced`), district XP and level (`floor(sqrt(xp/500))+1`), daily stats, user contributions, member contribution XP, diary entries for level-up/stage-up/hatch/collective victory, district achievements, low-volume notifications.

## Validation performed

- All 9 migrations + `seed.sql` were executed successfully against PGlite (PostgreSQL WASM) with mocked `auth.users` / `auth.uid()`, mocked `storage` schema (`buckets`, `objects`, `foldername`) and roles `anon`, `authenticated`, `service_role`.
- Seed result: 1 country, 8 cities, 14 districts, 6 species, 21 tasks, 3 events (2 guest-allowed), 12 catalog items, 8 achievements; 48 public functions.
- Functional smoke test passed: signup trigger → profile update → join district → egg progress → auto voting session → cast vote → finalize → hatch (DNA + diary) → home dashboard → beast interaction → tasks feed → auto task submit + idempotent replay + duplicate rejection → group collective progress → Health Connect (missing value rejected, below target rejected, valid 35k steps auto-approved) → photo submission (no proof rejected, foreign path rejected, missing object rejected, pending created) → moderation approve → profile stats (4 tasks, 200 XP) → rankings → events/join → shop purchase + idempotency → equip/unequip → admin overview → report → push token register/upsert/unregister → purchase credit + idempotency → guest mode (anon access, no user PII, non-guest event hidden, cross-district guest joins a guest event and sees joined state).
- Edge Functions are real implementations against `supabase-js@2` / `jose@5`; they were not deployed or executed against a live Supabase project in this environment.
- Android: `:app:assembleDebug` successful with photo upload, Health Connect, Events/Shop UI, Google Play Billing and push-token/FCM integration; `:domain:test` green.
- Play Billing client (`BillingClient 7.1.1`) and FCM flows compile and handle unavailable Google Play / missing Firebase gracefully, but real purchases and push delivery require Play Console products, a signed Play build, `google-services.json` and Firebase/FCM credentials, so they were not exercised end-to-end here.

## Notes / limits

- Push delivery: `send-push-notifications` polls `notifications where push_sent_at is null`, sends via FCM HTTP v1, deletes UNREGISTERED/INVALID_ARGUMENT tokens, marks successful rows; transient failures stay queued for the next cron run. Requires `FCM_PROJECT_ID` + service account; the Android app registers/refreshes FCM tokens via `register_push_token` and skips silently when Firebase is not configured (`google-services.json` absent).
- Photo proofs are uploaded to the private `task-proofs` bucket; the Android client re-encodes images (max 1600 px, JPEG 82, EXIF orientation applied and metadata stripped) before upload. Moderators review them through signed URLs (admin panel is a future stage).
- Health Connect values are client-reported from `HealthConnectClient.aggregate` (steps) and validated for consistency/target server-side; there is no Google Fit server-side verification.
- Play Billing: the client launches the billing flow for the four crystal packs, then sends `{product_id, purchase_token}` to `verify-play-purchase`; the Edge Function verifies with Android Publisher API, calls `_credit_purchase` (idempotent by token) and only then consumes the product. If the consume fails, the app reports the purchase again later and the function finishes it without crediting twice.
- Guest mode / travel: `get_guest_district` is public (`anon` + `authenticated`) and returns only district-level aggregates, the public beast, achievements, diary and guest-allowed events — no user ids, names, emails or contributor lists. Events carry `guest_allowed` (admin-editable via `admin_upsert_event(... p_guest_allowed)`); seeded guest events: `spring_navruz`, `mahalla_day`. Any authenticated user can call `join_event` for a guest-allowed event; progress/claim use the user's own approved submissions in the event window.
- A scheduled `process-events` job needs a unique notification dedupe; it currently inserts once when `event_results` is first created.
