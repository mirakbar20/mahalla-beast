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
  "migrations/20261228000200_leagues.sql",
  "migrations/20261228000300_announcements.sql",
  "migrations/20261228000400_admin_tools.sql",
  "migrations/20261228000500_live_updates.sql",
  "migrations/20261228000600_aura_items.sql",
  "migrations/20261228000700_one_beast_per_district.sql",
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

  create publication supabase_realtime;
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
const DISTRICT_ID = "11000000-0000-4000-8000-000000000001";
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
const OTHER_DISTRICT = "11000000-0000-4000-8000-000000000002";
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

// --- Places: country, region, city or district ---------------------------------
const oneEach = `select count(*)::int as n from cities c where c.is_active
  and (select count(*) from districts d where d.city_id = c.id and d.is_active and d.names = c.names) <> 1`;
const places = (await db.query(`
  select (select count(*)::int from regions) as regions,
         (select count(*)::int from cities where is_active and region_id is not null) as cities,
         (select count(*)::int from cities where is_active and region_id is null) as lost_cities,
         (select count(*)::int from districts where is_active) as beasts,
         (select c.id from cities c join regions r on r.id = c.region_id
           where r.slug = 'khorezm' and c.names ->> 'ru' = 'Ургенч') as urgench`)).rows[0];
check(places.regions === 14 && places.cities === 178 && places.lost_cities === 0, "14 regions with 178 cities and districts");
check(places.beasts === 178 && (await db.query(oneEach)).rows[0].n === 0, "one beast in every city and district");

const asGuest = (sql) => asClient("authenticated", GUEST_ID, sql);
r = await asGuest(`select add_mahalla('${places.urgench}', 'Аль-Хорезми')`);
check(/does not exist/.test(r.error ?? ""), "nobody adds mahallas any more");
r = await asClient("authenticated", USER_ID, `select get_admin_overview() as j`);
check(r.rows?.[0].j.counts.districts === 178, "the dashboard counts districts, not old mahallas");

r = await asGuest(`select search_districts('УРГЕНЧ') as j`);
const found = r.rows?.[0].j ?? [];
check(found.length === 1 && found[0].names.ru === "Ургенч" && found[0].region_name.ru === "Хорезмская область" && found[0].city_name === null, "one Urgench, and the search says where it is");
r = await db.query(`select count(*)::int as n from cities a join cities b on a.region_id = b.region_id and a.id < b.id and a.is_active and b.is_active
  where split_part(a.names ->> 'uz', ' tumani', 1) = split_part(b.names ->> 'uz', ' tumani', 1)`);
check(r.rows[0].n === 0, "no two places of a region share a name");
r = await asGuest(`select search_districts('хорезм') as j`);
check(r.rows?.[0].j.length === 11 && r.rows[0].j.every((d) => d.region_name.ru === "Хорезмская область"), "search by region shows all its places");
r = await asGuest(`select search_districts('qoshtepa') as j`);
check(r.rows?.[0].j.some((d) => /^Qo‘shtepa/.test(d.names.uz)), "search does not need the apostrophe");
r = await asGuest(`select get_rankings('districts', 'all_time', 100, 0, null) as j`);
check(r.rows?.[0].j.total === 2, "only districts with residents are ranked");
check(r.rows[0].j.entries.every((e) => /Ташкент|Самарканд/.test(e.subtitle)), "a district is ranked with its region: " + r.rows[0].j.entries.map((e) => e.subtitle).join());

// --- Rankings by activity and tasks, leagues -----------------------------------
await db.exec(`select set_config('request.jwt.claim.sub', '${USER_ID}', false);`);
r = await db.query(`select get_rankings('users', 'weekly', 100, 0, '${DISTRICT_ID}', 'tasks') as j`);
check(r.rows[0].j.metric === "tasks" && r.rows[0].j.my_entry.score === 4, "ranking by tasks counts the approved ones");
r = await db.query(`select get_rankings('users', 'all_time', 100, 0, '${DISTRICT_ID}', 'activity') as j`);
check(r.rows[0].j.my_entry.score === 1, "ranking by activity counts days");
r = await db.query(`select get_rankings('districts', 'all_time', 100, 0, null, 'tasks') as j`);
check(r.rows[0].j.entries[0].id === DISTRICT_ID && r.rows[0].j.entries[0].score === 4, "a district ranking by tasks");
r = await db.query(`select get_rankings(p_scope => 'districts', p_period => 'weekly', p_limit => 50, p_offset => 0) as j`);
check(r.rows[0].j.metric === "xp", "an older app still gets the ranking by experience");

