// Smerch AI server-side Groq gateway.
// Deploy with Supabase after creating a project.
// Set GROQ_API_KEY as a Supabase Function secret; never put it in the Android app.

const MODEL = "openai/gpt-oss-120b";
const MAX_MESSAGES = 20;
const MAX_TEXT_LENGTH = 16_000;

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function json(data: unknown, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return json({ error: "Method not allowed" }, 405);

  // Supabase Edge Functions verifies the caller's Supabase JWT at the gateway.
  const authorization = req.headers.get("Authorization");
  if (!authorization?.startsWith("Bearer ")) {
    return json({ error: "Sign in to Smerch AI first." }, 401);
  }

  const apiKey = Deno.env.get("GROQ_API_KEY");
  if (!apiKey) return json({ error: "AI service is not configured yet." }, 503);

  let body: { messages?: unknown; system_prompt?: unknown };
  try {
    body = await req.json();
  } catch {
    return json({ error: "Invalid JSON request." }, 400);
  }

  if (!Array.isArray(body.messages) || body.messages.length === 0) {
    return json({ error: "Add at least one chat message." }, 400);
  }
  if (body.messages.length > MAX_MESSAGES) {
    return json({ error: "Too many messages in one request." }, 400);
  }

  const messages: Array<{ role: string; content: string }> = [];
  const systemPrompt = typeof body.system_prompt === "string"
    ? body.system_prompt.slice(0, 4_000)
    : "";
  if (systemPrompt) messages.push({ role: "system", content: systemPrompt });

  for (const item of body.messages) {
    if (!item || typeof item !== "object") continue;
    const role = item.role === "assistant" ? "assistant" : item.role === "user" ? "user" : null;
    const content = typeof item.content === "string" ? item.content.trim() : "";
    if (!role || !content || content.length > MAX_TEXT_LENGTH) continue;
    messages.push({ role, content });
  }
  if (messages.length === 0 || messages[messages.length - 1].role !== "user") {
    return json({ error: "The last message must be a non-empty user message." }, 400);
  }

  try {
    const upstream = await fetch("https://api.groq.com/openai/v1/chat/completions", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "Authorization": "Bearer " + apiKey,
      },
      body: JSON.stringify({
        model: MODEL,
        messages,
        temperature: 0.7,
        max_tokens: 2048,
      }),
    });

    const result = await upstream.json().catch(() => ({}));
    if (!upstream.ok) {
      const status = upstream.status === 429 ? 429 : upstream.status >= 500 ? 503 : 502;
      return json({
        error: upstream.status === 429
          ? "Дневной или минутный лимит ИИ исчерпан. Попробуй позже."
          : "ИИ временно не смог ответить. Попробуй ещё раз.",
        provider_status: upstream.status,
      }, status);
    }

    const answer = result?.choices?.[0]?.message?.content;
    if (typeof answer !== "string" || !answer.trim()) {
      return json({ error: "ИИ вернул пустой ответ. Попробуй ещё раз." }, 502);
    }
    return json({ answer: answer.trim(), model: MODEL });
  } catch {
    return json({ error: "Не удалось связаться с сервером ИИ. Проверь интернет." }, 503);
  }
});
