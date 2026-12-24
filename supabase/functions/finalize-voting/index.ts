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

  const { data: sessions, error } = await supabase
    .from("district_voting_sessions")
    .select("id, district_id, ends_at")
    .eq("status", "active")
    .lte("ends_at", new Date().toISOString())
    .order("ends_at", { ascending: true })
    .limit(100);

  if (error) {
    console.error("finalize-voting: failed to load sessions", error.message);
    return json({ error: "failed_to_load_sessions", detail: error.message }, 500);
  }

  const results: Array<Record<string, unknown>> = [];
  for (const session of sessions ?? []) {
    const { data, error: rpcError } = await supabase.rpc("finalize_voting", {
      p_session_id: session.id,
    });
    if (rpcError) {
      console.error("finalize-voting: rpc failed", session.id, rpcError.message);
      results.push({ session_id: session.id, district_id: session.district_id, ok: false, error: rpcError.message });
    } else {
      const beast = (data as { beast?: { id?: string; species_id?: string } } | null)?.beast;
      results.push({
        session_id: session.id,
        district_id: session.district_id,
        ok: true,
        beast_id: beast?.id ?? null,
        species_id: beast?.species_id ?? null,
      });
    }
  }

  return json({
    processed: results.length,
    finalized: results.filter((r) => r.ok).length,
    failed: results.filter((r) => !r.ok).length,
    results,
    ran_at: new Date().toISOString(),
  });
});