r = await db.query(`select get_league() as j`);
const league = r.rows[0].j;
check(league.league === 1 && league.my_league === 1 && league.my_entry.id === DISTRICT_ID, "everyone starts in the first league");
check(league.total === 2 && league.entries.every((e) => e.zone !== "up"), "two districts are too few to move up");
check(league.last_week === null, "no results before the first week is over");

// Ten more districts played last week; the calendar is moved by pretending that the last closed week is two weeks ago.
await db.exec(`
  insert into districts (id, city_id, slug, names, total_xp)
  select gen_random_uuid(), (select city_id from districts where id = '${DISTRICT_ID}'), 'league-' || i, jsonb_build_object('ru', 'Лига ' || i), 10 from generate_series(1, 10) i;
  insert into district_daily_stats (district_id, stat_date, xp_gained)
  select id, date_trunc('week', now() at time zone 'utc')::date - 5, 100 * substr(slug, 8)::int from districts where slug like 'league-%';
  insert into district_daily_stats (district_id, stat_date, xp_gained)
  values ('${DISTRICT_ID}', date_trunc('week', now() at time zone 'utc')::date - 7, 5000)
  on conflict (district_id, stat_date) do update set xp_gained = 5000;
  update league_weeks set week_start = week_start - 7;
`);
r = await db.query(`select get_league() as j`);
const next = r.rows[0].j;
check(next.league === 2 && next.last_week.outcome === "up" && next.last_week.place === 1 && next.last_week.participants === 12, "the best of the week moves up: " + JSON.stringify(next.last_week));
r = await db.query(`select count(*)::int as n from district_leagues where league = 2`);
check(r.rows[0].n === 2, "a fifth of twelve is two");
r = await db.query(`select body ->> 'ru' as t from notifications where kind = 'league_result' and user_id = '${USER_ID}'`);
check(r.rows.length === 1 && /Серебряная/.test(r.rows[0].t), "residents hear about the new league");
await db.query(`select get_league() as j`);
r = await db.query(`select (select count(*)::int from league_weeks) as weeks, (select count(*)::int from notifications where kind = 'league_result' and user_id = '${USER_ID}') as told`);
check(r.rows[0].weeks === 2 && r.rows[0].told === 1, "a week is closed once");

// Seven sit in the second league; the last of them did nothing.
await db.exec(`
  insert into district_leagues (district_id, league) select id, 2 from districts where slug in ('league-1','league-2','league-3','league-4','league-5')
  on conflict (district_id) do update set league = 2;
  delete from league_weeks where week_start = date_trunc('week', now() at time zone 'utc')::date - 7;
`);
await db.query(`select get_league() as j`);
r = await db.query(`select d.slug, r.outcome, r.participants from league_results r join districts d on d.id = r.district_id where r.league = 2 order by r.place`);
check(r.rows.length === 7 && r.rows[0].outcome === "up" && r.rows[6].outcome === "down" && r.rows.filter((x) => x.outcome !== "stay").length === 2, "one goes up and one goes down of seven");
r = await db.query(`select get_league(5) as j`);
check(r.rows[0].j.league === 5 && r.rows[0].j.total === 0, "other leagues can be looked at");
r = await asGuest(`select * from district_leagues`);
check(/permission denied/.test(r.error ?? ""), "league tables are closed to clients");
r = await asGuest(`select _close_league_weeks()`);
check(/permission denied/.test(r.error ?? ""), "clients cannot close a week themselves");
await db.exec(`delete from league_weeks; delete from district_leagues; delete from notifications where kind = 'league_result'; delete from districts where slug like 'league-%'`);

// --- Announcements --------------------------------------------------------------
const NOON = "2030-05-06T07:00:00Z"; // 12:00 in Tashkent
const announce = async (at) => (await db.query(`select _announce_news('${at}') as j`)).rows[0].j;
await db.exec(`update events set ends_at = '2031-01-01', announced_at = now(); update tasks set ends_at = null, announced_at = now()`);
let news = await announce(NOON);
check(news.tasks === 0 && news.events === 0 && news.notifications === 0, "old tasks and events are not news");
await db.exec(`update tasks set announced_at = null where id in (select id from tasks where scope = 'daily' and is_active order by code limit 3)`);
await db.exec(`update events set announced_at = null, starts_at = '2030-05-01' where code = 'weekly_competition'`);
await db.exec(`update user_settings set notifications = notifications || '{"tasks": false}' where user_id = '${GUEST_ID}'`);
news = await announce("2030-05-06T20:00:00Z");
check(news.notifications === 0, "nobody is woken up at one in the morning");
news = await announce(NOON);
check(news.tasks === 3 && news.events === 1 && news.notifications === 3, "three tasks in one message, one event: " + JSON.stringify(news));
r = await db.query(`select user_id, body ->> 'ru' as t from notifications where kind = 'task_new'`);
check(r.rows.length === 1 && r.rows[0].user_id === USER_ID && / и ещё 2$/.test(r.rows[0].t), "who switched tasks off is not told about them");
news = await announce(NOON);
check(news.notifications === 0, "the same news is not told twice");
r = await asGuest(`select _announce_news()`);
check(/permission denied/.test(r.error ?? ""), "clients cannot send announcements");

