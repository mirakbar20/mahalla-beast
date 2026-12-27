import { PGlite } from "@electric-sql/pglite";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../../supabase");
const files = [
  "migrations/20261223000100_initial_schema.sql",
  "migrations/20261223000200_rls.sql",
  "migrations/20261223000300_game_functions.sql",
  "migrations/20261223000350_tasks_social_functions.sql",
  "migrations/20261223000400_admin_functions.sql",
  "migrations/20261224000100_proof_storage_and_validation.sql",
  "migrations/20261224000200_push_notifications.sql",
  "migrations/20261224000300_guest_mode.sql",
  "migrations/20261226000100_lock_internal_functions.sql",
  "migrations/20261226000200_count_open_tasks.sql",
  "migrations/20261227000100_require_confirmed_email.sql",
  "migrations/20261227000200_regions.sql",
  "migrations/20261227000300_places_of_uzbekistan.sql",
  "migrations/20261227000400_say_mahalla.sql",
  "migrations/20261228000100_ranking_avatars.sql",
  "seed.sql",
];
const db = new PGlite();
await db.exec(`
  create schema if not exists auth;
  create table auth.users (id uuid primary key, email text, raw_user_meta_data jsonb default '{}'::jsonb,
    email_confirmed_at timestamptz, phone_confirmed_at timestamptz);
  create or replace function auth.uid() returns uuid language sql stable as $$
    select coalesce(
      nullif(current_setting('request.jwt.claim.sub', true), ''),
      nullif(current_setting('request.jwt.claims', true), '')::jsonb ->> 'sub'
    )::uuid
  $$;
  create schema if not exists storage;
  create table storage.buckets (
    id text primary key, name text, public boolean default false,
    file_size_limit bigint, allowed_mime_types text[]
  );
  create table storage.objects (
    id uuid primary key default gen_random_uuid(),
    bucket_id text, name text, owner uuid,
    created_at timestamptz default now(),
    unique (bucket_id, name)
  );
  alter table storage.objects enable row level security;
  create or replace function storage.foldername(name text) returns text[]
  language sql immutable as $$ select string_to_array(name, '/') $$;
`);
for (const role of ["anon", "authenticated", "service_role"]) {
  await db.exec(`create role ${role} nologin;`);
}
await db.exec(`grant usage on schema public, auth to anon, authenticated, service_role;`);
// Hosted Supabase grants every new function in public to the API roles directly, not through PUBLIC.
await db.exec(`alter default privileges in schema public grant execute on functions to anon, authenticated, service_role;`);
for (const f of files) await db.exec(fs.readFileSync(path.join(root, f), "utf8"));

const USER_ID = "aaaaaaaa-0000-4000-8000-000000000001";
const DISTRICT_ID = "20000000-0000-4000-8000-000000000001";
const SPECIES_QUMTOSH = "30000000-0000-4000-8000-000000000001";

function check(condition, label) {
  if (!condition) throw new Error("ASSERT FAILED: " + label);
  console.log("ok  ", label);
}

await db.exec(`
  update districts set egg_threshold = 1 where id = '${DISTRICT_ID}';
  insert into auth.users (id, email, raw_user_meta_data)
  values ('${USER_ID}', 'aziz@example.com', '{"display_name":"Азиз"}'::jsonb);
`);
const prof0 = (await db.query(`select * from profiles where id = '${USER_ID}'`)).rows[0];
check(!!prof0 && prof0.username.startsWith("user_"), "signup trigger creates profile");
const settings0 = (await db.query(`select * from user_settings where user_id = '${USER_ID}'`)).rows[0];
check(settings0.language === "ru", "signup trigger creates settings");
const wallet0 = (await db.query(`select * from wallet_balances where user_id = '${USER_ID}'`)).rows[0];
check(wallet0.coins === 0, "signup trigger creates wallet");

await db.exec(`select set_config('request.jwt.claim.sub', '${USER_ID}', false);`);

let r = await db.query(`select update_profile('aziz_01', 'Азиз', null, null) as j`);
check(r.rows[0].j.username === "aziz_01", "update_profile returns profile json");

r = await db.query(`select join_district('${DISTRICT_ID}') as j`);
check(r.rows[0].j.district.id === DISTRICT_ID, "join_district returns district");
check(r.rows[0].j.egg.progress === 1, "egg progress increments");
check(!!r.rows[0].j.voting && r.rows[0].j.voting.session !== null, "voting session auto-starts at threshold");

