import "jsr:@supabase/functions-js/edge-runtime.d.ts";

const ADMIN_LOGIN_EMAIL = "sushi-time-admin@mippqlesmzltfrnwzovp.supabase.co";
const ALLOWED_ORIGINS = new Set(["https://arturwarlord.github.io"]);
const headers = { "Content-Type": "application/json", "Cache-Control": "no-store" };

function json(body: unknown, status: number, cors: Record<string,string> = {}) {
  return new Response(JSON.stringify(body), { status, headers: { ...headers, ...cors } });
}

Deno.serve(async (req: Request) => {
  const origin = req.headers.get("origin") || "";
  if (!ALLOWED_ORIGINS.has(origin)) return json({ error: "Origin is not allowed." }, 403);
  const cors = {
    "Access-Control-Allow-Origin": origin,
    "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
    "Access-Control-Allow-Methods": "POST, OPTIONS",
    "Vary": "Origin"
  };
  if (req.method === "OPTIONS") return new Response("ok", { headers: { ...cors, "Access-Control-Max-Age": "600" } });
  if (req.method !== "POST") return json({ error: "Method not allowed." }, 405, cors);

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL");
    const apiKey = Deno.env.get("SUPABASE_PUBLISHABLE_KEY") || Deno.env.get("SUPABASE_ANON_KEY");
    if (!supabaseUrl || !apiKey) return json({ error: "Admin login is not configured." }, 503, cors);

    const raw = await req.text();
    if (raw.length > 4096) return json({ error: "Invalid request." }, 413, cors);
    const body = JSON.parse(raw);
    const login = String(body?.login || "");
    const password = String(body?.password || "");
    if (login !== "admin" || password.length < 1 || password.length > 128) {
      return json({ error: "Invalid credentials." }, 401, cors);
    }

    // Password is validated by Supabase Auth and is never stored in this function.
    const baseUrl = supabaseUrl.replace(/\/$/, "");
    const authResponse = await fetch(baseUrl + "/auth/v1/token?grant_type=password", {
      method: "POST",
      headers: { "apikey": apiKey, "Content-Type": "application/json" },
      body: JSON.stringify({ email: ADMIN_LOGIN_EMAIL, password })
    });
    if (!authResponse.ok) return json({ error: "Invalid credentials." }, 401, cors);

    const session = await authResponse.json();
    if (!session?.access_token || !session?.refresh_token || !session?.user?.id) {
      return json({ error: "Authentication failed." }, 401, cors);
    }

    // Only the dedicated, active Sushi_Time owner account receives a session.
    const membershipResponse = await fetch(
      baseUrl + "/rest/v1/admin_users?select=role,is_active&user_id=eq." + encodeURIComponent(session.user.id),
      { headers: { "apikey": apiKey, "Authorization": "Bearer " + session.access_token } }
    );
    if (!membershipResponse.ok) return json({ error: "Administrator access is not enabled." }, 403, cors);
    const rows = await membershipResponse.json();
    const membership = Array.isArray(rows) ? rows[0] : null;
    if (!membership?.is_active || membership.role !== "owner") {
      return json({ error: "Administrator access is not enabled." }, 403, cors);
    }
    return new Response(JSON.stringify(session), { status: 200, headers: { ...headers, ...cors } });
  } catch {
    return json({ error: "Invalid login request." }, 400, cors);
  }
});
