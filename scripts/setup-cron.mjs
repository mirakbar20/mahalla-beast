#!/usr/bin/env node
// Re-creates the three Mahalla Beast cron jobs (pg_cron + pg_net) on a Supabase project.
//
// Usage:
//   SUPABASE_ACCESS_TOKEN="sbp_..." \
//   CRON_SECRET="<secret>" \
//   SUPABASE_REF="hzrtyicxloghxkxrsiln" \
//   node scripts/setup-cron.mjs
//
// Rotate CRON_SECRET flow:
//   1) npx supabase secrets set CRON_SECRET=<new> --project-ref <ref> --yes
//   2) CRON_SECRET=<new> SUPABASE_ACCESS_TOKEN=... node scripts/setup-cron.mjs

const token = process.env.SUPABASE_ACCESS_TOKEN;
const ref = process.env.SUPABASE_REF || "hzrtyicxloghxkxrsiln";
const secret = process.env.CRON_SECRET;

if (!token || !secret) {
  console.error("SUPABASE_ACCESS_TOKEN and CRON_SECRET environment variables are required.");
  process.exit(2);
}

const base = `https://${ref}.supabase.co/functions/v1`;
const jobs = [
  { name: "mahalla-finalize-voting", schedule: "*/10 * * * *", fn: "finalize-voting" },
  { name: "mahalla-process-events", schedule: "0 * * * *", fn: "process-events" },
  { name: "mahalla-send-push", schedule: "*/5 * * * *", fn: "send-push-notifications" },
];

const scheduleSql = jobs
  .map(
    (job) =>
      `select cron.schedule('${job.name}', '${job.schedule}', $job$ select net.http_post(url := '${base}/${job.fn}', headers := jsonb_build_object('Content-Type', 'application/json', 'x-cron-secret', '${secret}'), body := '{}'::jsonb, timeout_milliseconds := 30000) $job$);`,
  )
  .join("\n");

const query = `
create extension if not exists pg_cron with schema pg_catalog;
create extension if not exists pg_net with schema extensions;

do $$
declare
  v_id bigint;
  v_name text;
begin
  foreach v_name in array array[${jobs.map((job) => `'${job.name}'`).join(", ")}] loop
    select jobid into v_id from cron.job where jobname = v_name limit 1;
    if v_id is not null then
      perform cron.unschedule(v_id);
    end if;
  end loop;
end $$;

${scheduleSql}

select jobname, schedule, active from cron.job where jobname like 'mahalla-%' order by jobname;
`;

const response = await fetch(`https://api.supabase.com/v1/projects/${ref}/database/query`, {
  method: "POST",
  headers: {
    Authorization: `Bearer ${token}`,
    "Content-Type": "application/json",
  },
  body: JSON.stringify({ query }),
});

const text = await response.text();
console.log(`HTTP ${response.status}`);
console.log(text);
if (!response.ok || text.includes('"error"')) {
  process.exit(1);
}