r = await db.query(`select get_my_context() as j`);
check(r.rows[0].j.onboarded === true, "get_my_context onboarded true");
check(r.rows[0].j.district.members_count === 1, "members_count = 1");

r = await db.query(`select get_voting('${DISTRICT_ID}') as j`);
const sessionId = r.rows[0].j.session.id;
check(r.rows[0].j.candidates.length === 6, "voting returns 6 species candidates");

r = await db.query(`select cast_vote('${sessionId}', '${SPECIES_QUMTOSH}') as j`);
check(r.rows[0].j.my_vote_species_id === SPECIES_QUMTOSH, "cast_vote stores vote");
const qum = r.rows[0].j.candidates.find((c) => c.species.code === "qumtosh");
check(qum.votes === 1 && qum.is_my_vote === true, "vote tallies updated");

await db.exec(`update district_voting_sessions set ends_at = now() - interval '1 minute' where id = '${sessionId}';`);
r = await db.query(`select finalize_voting('${sessionId}') as j`);
check(!!r.rows[0].j.beast && r.rows[0].j.beast.species.code === "qumtosh", "finalize_voting hatches winner");
check(r.rows[0].j.beast.level === 1 && r.rows[0].j.beast.dna.horn_type === "curved", "beast dna from species traits");
check(r.rows[0].j.recent_diary.length >= 1, "diary entry created on hatch");

r = await db.query(`select get_home_dashboard('${DISTRICT_ID}') as j`);
check(r.rows[0].j.beast.id !== undefined, "home dashboard includes beast");
check(r.rows[0].j.viewer_is_member === true, "dashboard viewer_is_member");
const openTasks = r.rows[0].j.tasks_available_count;

r = await db.query(`select get_beast('${DISTRICT_ID}') as j`);
const beastId = r.rows[0].j.beast.id;

r = await db.query(`select interact_with_beast('${beastId}', 'pet') as j`);
check(r.rows[0].j.reaction === "pet" && r.rows[0].j.mood === 89, "interact_with_beast pet");

r = await db.query(`select get_tasks_feed('${DISTRICT_ID}') as j`);
check(r.rows[0].j.tasks.length >= 15, "tasks feed returns tasks, got " + r.rows[0].j.tasks.length);
const dailyWater = r.rows[0].j.tasks.find((t) => t.code === "daily_water");
check(!!dailyWater && dailyWater.user_state.status === "available", "daily_water available");
const groupSteps = r.rows[0].j.tasks.find((t) => t.code === "group_steps");
check(!!groupSteps && groupSteps.collective === null, "group task without district_tasks has null collective");

const taskId = dailyWater.id;
r = await db.query(`select submit_task('${taskId}', null, '{}'::jsonb, 'idem-1') as j`);
check(r.rows[0].j.auto_approved === true && r.rows[0].j.xp_awarded === 20 && r.rows[0].j.coins_awarded === 3, "submit auto task rewards");
check(r.rows[0].j.beast_level === 1 && r.rows[0].j.leveled_up === false, "beast level after 20 xp");

r = await db.query(`select submit_task('${taskId}', null, '{}'::jsonb, 'idem-1') as j`);
check(r.rows[0].j.xp_awarded === 20 && r.rows[0].j.submission.status === "approved", "idempotent replay returns same result");

let dupErr = null;
try { await db.query(`select submit_task('${taskId}', null, '{}'::jsonb, 'idem-2') as j`); } catch (e) { dupErr = e.message; }
check(dupErr && dupErr.includes("already submitted"), "duplicate daily submission rejected: " + dupErr);

r = await db.query(`select submit_task('${groupSteps.id}', null, '{}'::jsonb, 'idem-g-1') as j`);
check(r.rows[0].j.auto_approved === true, "group task contribution accepted");
r = await db.query(`select get_tasks_feed('${DISTRICT_ID}') as j`);
const groupNow = r.rows[0].j.tasks.find((t) => t.code === "group_steps");
check(!!groupNow.collective && groupNow.collective.progress === 1 && groupNow.collective.target === 500, "collective progress stored");