// --- Live updates ---------------------------------------------------------------
r = await db.query(`select tablename from pg_publication_tables where pubname = 'supabase_realtime' order by 1`);
check(r.rows.map((t) => t.tablename).join() === "beasts,district_eggs", "the app hears about the beast and the egg, and nothing else");

// --- Admin tools ----------------------------------------------------------------
const asAdmin = (sql) => asClient("authenticated", USER_ID, sql);
r = await asAdmin(`select admin_upsert_achievement(p_code => 'three_tasks', p_title => '{"ru":"Три дела"}', p_condition => '{"type":"tasks","value":1}') as j`);
check(r.rows?.[0].j.code === "three_tasks", "an achievement is added: " + (r.error ?? ""));
r = await asAdmin(`select admin_upsert_achievement(p_code => 'broken', p_title => '{"ru":"?"}', p_condition => '{"type":"moon"}')`);
check(/achievements_condition_check/.test(r.error ?? ""), "an achievement that can never be reached is refused");
await db.exec(`select _check_district_achievements(d.id) from districts d where exists (select 1 from district_daily_stats s where s.district_id = d.id and s.approved_tasks > 0)`);
r = await db.query(`select count(*)::int as n from district_achievements da join achievements a on a.id = da.achievement_id where a.code = 'three_tasks'`);
check(r.rows[0].n >= 1, "a new achievement is unlocked by its own condition");

const gift = (await db.query(`select id from catalog_items where id not in (select item_id from user_inventory where user_id = '${GUEST_ID}') order by code limit 1`)).rows[0].id;
const gifted = (await db.query(`select id from tasks order by code limit 1`)).rows[0].id;
r = await asGuest(`select admin_set_task_gifts('${gifted}', array['${gift}']::uuid[])`);
check(/forbidden/.test(r.error ?? ""), "residents cannot set gifts");
r = await asAdmin(`select admin_set_task_gifts('${gifted}', array['${gift}','${gift}']::uuid[]) as j`);
check(r.rows?.[0].j.items.length === 1, "one gift is one gift: " + (r.error ?? ""));
r = await asAdmin(`select admin_set_task_gifts('${gifted}', array['${gifted}']::uuid[])`);
check(/item not found/.test(r.error ?? ""), "a gift has to be a thing from the shop");
const giftDistrict = (await db.query(`select id from districts order by created_at limit 1`)).rows[0].id;
r = await db.query(`insert into task_submissions (user_id, district_id, task_id) values ('${GUEST_ID}', '${giftDistrict}', '${gifted}') returning id`);
await db.query(`select _apply_task_rewards('${r.rows[0].id}')`);
r = await db.query(`select (select count(*)::int from user_inventory where user_id = '${GUEST_ID}' and item_id = '${gift}' and source = 'task_reward') as had,
  (select count(*)::int from notifications where user_id = '${GUEST_ID}' and kind = 'gift') as told`);
check(r.rows[0].had === 1 && r.rows[0].told === 1, "the gift is in the inventory and the resident is told");
await asAdmin(`select admin_set_task_gifts('${gifted}', '{}')`);

await db.exec(`delete from task_submissions where user_id = '${GUEST_ID}'; delete from moderation_reports`);
r = await asAdmin(`select admin_suspicious_activity() as j`);
check(r.rows?.[0].j.every((p) => p.user_id !== GUEST_ID), "a quiet resident is not suspicious " + (r.error ?? ""));
await db.exec(`insert into task_submissions (user_id, district_id, task_id, status, created_at)
  select '${GUEST_ID}', '${giftDistrict}', '${gifted}', case when n > 3 then 'rejected' else 'approved' end, now() - n * interval '10 seconds' from generate_series(1, 6) n`);
r = await asAdmin(`select admin_suspicious_activity() as j`);
const suspect = r.rows?.[0].j.find((p) => p.user_id === GUEST_ID);
check(suspect?.signals.map((s) => `${s.code} ${s.amount}`).join() === "burst 2,rejected 3", "a burst and refused proofs are seen: " + JSON.stringify(suspect ?? r.error));
r = await asGuest(`select admin_suspicious_activity()`);
check(/forbidden/.test(r.error ?? ""), "residents do not see the list");

