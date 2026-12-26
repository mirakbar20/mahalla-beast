#!/usr/bin/env node
// Live acceptance test for a deployed Mahalla Beast Supabase project.
//
// Usage:
//   SUPABASE_URL="https://<ref>.supabase.co" \
//   SUPABASE_SERVICE_ROLE_KEY="<service-role-key>" \
//   SUPABASE_ANON_KEY="<anon-key>" \
//   node scripts/live-acceptance.mjs
//
// The script creates two temporary users and one temporary district, runs the
// full core flow through public RPCs, then removes the temporary data.

const SUPABASE_URL = (process.env.SUPABASE_URL || "").replace(/\/+$/, "");
const SERVICE_KEY = process.env.SUPABASE_SERVICE_ROLE_KEY || "";
const ANON_KEY = process.env.SUPABASE_ANON_KEY || SERVICE_KEY;

if (!/^https?:\/\//.test(SUPABASE_URL) || !SERVICE_KEY) {
  console.error("Set SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY environment variables.");
  process.exit(2);
}

const stamp = Date.now().toString(36);
const password = `Accept-${stamp}!A1`;
let passed = 0;

function check(condition, label) {
  if (!condition) throw new Error(`ASSERT FAILED: ${label}`);
  passed += 1;
  console.log("ok  ", label);
}

async function request(path, { method = "GET", key = SERVICE_KEY, token, body, headers = {} } = {}) {
  const response = await fetch(`${SUPABASE_URL}${path}`, {
    method,
    headers: {
      apikey: key,
      Authorization: `Bearer ${token || key}`,
      "Content-Type": "application/json",
      ...headers,
    },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = text;
    }
  }
  return { status: response.status, ok: response.ok, data };
}

async function rpc(fn, params, token, key = SERVICE_KEY) {
  const result = await request(`/rest/v1/rpc/${fn}`, {
    method: "POST",
    token,
    key,
    body: params ?? {},
  });
  if (!result.ok) {
    throw new Error(`RPC ${fn} failed (${result.status}): ${JSON.stringify(result.data)}`);
  }
  return result.data;
}

async function createUser(email, displayName) {
  const result = await request("/auth/v1/admin/users", {
    method: "POST",
    body: { email, password, email_confirm: true, user_metadata: { display_name: displayName } },
  });
  if (!result.ok || !result.data?.id) {
    throw new Error(`create user failed (${result.status}): ${JSON.stringify(result.data)}`);
  }
  return result.data.id;
}

async function signIn(email) {
  const result = await request("/auth/v1/token?grant_type=password", {
    method: "POST",
    key: ANON_KEY,
    body: { email, password },
  });
  if (!result.ok || !result.data?.access_token) {
    throw new Error(`sign in failed (${result.status}): ${JSON.stringify(result.data)}`);
  }
  return result.data.access_token;
}

async function selectRows(table, query, key = SERVICE_KEY) {
  const result = await request(`/rest/v1/${table}?${query}`, { key });
  if (!result.ok) throw new Error(`select ${table} failed: ${JSON.stringify(result.data)}`);
  return Array.isArray(result.data) ? result.data : [];
}

const cleanup = {
  userIds: [],
  districtId: null,
};

async function cleanupAll() {
  for (const userId of cleanup.userIds) {
    // Remove audit/admin references first — they block profile deletion via FK.
    await request(`/rest/v1/audit_logs?admin_id=eq.${userId}`, {
      method: "DELETE",
      headers: { Prefer: "return=minimal" },
    }).catch(() => undefined);
    await request(`/rest/v1/moderation_actions?moderator_id=eq.${userId}`, {
      method: "DELETE",
      headers: { Prefer: "return=minimal" },
    }).catch(() => undefined);
    await request(`/rest/v1/task_submissions?reviewed_by=eq.${userId}`, {
      method: "PATCH",
      headers: { Prefer: "return=minimal" },
      body: { reviewed_by: null },
    }).catch(() => undefined);
    await request(`/rest/v1/moderation_reports?resolved_by=eq.${userId}`, {
      method: "PATCH",
      headers: { Prefer: "return=minimal" },
      body: { resolved_by: null },
    }).catch(() => undefined);
    await request(`/auth/v1/admin/users/${userId}`, { method: "DELETE" }).catch(() => undefined);
  }
  if (cleanup.districtId) {
    await request(`/rest/v1/districts?id=eq.${cleanup.districtId}`, {
      method: "DELETE",
      headers: { Prefer: "return=minimal" },
    }).catch(() => undefined);
  }
}

