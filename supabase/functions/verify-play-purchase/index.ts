import { createClient } from "npm:@supabase/supabase-js@2";
import { SignJWT, importPKCS8 } from "npm:jose@5";
import { type GooglePurchase, settlePurchase } from "./settlement.ts";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

const DEFAULT_PACKS: Record<string, number> = {
  crystals_50: 50,
  crystals_120: 120,
  crystals_300: 300,
  crystals_700: 700,
};

function loadPackMap(): Record<string, number> {
  const raw = Deno.env.get("CRYSTAL_PACK_MAP");
  if (!raw) return DEFAULT_PACKS;
  try {
    const parsed = JSON.parse(raw);
    if (parsed && typeof parsed === "object") return parsed as Record<string, number>;
  } catch (error) {
    console.error("verify-play-purchase: invalid CRYSTAL_PACK_MAP", error);
  }
  return DEFAULT_PACKS;
}

const ANDROID_PUBLISHER_SCOPE = "https://www.googleapis.com/auth/androidpublisher";

async function getGoogleAccessToken(serviceAccountEmail: string, privateKey: string): Promise<string> {
  const normalizedKey = privateKey.replace(/\\n/g, "\n");
  const key = await importPKCS8(normalizedKey, "RS256");
  const now = Math.floor(Date.now() / 1000);
  const assertion = await new SignJWT({ scope: ANDROID_PUBLISHER_SCOPE })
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
    throw new Error(`google_oauth_failed: ${payload.error_description ?? payload.error ?? response.status}`);
  }
  return payload.access_token as string;
}

class PurchaseError extends Error {
  constructor(readonly code: string, readonly httpStatus: number, readonly extra: Record<string, unknown> = {}) {
    super(code);
  }
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return json({ error: "method_not_allowed" }, 405);

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  const packageName = Deno.env.get("GOOGLE_PLAY_PACKAGE_NAME");
  const serviceAccountEmail = Deno.env.get("GOOGLE_SERVICE_ACCOUNT_EMAIL");
  const privateKey = Deno.env.get("GOOGLE_PRIVATE_KEY");

  if (!supabaseUrl || !serviceRoleKey) {
    return json({ error: "server_not_configured" }, 500);
  }

  const authHeader = req.headers.get("Authorization") ?? "";
  const token = authHeader.startsWith("Bearer ") ? authHeader.slice(7) : "";
  if (!token) return json({ error: "unauthorized" }, 401);

  const admin = createClient(supabaseUrl, serviceRoleKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });

  const { data: userData, error: userError } = await admin.auth.getUser(token);
  if (userError || !userData?.user) return json({ error: "unauthorized" }, 401);
  const userId = userData.user.id;

  let body: { product_id?: string; purchase_token?: string };
  try {
    body = await req.json();
  } catch {
    return json({ error: "invalid_json" }, 400);
  }

  const productId = (body.product_id ?? "").trim();
  const purchaseToken = (body.purchase_token ?? "").trim();
  if (!productId || !purchaseToken) {
    return json({ error: "product_id_and_purchase_token_required" }, 400);
  }

  const packs = loadPackMap();
  const crystals = Number(packs[productId] ?? 0);
  if (!Number.isFinite(crystals) || crystals <= 0) {
    return json({ error: "unknown_product" }, 400);
  }

  if (!packageName || !serviceAccountEmail || !privateKey) {
    return json({ error: "google_play_not_configured" }, 500);
  }

  let accessToken: string;
  try {
    accessToken = await getGoogleAccessToken(serviceAccountEmail, privateKey);
  } catch (error) {
    console.error("verify-play-purchase: google auth failed", error);
    return json({ error: "google_auth_failed" }, 502);
  }

  const encodedPackage = encodeURIComponent(packageName);
  const encodedProduct = encodeURIComponent(productId);
  const encodedToken = encodeURIComponent(purchaseToken);
  const purchaseUrl =
    `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodedPackage}` +
    `/purchases/products/${encodedProduct}/tokens/${encodedToken}`;

  const lookup = async (): Promise<GooglePurchase> => {
    const response = await fetch(purchaseUrl, { headers: { Authorization: `Bearer ${accessToken}` } });
    const payload = await response.json();
    if (!response.ok) {
      console.error("verify-play-purchase: google purchase lookup failed", response.status, payload);
      throw new PurchaseError("purchase_lookup_failed", 502, { status: response.status });
    }
    return payload as GooglePurchase;
  };

  const credit = async (purchase: GooglePurchase) => {
    const { data, error } = await admin.rpc("_credit_purchase", {
      p_user_id: userId,
      p_product_id: productId,
      p_crystals: crystals,
      p_purchase_token: purchaseToken,
      p_order_id: purchase.orderId ?? null,
      p_raw: { purchase },
    });
    if (error) {
      console.error("verify-play-purchase: credit failed", purchase.orderId, error.message);
      if (error.message.includes("purchase token already used")) {
        throw new PurchaseError("purchase_token_already_used", 409);
      }
      throw new PurchaseError("credit_failed", 500);
    }
    return data as { status: string; wallet: unknown };
  };

  const consume = async () => {
    const response = await fetch(`${purchaseUrl}:consume`, {
      method: "POST",
      headers: { Authorization: `Bearer ${accessToken}`, "Content-Type": "application/json" },
      body: "{}",
    });
    if (!response.ok && response.status !== 409) {
      throw new Error(`consume failed: ${response.status} ${await response.text()}`);
    }
  };

  try {
    const result = await settlePurchase({ lookup, credit, consume });
    if (!result.completed) {
      return json({ error: "purchase_not_completed", purchase_state: result.purchaseState }, 402);
    }
    return json({ status: result.status, product_id: productId, crystals, wallet: result.wallet });
  } catch (error) {
    if (error instanceof PurchaseError) return json({ error: error.code, ...error.extra }, error.httpStatus);
    console.error("verify-play-purchase: unexpected failure", error);
    return json({ error: "purchase_lookup_failed" }, 502);
  }
});
