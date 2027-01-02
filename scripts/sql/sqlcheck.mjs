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
  "migrations/20261228000800_secret_scores.sql",
  "migrations/20261228000900_tournament.sql",
  "migrations/20261228001000_quarters_and_trophies.sql",
  "migrations/20261228001100_one_team_per_region.sql",
  "migrations/20270102000100_neighbour_countries.sql",
  "seed.sql",
];

const db = new PGlite();

try {
  await db.exec(`
    create schema if not exists auth;
    create table if not exists auth.users (
      id uuid primary key,
      email text,
      raw_user_meta_data jsonb default '{}'::jsonb,
    email_confirmed_at timestamptz, phone_confirmed_at timestamptz
    );
    create or replace function auth.uid() returns uuid
    language sql stable as $$
      select nullif(current_setting('request.jwt.claim.sub', true), '')::uuid
    $$;

    create publication supabase_realtime;
    create schema if not exists storage;
    create table if not exists storage.buckets (
      id text primary key, name text, public boolean default false,
      file_size_limit bigint, allowed_mime_types text[]
    );
    create table if not exists storage.objects (
      id uuid primary key default gen_random_uuid(),
      bucket_id text, name text, owner uuid,
      created_at timestamptz default now(),
      unique (bucket_id, name)
    );
    alter table storage.objects enable row level security;
    create or replace function storage.foldername(name text) returns text[]
    language sql immutable as $$ select string_to_array(name, '/') $$;
  `);
} catch (error) {
  console.error("MOCK SETUP FAILED:", error.message);
  process.exit(1);
}

for (const role of ["anon", "authenticated", "service_role"]) {
  try {
    await db.exec(`create role ${role} nologin;`);
  } catch (error) {
    if (!String(error.message).includes("already exists")) {
      console.warn("role skip", role, error.message);
    }
  }
}
await db.exec(`grant usage on schema public to anon, authenticated, service_role;`);

let failed = false;
for (const file of files) {
  const sql = fs.readFileSync(path.join(root, file), "utf8");
  try {
    await db.exec(sql);
    console.log("OK  ", file);
  } catch (error) {
    failed = true;
    console.error("FAIL", file);
    console.error(String(error.message).slice(0, 2000));
    break;
  }
}

if (!failed) {
  try {
    const counts = await db.query(`
      select
        (select count(*) from countries) as countries,
        (select count(*) from cities) as cities,
        (select count(*) from districts) as districts,
        (select count(*) from beast_species) as species,
        (select count(*) from tasks) as tasks,
        (select count(*) from events) as events,
        (select count(*) from catalog_items) as catalog_items,
        (select count(*) from achievements) as achievements
    `);
    console.log("SEED COUNTS", counts.rows[0]);

    const fns = await db.query(`
      select proname from pg_proc p
      join pg_namespace n on n.oid = p.pronamespace
      where n.nspname = 'public' and proname not like '\\_%'
      order by proname
    `);
    console.log("PUBLIC RPC COUNT", fns.rows.length);
    console.log(fns.rows.map((r) => r.proname).join(", "));
  } catch (error) {
    console.error("POST CHECK FAILED", error.message);
  }
}
process.exit(failed ? 1 : 0);