// --- Unconfirmed email --------------------------------------------------------
r = await asGuest(`select check_request()`);
check(/email not confirmed/.test(r.error ?? ""), "an unconfirmed account cannot use the API");
await db.exec(`update auth.users set email_confirmed_at = now() where id = '${GUEST_ID}'`);
r = await asGuest(`select check_request()`);
check(!r.error, "a confirmed account can");
r = await asClient("anon", undefined, `select check_request()`);
check(!r.error, "guests are not affected");

// --- Mahallas become one district ------------------------------------------------
// Two mahallas of Urgench with people in them, as on a server that has lived with mahallas for a while.
const migration = fs.readFileSync(path.join(root, "migrations/20261228000700_one_beast_per_district.sql"), "utf8");
const [BIG, SMALL] = ["cccccccc-0000-4000-8000-000000000001", "cccccccc-0000-4000-8000-000000000002"];
await db.exec(`
  update districts set is_active = false where city_id = '${places.urgench}';
  insert into districts (id, city_id, slug, names, total_xp, egg_threshold) values
    ('${BIG}', '${places.urgench}', 'big', '{"ru":"Аль-Хорезми"}', 250, 20), ('${SMALL}', '${places.urgench}', 'small', '{"ru":"Дустлик"}', 40, 20);
  update district_members set district_id = '${SMALL}' where user_id = '${GUEST_ID}' and left_at is null;
  update profiles set district_id = '${SMALL}' where id = '${GUEST_ID}';
  insert into auth.users (id, email) values ('dddddddd-0000-4000-8000-000000000001', 'd1@example.com'), ('eeeeeeee-0000-4000-8000-000000000002', 'd2@example.com');
  insert into district_members (user_id, district_id) values ('dddddddd-0000-4000-8000-000000000001', '${BIG}'), ('eeeeeeee-0000-4000-8000-000000000002', '${BIG}');
`);
const urgench = () => db.query(`select d.id, d.names ->> 'ru' as name, d.total_xp, d.is_active,
  (select count(*)::int from district_members m where m.district_id = d.id and m.left_at is null) as members
  from districts d where d.city_id = '${places.urgench}' order by d.is_active desc, d.slug`);
// The pair of Urgench is still apart there, and one of the mahallas is in the villages around the city.
const around = (await db.query(`select id from cities where names ->> 'ru' = 'Ургенчский район'`)).rows[0].id;
await db.exec(`update cities set is_active = true where id = '${around}';
  update cities set names = '{"ru":"Город Ургенч","uz":"Urganch shahri","en":"Urgench City"}' where id = '${places.urgench}';
  update districts set city_id = '${around}' where id = '${SMALL}';
  update profiles set city_id = '${around}' where id = '${GUEST_ID}';`);
await db.exec(migration);
const merged = (await urgench()).rows;
check(merged[0].id === BIG && merged[0].name === "Ургенч" && merged[0].total_xp === 290 && merged[0].members === 3, "the liveliest mahalla becomes the city: " + JSON.stringify(merged[0]));
check(merged.length > 2 && merged.slice(1).every((d) => !d.is_active && d.members === 0), "the others are switched off, not deleted");
r = await db.query(`select district_id, city_id from profiles where id = '${GUEST_ID}'`);
check(r.rows[0].district_id === BIG && r.rows[0].city_id === places.urgench, "a resident moves with the profile");
await db.exec(migration);
check(JSON.stringify((await urgench()).rows) === JSON.stringify(merged), "a second run changes nothing");

// --- Words ---------------------------------------------------------------------
const oldWord = "махалл|mahalla";
const words = (await db.query(`
  select 'function ' || proname as place from pg_proc
  where pronamespace = 'public'::regnamespace and prosrc ~* '(ваш|зверь)[а-я]* махалл|махалля [а-я]|mahallangiz|(your|the) mahalla|mahalla (umumiy|ligada)'
  union all select 'species ' || code from beast_species where to_jsonb(beast_species)::text ~* '${oldWord}'
  union all select 'task ' || code from tasks where (title::text || description::text || coalesce(instructions::text, '')) ~* '${oldWord}'
  union all select 'event ' || code from events where (title::text || description::text) ~* '${oldWord}'
  union all select 'item ' || code from catalog_items where (name::text || description::text) ~* '${oldWord}'
  union all select 'achievement ' || code from achievements where (title::text || description::text) ~* '${oldWord}'
`)).rows;
check(words.length === 0, "what residents read says district, not mahalla " + words.map((w) => w.place).join(", "));

console.log("\nSMOKE TEST PASSED");
process.exit(0);
