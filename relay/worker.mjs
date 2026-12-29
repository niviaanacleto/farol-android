// Farol 0.4. Nenhuma chave de pareamento ou identidade de usuário no servidor.
function reply(body = "", status = 200) {
  return new Response(body, {status, headers: {
    "Content-Type":"text/plain; charset=utf-8", "Cache-Control":"no-store",
    "X-Content-Type-Options":"nosniff", "Content-Security-Policy":"default-src 'none'"
  }});
}
const recent = new Map();
function busy(ip) {
  const minute = Math.floor(Date.now()/60000);
  if (recent.size > 2048) recent.clear();
  let rate = recent.get(ip);
  if (!rate || rate.minute !== minute) recent.set(ip, rate = {minute, count:0});
  return ++rate.count > 160;
}
async function cleanup(db) {
  await db.prepare("DELETE FROM envelopes WHERE box IN (SELECT box FROM envelopes WHERE expires<=unixepoch() LIMIT 100)").run();
}
export default {
  async scheduled(event, env) { await cleanup(env.DB); },
  async fetch(request, env) {
    const u = new URL(request.url);
    if (u.pathname === "/" && request.method === "GET") return reply("Farol 0.4 | Conexao privada | v1");
    if (u.pathname !== "/v1" || u.search || request.method !== "POST" ||
        request.headers.has("Origin") || !request.headers.get("Content-Type")?.startsWith("text/plain")) return reply("",404);
    const size = Number(request.headers.get("Content-Length"));
    if (!size || size > 18050) return reply("",413);
    if (busy(request.headers.get("CF-Connecting-IP"))) return reply("",429);
    try {
      const body = await request.text();
      if (body.length !== size || !/^[A-Za-z0-9_-]{43}\n(?:[A-Za-z0-9_-]{40,18000})?$/.test(body)) return reply("",400);
      const hash = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(body.slice(0,43)));
      const box = btoa(String.fromCharCode(...new Uint8Array(hash)));
      const db = env.DB;
      const payload = body.slice(44);
      if (payload) {
        await cleanup(db);
        await db.prepare("INSERT INTO envelopes(box,payload,expires) VALUES(?,?,unixepoch()+40) ON CONFLICT(box) DO UPDATE SET payload=excluded.payload, expires=excluded.expires").bind(box,payload).run();
        return reply("ok");
      }
      const row = await db.prepare("DELETE FROM envelopes WHERE box=? RETURNING payload,expires>unixepoch() AS valid").bind(box).first();
      return reply(row?.valid ? row.payload : "");
    } catch { return reply("",503); }
  }
};
