import { createClient } from "npm:@supabase/supabase-js@2";
import { SignJWT, importPKCS8 } from "npm:jose@5";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-cron-secret",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
};

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

type Localized = { ru?: string; uz?: string; en?: string } | null;

function pickLocalized(value: Localized, language: string): string {
  if (!value) return "";
  const lang = language === "uz" || language === "en" ? language : "ru";
  return value[lang] || value.ru || value.en || value.uz || "";
}

const FCM_SCOPE = "https://www.googleapis.com/auth/firebase.messaging";

async function getFcmAccessToken(serviceAccountEmail: string, privateKey: string): Promise<string> {
  const normalizedKey = privateKey.replace(/\\n/g, "\n");
  const key = await importPKCS8(normalizedKey, "RS256");
  const now = Math.floor(Date.now() / 1000);
  const assertion = await new SignJWT({ scope: FCM_SCOPE })
    .setProtectedHeader({ alg: "RS256", typ: "JWT" })
    .setIssuer(serviceAccountEmail)
    .setAudience("https://oauth2.googleapis.com/token")
    .setIssuedAt(now)
    .setExpirationTime(now + 3600)
    .sign(key);

  const response = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion,
    }),
  });
  const payload = await response.json();
  if (!response.ok || typeof payload.access_token !== "string") {
    throw new Error(`fcm_oauth_failed: ${payload.error_description ?? payload.error ?? response.status}`);
  }
  return payload.access_token as string;
}

interface NotificationRow {
  id: string;
  user_id: string;
  kind: string;
  title: Localized;
  body: Localized;
  payload: Record<string, unknown> | null;
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "GET" && req.method !== "POST") return json({ error: "method_not_allowed" }, 405);

  const cronSecret = Deno.env.get("CRON_SECRET");
  if (cronSecret && req.headers.get("x-cron-secret") !== cronSecret) {
    return json({ error: "unauthorized" }, 401);
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  const projectId = Deno.env.get("FCM_PROJECT_ID");
  const serviceAccountEmail = Deno.env.get("FCM_SERVICE_ACCOUNT_EMAIL") ?? Deno.env.get("GOOGLE_SERVICE_ACCOUNT_EMAIL");
  const privateKey = Deno.env.get("FCM_PRIVATE_KEY") ?? Deno.env.get("GOOGLE_PRIVATE_KEY");

  if (!supabaseUrl || !serviceRoleKey) {
    return json({ error: "server_not_configured" }, 500);
  }
  if (!projectId || !serviceAccountEmail || !privateKey) {
    return json({ error: "fcm_not_configured" }, 500);
  }

  const admin = createClient(supabaseUrl, serviceRoleKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });

  const { data: pending, error: pendingError } = await admin
    .from("notifications")
    .select("id, user_id, kind, title, body, payload")
    .is("push_sent_at", null)
    .order("created_at", { ascending: true })
    .limit(100);

  if (pendingError) {
    console.error("send-push-notifications: failed to load queue", pendingError.message);
    return json({ error: "failed_to_load_notifications", detail: pendingError.message }, 500);
  }

  const rows = (pending ?? []) as NotificationRow[];
  if (rows.length === 0) {
    return json({ processed: 0, marked: 0, sent: 0, failed: 0, ran_at: new Date().toISOString() });
  }

  const userIds = [...new Set(rows.map((row) => row.user_id))];

  const [{ data: tokens }, { data: settings }] = await Promise.all([
    admin.from("push_tokens").select("user_id, token").in("user_id", userIds),
    admin.from("user_settings").select("user_id, language, notifications").in("user_id", userIds),
  ]);

  const tokensByUser = new Map<string, string[]>();
  for (const row of tokens ?? []) {
    const list = tokensByUser.get(row.user_id) ?? [];
    list.push(row.token);
    tokensByUser.set(row.user_id, list);
  }
  const languageByUser = new Map<string, string>();
  const notificationsByUser = new Map<string, Record<string, boolean>>();
  for (const row of settings ?? []) {
    languageByUser.set(row.user_id, row.language ?? "ru");
    if (row.notifications && typeof row.notifications === "object") {
      notificationsByUser.set(row.user_id, row.notifications as Record<string, boolean>);
    }
  }

  const isKindAllowed = (kind: string, prefs: Record<string, boolean> | undefined): boolean => {
    if (!prefs) return true;
    if (prefs.enabled === false) return false;
    if (kind.startsWith("event")) return prefs.events !== false;
    if (kind.startsWith("submission") || kind === "task" || kind.startsWith("task_")) return prefs.tasks !== false;
    return prefs.district !== false;
  };

  let accessToken: string;
  try {
    accessToken = await getFcmAccessToken(serviceAccountEmail, privateKey);
  } catch (error) {
    console.error("send-push-notifications: fcm auth failed", error);
    return json({ error: "fcm_auth_failed" }, 502);
  }

  const sendUrl = `https://fcm.googleapis.com/v1/projects/${encodeURIComponent(projectId)}/messages:send`;
  let sent = 0;
  let failed = 0;
  const invalidTokens = new Set<string>();
  const completedIds: string[] = [];

  for (const row of rows) {
    const prefs = notificationsByUser.get(row.user_id);
    if (!isKindAllowed(row.kind, prefs)) {
      // User disabled this notification category: mark processed without sending.
      completedIds.push(row.id);
      continue;
    }

    const language = languageByUser.get(row.user_id) ?? "ru";
    const title = pickLocalized(row.title, language) || "Mahalla Beast";
    const body = pickLocalized(row.body, language);
    const userTokens = tokensByUser.get(row.user_id) ?? [];
    const data: Record<string, string> = { kind: row.kind };
    if (row.payload && typeof row.payload === "object") {
      for (const [key, value] of Object.entries(row.payload)) {
        if (value !== null && value !== undefined) data[key] = String(value);
      }
    }

    let allOk = true;
    for (const token of userTokens) {
      const message = {
        message: {
          token,
          notification: { title, body },
          data,
          android: {
            priority: "HIGH",
            notification: {
              channel_id: row.kind.startsWith("task") ? "tasks" : "district_events",
            },
          },
        },
      };
      const response = await fetch(sendUrl, {
        method: "POST",
        headers: {
          Authorization: `Bearer ${accessToken}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify(message),
      });
      if (response.ok) {
        sent++;
      } else {
        failed++;
        allOk = false;
        const errorBody = await response.text();
        console.error("send-push-notifications: fcm send failed", response.status, errorBody.slice(0, 300));
        if (response.status === 404 || errorBody.includes("UNREGISTERED") || errorBody.includes("INVALID_ARGUMENT")) {
          invalidTokens.add(token);
        }
      }
    }

    // Items with no tokens are marked done; transient send failures stay queued for the next cron run.
    if (allOk) completedIds.push(row.id);
  }

  if (invalidTokens.size > 0) {
    await admin.from("push_tokens").delete().in("token", [...invalidTokens]);
  }

  if (completedIds.length > 0) {
    const { error: markError } = await admin
      .from("notifications")
      .update({ push_sent_at: new Date().toISOString() })
      .in("id", completedIds);
    if (markError) {
      console.error("send-push-notifications: failed to mark queue", markError.message);
      return json({ error: "failed_to_mark_notifications", detail: markError.message }, 500);
    }
  }

  return json({
    processed: rows.length,
    marked: completedIds.length,
    sent,
    failed,
    invalid_tokens_removed: invalidTokens.size,
    ran_at: new Date().toISOString(),
  });
});