r = await db.query(`select get_home_dashboard('${DISTRICT_ID}') as j`);
check(!!r.rows[0].j.current_goal && r.rows[0].j.current_goal.code === "group_steps", "home dashboard current goal");
check(r.rows[0].j.tasks_available_count === openTasks - 2, "two finished tasks are no longer counted as available");

let feed = (await db.query(`select get_tasks_feed('${DISTRICT_ID}') as j`)).rows[0].j.tasks;
const hcTask = feed.find((t) => t.verification_type === "health_connect");
let hcErr = null;
try { await db.query(`select submit_task('${hcTask.id}', null, '{"source":"health_connect"}'::jsonb, 'idem-hc-0') as j`); } catch (e) { hcErr = e.message; }
check(hcErr && hcErr.includes("health_connect value is required"), "health_connect requires value: " + hcErr);
let hcLowErr = null;
try { await db.query(`select submit_task('${hcTask.id}', null, '{"source":"health_connect","value":10}'::jsonb, 'idem-hc-low') as j`); } catch (e) { hcLowErr = e.message; }
check(hcLowErr && hcLowErr.includes("health_connect target not reached"), "health_connect enforces target: " + hcLowErr);
r = await db.query(`select submit_task('${hcTask.id}', null, '{"source":"health_connect","value":35000}'::jsonb, 'idem-hc-1') as j`);
check(r.rows[0].j.auto_approved === true && r.rows[0].j.xp_awarded === 80 && r.rows[0].j.coins_awarded === 30, "health_connect task auto-approved");

const photo = feed.find((t) => t.verification_type === "photo");
let proofErr = null;
try { await db.query(`select submit_task('${photo.id}', null, '{}'::jsonb, 'idem-photo-0') as j`); } catch (e) { proofErr = e.message; }
check(proofErr && proofErr.includes("proof required"), "photo task requires proof: " + proofErr);
let proofPathErr = null;
try { await db.query(`select submit_task('${photo.id}', 'someone-else/photo1.jpg', '{}'::jsonb, 'idem-photo-bad') as j`); } catch (e) { proofPathErr = e.message; }
check(proofPathErr && proofPathErr.includes("invalid proof path"), "foreign proof path rejected: " + proofPathErr);
let proofMissingErr = null;
try { await db.query(`select submit_task('${photo.id}', '${USER_ID}/missing.jpg', '{}'::jsonb, 'idem-photo-missing') as j`); } catch (e) { proofMissingErr = e.message; }
check(proofMissingErr && proofMissingErr.includes("proof file not found"), "missing proof object rejected: " + proofMissingErr);
await db.exec(`insert into storage.objects(bucket_id, name, owner) values ('task-proofs', '${USER_ID}/photo1.jpg', '${USER_ID}');`);
r = await db.query(`select submit_task('${photo.id}', '${USER_ID}/photo1.jpg', '{}'::jsonb, 'idem-photo-1') as j`);
const pendingSubId = r.rows[0].j.submission.id;
check(r.rows[0].j.submission.status === "pending" && r.rows[0].j.auto_approved === false, "photo task creates pending submission");

await db.exec(`update profiles set role = 'admin' where id = '${USER_ID}';`);
r = await db.query(`select review_submission('${pendingSubId}', 'approve', null) as j`);
check(r.rows[0].j.submission.status === "approved" && r.rows[0].j.xp_awarded === 50, "review_submission approve awards rewards");

r = await db.query(`select get_profile_stats() as j`);
check(r.rows[0].j.tasks_completed === 4 && r.rows[0].j.total_xp === 200, "profile stats totals: " + JSON.stringify({ xp: r.rows[0].j.total_xp, tasks: r.rows[0].j.tasks_completed }));
check(r.rows[0].j.achievements.length === 8, "profile stats achievements 8");

r = await db.query(`select get_rankings('districts', 'weekly', 50, 0, null) as j`);
check(r.rows[0].j.entries.length === 1 && r.rows[0].j.entries[0].id === DISTRICT_ID, "district ranking: only the inhabited one, first place");
r = await db.query(`select get_rankings('users', 'weekly', 50, 0, '${DISTRICT_ID}') as j`);
check(r.rows[0].j.entries.length === 1 && r.rows[0].j.my_entry !== null, "users ranking includes me");
check(r.rows[0].j.entries[0].avatar_url === null, "nobody has a face before choosing one");
await db.query(`select update_profile(p_avatar_url => 'beast:irbis') as j`);
r = await db.query(`select get_rankings('users', 'weekly', 100, 0, '${DISTRICT_ID}') as j`);
check(r.rows[0].j.entries[0].avatar_url === "beast:irbis" && r.rows[0].j.my_entry.avatar_url === "beast:irbis", "the ranking shows the chosen face");

