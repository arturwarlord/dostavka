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

Deno.serve(async (req: Request) => {
  const cors = originConfig(req);
  if (!cors) return new Response(JSON.stringify({ error: "Origin is not allowed." }), { status: 403, headers: jsonHeaders });
  if (req.method === "OPTIONS") return new Response("ok", { headers: { ...cors, "Access-Control-Max-Age": "600" } });
  if (req.method !== "POST") return new Response(JSON.stringify({ error: "Method not allowed." }), { status: 405, headers: { ...jsonHeaders, ...cors } });

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL");
    const apiKey = Deno.env.get("SUPABASE_PUBLISHABLE_KEY") || Deno.env.get("SUPABASE_ANON_KEY");
    const adminEmail = Deno.env.get("ADMIN_LOGIN_EMAIL");
    if (!supabaseUrl || !apiKey || !adminEmail) {
      return new Response(JSON.stringify({ error: "Admin login is not configured." }), { status: 503, headers: { ...jsonHeaders, ...cors } });
    }

    const raw = await req.text();
    if (raw.length > 4096) return new Response(JSON.stringify({ error: "Invalid request." }), { status: 413, headers: { ...jsonHeaders, ...cors } });
    const body = JSON.parse(raw);
    const login = String(body?.login || "");
    const password = String(body?.password || "");
    if (login !== "admin" || password.length < 1 || password.length > 128) {
      return new Response(JSON.stringify({ error: "Invalid credentials." }), { status: 401, headers: { ...jsonHeaders, ...cors } });
    }

    // The password is never persisted here. Supabase Auth validates it and applies
    // the project's configured authentication protections and rate limits.
    const authResponse = await fetch(supabaseUrl.replace(/\/$/, "") + "/auth/v1/token?grant_type=password", {
      method: "POST",
      headers: { "apikey": apiKey, "Content-Type": "application/json" },
      body: JSON.stringify({ email: adminEmail, password })
    });
    if (!authResponse.ok) {
      // Do not reveal whether the alias, email, or password was the failing part.
      return new Response(JSON.stringify({ error: "Invalid credentials." }), { status: 401, headers: { ...jsonHeaders, ...cors } });
    }
    const session = await authResponse.json();
    if (!session?.access_token || !session?.refresh_token) {
      return new Response(JSON.stringify({ error: "Authentication failed." }), { status: 401, headers: { ...jsonHeaders, ...cors } });
    }
    return new Response(JSON.stringify(session), { status: 200, headers: { ...jsonHeaders, ...cors } });
  } catch {
    return new Response(JSON.stringify({ error: "Invalid login request." }), { status: 400, headers: { ...jsonHeaders, ...cors } });
  }
});