try {
  console.log(`Mahalla Beast live acceptance @ ${SUPABASE_URL} (${stamp})`);

  const adminEmail = `accept-admin-${stamp}@example.com`;
  const memberEmail = `accept-member-${stamp}@example.com`;
  const adminId = await createUser(adminEmail, "Accept Admin");
  cleanup.userIds.push(adminId);
  const memberId = await createUser(memberEmail, "Accept Member");
  cleanup.userIds.push(memberId);

  const adminToken = await signIn(adminEmail);
  const memberToken = await signIn(memberEmail);

  // Service-role bootstrap: promote the first test user to admin.
  const promote = await request(`/rest/v1/profiles?id=eq.${adminId}`, {
    method: "PATCH",
    headers: { Prefer: "return=representation" },
    body: { role: "admin" },
  });
  check(promote.ok && promote.data?.[0]?.role === "admin", "admin role assigned via service role");

  let ctx = await rpc("get_my_context", {}, adminToken);
  check(ctx.profile.id === adminId && ctx.is_admin === true, "signup trigger + get_my_context (admin)");
  check(ctx.onboarded === false && ctx.district === null, "fresh admin is not onboarded yet");

  const admUsername = `adm_${stamp}`.slice(0, 20);
  const memUsername = `mem_${stamp}`.slice(0, 20);
  await rpc("update_profile", { p_username: admUsername, p_display_name: "Accept Admin" }, adminToken);
  await rpc("update_profile", { p_username: memUsername, p_display_name: "Accept Member" }, memberToken);

  const cities = await selectRows("cities", "select=id&is_active=eq.true&limit=1");
  if (cities.length === 0) throw new Error("No cities found — run supabase/seed.sql first");
  const cityId = cities[0].id;

  const district = await rpc(
    "admin_upsert_district",
    {
      p_city_id: cityId,
      p_slug: `accept-${stamp}`,
      p_names: { ru: `Тестовый район ${stamp}`, uz: `Test tuman ${stamp}`, en: `Test district ${stamp}` },
      p_description: { ru: "Автотест", uz: "Avtotest", en: "Automated acceptance" },
      p_egg_threshold: 2,
      p_is_active: true,
    },
    adminToken,
  );
  cleanup.districtId = district.id;
  check(district.slug === `accept-${stamp}` && district.egg_threshold === 2, "admin_upsert_district");

  await rpc("join_district", { p_district_id: district.id }, adminToken);
  const join = await rpc("join_district", { p_district_id: district.id }, memberToken);
  check(join.egg.progress === 2, "two members fill the egg");
  check(join.voting?.session?.status === "active", "voting session starts automatically");

  const species = await selectRows("beast_species", "select=id&is_active=eq.true&order=code&limit=1");
  if (species.length === 0) throw new Error("No species found — run supabase/seed.sql first");
  const vote = await rpc("cast_vote", { p_session_id: join.voting.session.id, p_species_id: species[0].id }, adminToken);
  check(vote.my_vote_species_id === species[0].id, "cast_vote stores the vote");

  const hatched = await rpc("finalize_voting", { p_session_id: join.voting.session.id }, adminToken);
  check(Boolean(hatched.beast?.id), "finalize_voting hatches the beast");
  check(Boolean(hatched.beast?.dna), "beast DNA is generated");
  check(hatched.recent_diary.length >= 1, "hatch diary entry created");
  const beastId = hatched.beast.id;

  const interact = await rpc("interact_with_beast", { p_beast_id: beastId, p_action: "pet" }, memberToken);
  check(["pet", "cheer", "wake"].includes(interact.reaction), "interact_with_beast");

  const dashboard = await rpc("get_home_dashboard", { p_district_id: district.id }, adminToken);
  check(dashboard.beast?.id === beastId && dashboard.members_count === 2, "get_home_dashboard");

  const feed = await rpc("get_tasks_feed", { p_district_id: district.id }, memberToken);
  const autoTask = (feed.tasks ?? []).find((task) => task.verification_type === "auto" && task.scope === "daily");
  check(Boolean(autoTask), "tasks feed contains a daily auto task");
  const idemKey = `accept-${stamp}-task`;
  const submitted = await rpc("submit_task", { p_task_id: autoTask.id, p_idempotency_key: idemKey }, memberToken);
  check(submitted.auto_approved === true && submitted.xp_awarded > 0, "submit_task auto-approves and rewards");
  const replay = await rpc("submit_task", { p_task_id: autoTask.id, p_idempotency_key: idemKey }, memberToken);
  check(replay.submission.id === submitted.submission.id && replay.xp_awarded === submitted.xp_awarded, "submit_task is idempotent");

  const stats = await rpc("get_profile_stats", {}, memberToken);
  check(stats.tasks_completed >= 1 && stats.total_xp >= submitted.xp_awarded, "get_profile_stats reflects rewards");

  const rankings = await rpc("get_rankings", { p_scope: "districts", p_period: "weekly", p_limit: 50, p_offset: 0, p_district_id: null }, memberToken);
  check((rankings.entries ?? []).some((entry) => entry.id === district.id), "get_rankings includes the district");

  const guest = await rpc("get_guest_district", { p_district_id: district.id }, ANON_KEY, ANON_KEY);
  check(guest.district?.id === district.id && guest.beast?.id === beastId, "get_guest_district works with anon key");
  check(!JSON.stringify(guest).includes(memUsername) && !JSON.stringify(guest).includes(memberEmail), "guest profile exposes no user PII");

  const pushToken = `accept-push-${stamp}-token`;
  const registered = await rpc("register_push_token", { p_token: pushToken, p_platform: "android" }, memberToken);
  check(registered.ok === true, "register_push_token");
  const unregistered = await rpc("unregister_push_token", { p_token: pushToken }, memberToken);
  check(unregistered.ok === true, "unregister_push_token");

  const selfCredit = await request("/rest/v1/rpc/_add_wallet", {
    method: "POST",
    token: memberToken,
    key: ANON_KEY,
    body: { p_user: memberId, p_currency: "crystals", p_amount: 1, p_reason: "acceptance" },
  });
  check(selfCredit.status === 403, "internal functions are closed to signed-in users");

  const overview = await rpc("get_admin_overview", {}, adminToken);
  check(overview.counts.profiles >= 2 && overview.counts.districts >= 1, "get_admin_overview");

  console.log(`\nLIVE ACCEPTANCE PASSED (${passed} checks)`);
} catch (error) {
  console.error("\nLIVE ACCEPTANCE FAILED:", error.message);
  process.exitCode = 1;
} finally {
  await cleanupAll();
}