r = await db.query(`select get_events('${DISTRICT_ID}') as j`);
check(r.rows[0].j.events.length === 3, "get_events returns 3 events");
const eventId = r.rows[0].j.events[0].id;
r = await db.query(`select join_event('${eventId}') as j`);
check(r.rows[0].j.joined === true, "join_event");
let claimErr = null;
try { await db.query(`select claim_event_reward('${eventId}') as j`); } catch (e) { claimErr = e.message; }
console.log("info claim_event_reward (expected goal-not-reached or success):", claimErr ?? "claimed");

r = await db.query(`select get_inventory() as j`);
check(r.rows[0].j.catalog.length === 12, "shop catalog 12 items");
const walletCoins = r.rows[0].j.wallet.coins;
check(walletCoins === 53, "coins from tasks: " + walletCoins);
await db.query(`select _add_wallet('${USER_ID}', 'coins', 500, 'test_topup', null, 'test-topup-1')`);
r = await db.query(`select get_inventory() as j`);
const coinsBeforeBuy = r.rows[0].j.wallet.coins;
const cheapItem = r.rows[0].j.catalog.find((i) => i.price <= coinsBeforeBuy && i.currency === "coins");
r = await db.query(`select buy_item('${cheapItem.id}', 'buy-1') as j`);
const invId = r.rows[0].j.inventory_item_id;
check(r.rows[0].j.wallet.coins === coinsBeforeBuy - cheapItem.price, "buy_item deducts coins");
r = await db.query(`select buy_item('${cheapItem.id}', 'buy-1') as j`);
check(r.rows[0].j.wallet.coins === coinsBeforeBuy - cheapItem.price, "buy_item idempotent");
r = await db.query(`select equip_item('${invId}', null) as j`);
check(r.rows[0].j.inventory.find((i) => i.id === invId).equipped === true, "equip_item works");
r = await db.query(`select unequip_item('${invId}') as j`);
check(r.rows[0].j.inventory.find((i) => i.id === invId).equipped === false, "unequip_item works");

r = await db.query(`select get_admin_overview() as j`);
console.log("admin overview:", JSON.stringify(r.rows[0].j).slice(0, 400));
check(r.rows[0].j.counts.active_tasks >= 21 && r.rows[0].j.pending_submissions.length === 0, "admin overview works");

r = await db.query(`select report_content('profile', '${USER_ID}', 'spam', 'test report') as j`);
check(r.rows[0].j.status === "open", "report_content creates report");

r = await db.query(`select register_push_token('fcm-test-token-123456', 'android') as j`);
check(r.rows[0].j.ok === true, "register_push_token");
let pushRow = (await db.query(`select user_id, platform from push_tokens where token='fcm-test-token-123456'`)).rows[0];
check(pushRow && pushRow.user_id === USER_ID && pushRow.platform === "android", "push token stored");
r = await db.query(`select register_push_token('fcm-test-token-123456', 'android') as j`);
check(r.rows[0].j.ok === true, "register_push_token idempotent upsert");
r = await db.query(`select unregister_push_token('fcm-test-token-123456') as j`);
pushRow = (await db.query(`select count(*)::int as c from push_tokens where token='fcm-test-token-123456'`)).rows[0];
check(r.rows[0].j.ok === true && pushRow.c === 0, "unregister_push_token removes token");

// --- Internal functions are closed to API clients ----------------------------
const exposed = (await db.query(`
  select p.proname from pg_proc p join pg_namespace n on n.oid = p.pronamespace
  where n.nspname = 'public' and (p.proname like '\\_%' or p.proname = 'handle_new_user')
    and (has_function_privilege('authenticated', p.oid, 'execute') or has_function_privilege('anon', p.oid, 'execute'))
`)).rows.map((row) => row.proname);
check(exposed.length === 0, `internal functions are not callable by clients ${exposed.join(", ")}`);

