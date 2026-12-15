import "jsr:@supabase/functions-js/edge-runtime.d.ts";

const jsonHeaders = { "Content-Type": "application/json", "Cache-Control": "no-store" };

function originConfig(req: Request) {
  const origin = req.headers.get("origin") || "";
  const allowed = (Deno.env.get("ADMIN_ALLOWED_ORIGINS") || "")
    .split(",").map((x) => x.trim()).filter(Boolean);
  if (!origin || allowed.length === 0 || !allowed.includes(origin)) return null;
  return {
    "Access-Control-Allow-Origin": origin,
    "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
    "Access-Control-Allow-Methods": "POST, OPTIONS",
    "Vary": "Origin"
  };
}

function reply(body: unknown, status: number, cors: Record<string, string>) {
  return new Response(JSON.stringify(body), { status, headers: { ...jsonHeaders, ...cors } });
}

Deno.serve(async (req: Request) => {
  const cors = originConfig(req);
  if (!cors) return new Response(JSON.stringify({ error: "Origin is not allowed." }), { status: 403, headers: jsonHeaders });
  if (req.method === "OPTIONS") return new Response("ok", { headers: { ...cors, "Access-Control-Max-Age": "600" } });
  if (req.method !== "POST") return reply({ error: "Method not allowed." }, 405, cors);

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL");
    const apiKey = Deno.env.get("SUPABASE_PUBLISHABLE_KEY") || Deno.env.get("SUPABASE_ANON_KEY");
    const adminEmail = Deno.env.get("ADMIN_LOGIN_EMAIL");
    if (!supabaseUrl || !apiKey || !adminEmail) {
      return reply({ error: "Admin login is not configured." }, 503, cors);
    }

    const raw = await req.text();
    if (raw.length > 4096) return reply({ error: "Invalid request." }, 413, cors);
    const body = JSON.parse(raw);
    const login = String(body?.login || "");
    const password = String(body?.password || "");
    if (login !== "admin" || password.length < 1 || password.length > 128) {
      return reply({ error: "Invalid credentials." }, 401, cors);
    }

    // Password is never persisted. Supabase Auth validates it over HTTPS.
    const baseUrl = supabaseUrl.replace(/\/$/, "");
    const authResponse = await fetch(baseUrl + "/auth/v1/token?grant_type=password", {
      method: "POST",
      headers: { "apikey": apiKey, "Content-Type": "application/json" },
      body: JSON.stringify({ email: adminEmail, password })
    });
    if (!authResponse.ok) return reply({ error: "Invalid credentials." }, 401, cors);

    const session = await authResponse.json();
    if (!session?.access_token || !session?.refresh_token || !session?.user?.id) {
      return reply({ error: "Authentication failed." }, 401, cors);
    }

    // Do not return an Auth session to a non-admin account, even if its password is valid.
    const membershipResponse = await fetch(
      baseUrl + "/rest/v1/admin_users?select=role,is_active&user_id=eq." + encodeURIComponent(session.user.id),
      { headers: { "apikey": apiKey, "Authorization": "Bearer " + session.access_token } }
    );
    if (!membershipResponse.ok) return reply({ error: "Administrator access is not enabled." }, 403, cors);
    const rows = await membershipResponse.json();
    const membership = Array.isArray(rows) ? rows[0] : null;
    if (!membership?.is_active || !["owner", "manager", "operator"].includes(membership.role)) {
      return reply({ error: "Administrator access is not enabled." }, 403, cors);
    }

    return new Response(JSON.stringify(session), {
      status: 200,
      headers: { ...jsonHeaders, ...cors }
    });
  } catch {
    return reply({ error: "Invalid login request." }, 400, cors);
  }
});
