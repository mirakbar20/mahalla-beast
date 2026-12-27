import { createClient } from "npm:@supabase/supabase-js@2";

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

interface EventRow {
  id: string;
  code: string;
  type: string;
  starts_at: string;
  ends_at: string;
  goal_type: string;
  goal_target: number;
  reward: { xp?: number; coins?: number } | null;
}

interface SubmissionRow {
  district_id: string;
  xp_awarded: number;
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
  if (!supabaseUrl || !serviceRoleKey) {
    return json({ error: "server_not_configured" }, 500);
  }

  const supabase = createClient(supabaseUrl, serviceRoleKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });

  const { data: events, error: eventsError } = await supabase
    .from("events")
    .select("id, code, type, starts_at, ends_at, goal_type, goal_target, reward")
    .eq("is_active", true)
    .lte("ends_at", new Date().toISOString())
    .order("ends_at", { ascending: false })
    .limit(50);

  if (eventsError) {
    console.error("process-events: failed to load events", eventsError.message);
    return json({ error: "failed_to_load_events", detail: eventsError.message }, 500);
  }

  const processed: Array<Record<string, unknown>> = [];

  for (const event of (events ?? []) as EventRow[]) {
    const { data: submissions, error: submissionsError } = await supabase
      .from("task_submissions")
      .select("district_id, xp_awarded")
      .eq("status", "approved")
      .gte("created_at", event.starts_at)
      .lt("created_at", event.ends_at);

    if (submissionsError) {
      console.error("process-events: failed to load submissions", event.code, submissionsError.message);
      processed.push({ event_id: event.id, code: event.code, ok: false, error: submissionsError.message });
      continue;
    }

    const scores = new Map<string, number>();
    for (const row of (submissions ?? []) as SubmissionRow[]) {
      scores.set(row.district_id, (scores.get(row.district_id) ?? 0) + (row.xp_awarded ?? 0));
    }

    const ranked = [...scores.entries()]
      .filter(([, score]) => score > 0)
      .sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0]))
      .slice(0, 100);

    const { count: existingCount } = await supabase
      .from("event_results")
      .select("id", { count: "exact", head: true })
      .eq("event_id", event.id);

    const rows = ranked.map(([districtId, score], index) => ({
      event_id: event.id,
      district_id: districtId,
      rank: index + 1,
      score,
    }));

    if (rows.length > 0) {
      const { error: upsertError } = await supabase
        .from("event_results")
        .upsert(rows, { onConflict: "event_id,district_id" });
      if (upsertError) {
        console.error("process-events: failed to upsert results", event.code, upsertError.message);
        processed.push({ event_id: event.id, code: event.code, ok: false, error: upsertError.message });
        continue;
      }
    }

    // Notify participants once, when the event results are first finalized.
    if ((existingCount ?? 0) === 0 && rows.length > 0) {
      const top = rows.slice(0, 3);
      const { data: participants } = await supabase
        .from("event_participants")
        .select("user_id, district_id")
        .eq("event_id", event.id);

      const rankByDistrict = new Map(rows.map((row) => [row.district_id, row.rank]));
      const notifications = (participants ?? []).map((participant: { user_id: string; district_id: string }) => {
        const rank = rankByDistrict.get(participant.district_id) ?? null;
        return {
          user_id: participant.user_id,
          kind: "event_results",
          title: {
            ru: "Итоги события",
            uz: "Tadbir natijalari",
            en: "Event results",
          },
          body: {
            ru: rank ? `Ваша махалля заняла ${rank} место.` : "Событие завершилось — загляните в раздел событий.",
            uz: rank ? `Mahallangiz ${rank}-o‘rinni egalladi.` : "Tadbir tugadi — tadbirlar bo‘limiga kiring.",
            en: rank ? `Your mahalla finished in place ${rank}.` : "The event has ended — check the events section.",
          },
          payload: {
            event_id: event.id,
            event_code: event.code,
            district_rank: rank,
            top_districts: top.map((row) => ({ district_id: row.district_id, rank: row.rank, score: row.score })),
          },
        };
      });

      if (notifications.length > 0) {
        const { error: notifyError } = await supabase
          .from("notifications")
          .insert(notifications);
        if (notifyError) {
          // Non-fatal: results are already saved. Log for observability.
          console.error("process-events: notification insert failed", event.code, notifyError.message);
        }
      }
    }

    processed.push({ event_id: event.id, code: event.code, ok: true, districts_ranked: rows.length });
  }

  return json({ processed: processed.length, results: processed, ran_at: new Date().toISOString() });
});