// The way PostgREST calls the database: claims as one JSON setting plus a role switch.
async function asClient(role, sub, sql) {
  await db.exec(`select set_config('request.jwt.claim.sub', '', false);`);
  await db.query(`select set_config('request.jwt.claims', $1, false)`, [JSON.stringify({ role, sub })]);
  await db.exec(`set role ${role};`);
  try {
    return { rows: (await db.query(sql)).rows };
  } catch (error) {
    return { error: String(error.message) };
  } finally {
    await db.exec(`reset role; select set_config('request.jwt.claims', '', false);`);
  }
}
let attempt = await asClient("authenticated", USER_ID, `select _add_wallet('${USER_ID}', 'crystals', 1000, 'cheat')`);
check(/permission denied/.test(attempt.error ?? ""), "user cannot credit own wallet");
attempt = await asClient("authenticated", USER_ID, `select _credit_purchase('${USER_ID}', 'crystals_50', 50, 'fake-token')`);
check(/permission denied/.test(attempt.error ?? ""), "user cannot credit a purchase");
attempt = await asClient("authenticated", USER_ID, `select get_my_context() as j`);
check(attempt.rows?.[0].j.profile.id === USER_ID, "client RPCs still work for a signed-in user");

const credit = (user, token) => asClient("service_role", undefined,
  `select _credit_purchase('${user}', 'crystals_50', 50, '${token}', 'order-1', '{}'::jsonb) as j`);
r = await credit(USER_ID, "gp-token-1");
check(r.rows?.[0].j.status === "verified" && r.rows[0].j.wallet.crystals === 50, "credit purchase credits crystals");
r = await credit(USER_ID, "gp-token-1");
check(r.rows?.[0].j.status === "already_verified" && r.rows[0].j.wallet.crystals === 50, "credit purchase idempotent");

// --- Guest mode -------------------------------------------------------------
await db.exec(`select set_config('request.jwt.claim.sub', '', false);`);
r = await db.query(`select get_guest_district('${DISTRICT_ID}') as j`);
const anonGuest = r.rows[0].j;
check(anonGuest.district.id === DISTRICT_ID && anonGuest.beast !== null, "anon guest sees district and beast");
check(anonGuest.is_guest_session === true && anonGuest.viewer_is_member === false, "anon guest flags");
check(anonGuest.guest_events.length === 2, "guest events list only guest_allowed events (2)");
check(!anonGuest.guest_events.some((e) => e.code === "weekly_competition"), "non-guest event hidden from guest profile");
const anonJson = JSON.stringify(anonGuest);
check(!anonJson.includes("aziz_01") && !anonJson.includes("aziz@example.com"), "guest profile exposes no user PII");

const GUEST_ID = "bbbbbbbb-0000-4000-8000-000000000002";
const OTHER_DISTRICT = "20000000-0000-4000-8000-000000000002";
await db.exec(`update districts set egg_threshold = 5 where id = '${OTHER_DISTRICT}';`);
await db.exec(`insert into auth.users (id, email, raw_user_meta_data) values ('${GUEST_ID}', 'guest@example.com', '{"display_name":"Гость"}'::jsonb);`);
await db.exec(`select set_config('request.jwt.claim.sub', '${GUEST_ID}', false);`);
await db.query(`select update_profile('guest_01', 'Гость', null, null) as j`);
await db.query(`select join_district('${OTHER_DISTRICT}') as j`);
r = await db.query(`select get_guest_district('${DISTRICT_ID}') as j`);
check(r.rows[0].j.viewer_is_member === false && r.rows[0].j.is_guest_session === false, "member of another district sees guest profile");
const guestEvent = r.rows[0].j.guest_events.find((e) => e.code === "spring_navruz");
check(!!guestEvent && guestEvent.guest_allowed === true && guestEvent.joined === false, "guest event flag and initial state");
r = await db.query(`select join_event('${guestEvent.id}') as j`);
check(r.rows[0].j.joined === true && r.rows[0].j.guest_allowed === true, "guest from another district joins guest event");
r = await db.query(`select get_guest_district('${DISTRICT_ID}') as j`);
const joinedGuest = r.rows[0].j.guest_events.find((e) => e.code === "spring_navruz");
check(joinedGuest.joined === true, "guest event joined state visible in guest profile");
const otherGuest = (await db.query(`select get_guest_district('${OTHER_DISTRICT}') as j`)).rows[0].j;
check(otherGuest.viewer_is_member === true, "own district still marked as member");

r = await credit(GUEST_ID, "gp-token-1");
check(/already used/.test(r.error ?? ""), "purchase token cannot be credited to another account");

// --- Places: country, region, city or district, mahalla ----------------------
const places = (await db.query(`
  select (select count(*)::int from regions) as regions,
         (select count(*)::int from cities where is_active and region_id is not null) as cities,
         (select count(*)::int from cities where is_active and region_id is null) as lost_cities,
         (select count(*)::int from districts d join cities c on c.id = d.city_id where not c.is_active) as lost_mahallas,
         (select c.id from cities c join regions r on r.id = c.region_id
           where r.slug = 'khorezm' and c.names ->> 'ru' = 'Город Ургенч') as urgench`)).rows[0];
check(places.regions === 14 && places.cities === 206, "14 regions with 206 cities and districts");
check(places.lost_cities === 0 && places.lost_mahallas === 0, "every mahalla can be reached through a region");

const asGuest = (sql) => asClient("authenticated", GUEST_ID, sql);
const addMahalla = (city, name) => asGuest(`select add_mahalla('${city}', '${name.replaceAll("'", "''")}') as j`);
r = await addMahalla(places.urgench, "  Аль-Хорезми  махалля ");
const added = r.rows?.[0].j;
check(added?.names.ru === "Аль-Хорезми махалля" && added.region_name.ru === "Хорезмская область", "resident adds a missing mahalla");
r = await addMahalla(places.urgench, "махалля аль хорезми");
check(r.rows?.[0].j.id === added.id, "the same mahalla typed differently is not added twice");
r = await addMahalla(places.urgench, "<b>1</b>");
check(/invalid mahalla name/.test(r.error ?? ""), "a mahalla needs a real name");
await db.exec(`update districts set is_active = false where id = '${added.id}'`);
r = await addMahalla(places.urgench, "Аль-Хорезми");
check(/not available/.test(r.error ?? ""), "a mahalla switched off by an administrator does not come back");
await db.exec(`update districts set is_active = true where id = '${added.id}'`);
await addMahalla(places.urgench, "Дустлик");
await addMahalla(places.urgench, "Навруз");
r = await addMahalla(places.urgench, "Гулистан");
check(/too many/.test(r.error ?? ""), "one person cannot fill the list");

r = await asGuest(`select search_districts('АЛЬ-ХОРЕЗМИ') as j`);
check(r.rows?.[0].j[0]?.city_name.ru === "Город Ургенч", "search says where a mahalla is");
r = await asGuest(`select search_districts('qoshtepa') as j`);
check(r.rows?.[0].j.some((d) => d.names.uz === "Qo‘shtepa"), "search does not need the apostrophe");
r = await asGuest(`select get_rankings('districts', 'all_time', 100, 0, null) as j`);
check(r.rows?.[0].j.total === 2, "only mahallas with residents are ranked");

// --- Unconfirmed email --------------------------------------------------------
r = await asGuest(`select check_request()`);
check(/email not confirmed/.test(r.error ?? ""), "an unconfirmed account cannot use the API");
await db.exec(`update auth.users set email_confirmed_at = now() where id = '${GUEST_ID}'`);
r = await asGuest(`select check_request()`);
check(!r.error, "a confirmed account can");
r = await asClient("anon", undefined, `select check_request()`);
check(!r.error, "guests are not affected");

// --- Words ---------------------------------------------------------------------
const oldWord = "район|tuman|district";
const words = (await db.query(`
  select 'function ' || proname as place from pg_proc
  where pronamespace = 'public'::regnamespace and prosrc ~* '(ваш|зверь)[а-я]* район|tumaningiz|your district|^район '
  union all select 'task ' || code from tasks where (title::text || description::text || coalesce(instructions::text, '')) ~* '${oldWord}'
  union all select 'event ' || code from events where (title::text || description::text) ~* '${oldWord}'
  union all select 'item ' || code from catalog_items where (name::text || description::text) ~* '${oldWord}'
  union all select 'achievement ' || code from achievements where (title::text || description::text) ~* '${oldWord}'
`)).rows;
check(words.length === 0, "what residents read says mahalla, not district " + words.map((w) => w.place).join(", "));

console.log("\nSMOKE TEST PASSED");
process.exit(0);
