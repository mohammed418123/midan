// midan-gateway: بوابة تطبيق ميدان إلى أودو التجريبي.
// الطلب: {ticket, op, body}. التطبيق يرسل نفس الشكل لكل العمليات.
// أسرار الدالة: ODOO_URL, ODOO_DB, ODOO_API_KEY (يضيف المفتاح صاحب الحساب بنفسه).
import { createClient } from "npm:@supabase/supabase-js@2";

const db = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);
const ODOO_URL = (Deno.env.get("ODOO_URL") || "").replace(/\/$/, "");
const ODOO_DB = Deno.env.get("ODOO_DB") || "";
const ODOO_KEY = Deno.env.get("ODOO_API_KEY") || "";
const KINDS = ["receipt", "deposit", "clearance", "expense", "visit", "pending_deposit"];
const CURRENCY: Record<string, string> = { "ريال يمني": "YER", "ريال سعودي": "SAR", "دولار أمريكي": "USD", YER: "YER", SAR: "SAR", USD: "USD" };
const REASONS = ["customer_balance", "discount", "transfer", "difference", "settlement", "other"];

const answer = (data: unknown, status = 200) => Response.json(data, { status, headers: { "Cache-Control": "no-store" } });
class Fail extends Error { constructor(msg: string, public status = 400) { super(msg); } }

async function odoo<T = any>(model: string, method: string, payload: Record<string, unknown> = {}): Promise<T> {
  if (!ODOO_URL.startsWith("https://") || !ODOO_KEY) throw new Fail("unconfigured", 503);
  const headers: Record<string, string> = { Authorization: "Bearer " + ODOO_KEY, "Content-Type": "application/json; charset=utf-8" };
  if (ODOO_DB) headers["X-Odoo-Database"] = ODOO_DB;
  const r = await fetch(`${ODOO_URL}/json/2/${model}/${method}`, { method: "POST", headers, body: JSON.stringify({ context: { lang: "ar_001" }, ...payload }), redirect: "error", signal: AbortSignal.timeout(25000) });
  const text = await r.text();
  if (!r.ok) { console.error("odoo", model, method, r.status, text.slice(0, 800)); throw new Fail("odoo_error: " + text.slice(0, 300), 502); }
  return text ? JSON.parse(text) : null;
}

async function sha256(s: string) {
  const d = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(s));
  return [...new Uint8Array(d)].map(b => b.toString(16).padStart(2, "0")).join("");
}

const currencyIds = new Map<string, number>();
async function currencyId(code: string) {
  if (!currencyIds.has(code)) {
    const r = await odoo<any[]>("res.currency", "search_read", { domain: [["name", "=", code]], fields: ["id"], limit: 1, context: { active_test: false } });
    if (!r.length) throw new Fail("currency " + code);
    currencyIds.set(code, r[0].id);
  }
  return currencyIds.get(code)!;
}

type Employee = { id: number; name: string; journals: Record<string, number>; partner_domain: unknown[] | null };

// دفعة التحصيل اليومي (مسودة) لكل موظف ويوم وعملة
async function dayBatch(emp: Employee, date: string, code: string) {
  const { data } = await db.from("midan_batches").select("batch_id").eq("employee", emp.id).eq("date", date).eq("currency", code).maybeSingle();
  if (data) {
    const still = await odoo<any[]>("x_payment_bulk_receipt_wizard", "search_read", { domain: [["id", "=", data.batch_id], ["x_state", "=", "draft"]], fields: ["id"] });
    if (still.length) return data.batch_id as number;
  }
  const journal = emp.journals?.[code];
  if (!journal) throw new Fail("لا يوجد صندوق للموظف بعملة " + code);
  const [id] = await odoo<number[]>("x_payment_bulk_receipt_wizard", "create", {
    vals_list: [{ x_date: date, x_currency_id: await currencyId(code), x_journal_id: journal, x_name: `ميدان • ${emp.name} • ${date}`, x_notes: `أُنشئت من تطبيق ميدان للموظف ${emp.name}` }],
  });
  await db.from("midan_batches").upsert({ employee: emp.id, date, currency: code, batch_id: id });
  return id;
}

async function attach(model: string, resId: number, name: string, b64: string) {
  const [id] = await odoo<number[]>("ir.attachment", "create", { vals_list: [{ name, datas: b64, res_model: model, res_id: resId, mimetype: "image/jpeg" }] });
  return id;
}

async function note(model: string, resId: number, html: string) {
  const r = await odoo<any>(model, "message_post", { ids: [resId], body: html, message_type: "comment", subtype_xmlid: "mail.mt_note" });
  return Number(Array.isArray(r) ? r[0] : r);
}

function money(v: unknown) { const n = Number(String(v ?? "0")); if (!Number.isFinite(n) || n < 0) throw new Fail("amount"); return Math.round(n * 100) / 100; }
function esc(s: unknown) { return String(s ?? "").replace(/[&<>"]/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" }[c]!)); }

async function submit(emp: Employee, r: any) {
  if (!r?.uuid || !KINDS.includes(r.kind) || !/^\d{4}-\d{2}-\d{2}$/.test(r.date || "")) throw new Fail("bad record");
  const { data: seen } = await db.from("midan_entries").select("odoo_id").eq("uuid", r.uuid).maybeSingle();
  if (seen?.odoo_id) return seen.odoo_id as number;           // إرسال مكرر: نفس النتيجة
  const code = CURRENCY[r.currency] || "YER";
  const photo = typeof r.photo === "string" && r.photo.length > 100 ? r.photo.replace(/^data:[^,]+,/, "") : "";
  let odooId = 0, model = "", batch = 0;
  if (r.kind === "receipt") {
    batch = await dayBatch(emp, r.date, code);
    const pending = money(r.pending);
    const reason = REASONS.includes(r.reason) ? r.reason : (pending > 0 ? "other" : false);
    [odooId] = await odoo<number[]>("x_payment_bulk_receipt_line", "create", { vals_list: [{
      x_wizard_id: batch, x_partner_id: Number(r.partner), x_receipt_number: String(r.ref || "").slice(0, 80) || r.uuid.slice(0, 8),
      x_amount: money(r.amount), x_pending_amount: pending, x_pending_reason: pending > 0 ? reason : false,
      x_notes: String(r.note || "").slice(0, 250) || false, x_name: `ميدان ${r.uuid}`,
    }] });
    model = "x_payment_bulk_receipt_line";
  } else if (r.kind === "pending_deposit") {
    batch = await dayBatch(emp, r.date, code);
    [odooId] = await odoo<number[]>("x_pending_bulk_deposit_line", "create", { vals_list: [{
      x_receipt_wizard_id: batch, x_partner_id: Number(r.partner), x_amount: money(r.amount), x_currency_id: await currencyId(code),
      x_allocation_mode: "fifo", x_reference: String(r.ref || "").slice(0, 80) || false, x_notes: String(r.note || "").slice(0, 250) || false, x_name: `ميدان ${r.uuid}`,
    }] });
    model = "x_pending_bulk_deposit_line";
  } else if (r.kind === "clearance") {
    // صورة الإخلاء اليومي تُرفق بدفعة اليوم نفسها، فتظهر مع سندات القبض والمعلقات وتوريداتها
    batch = await dayBatch(emp, r.date, code);
    if (!photo) throw new Fail("صورة الإخلاء مطلوبة");
    odooId = await attach("x_payment_bulk_receipt_wizard", batch, `إخلاء ${emp.name} ${r.date}.jpg`, photo);
    await note("x_payment_bulk_receipt_wizard", batch, `<p><b>إخلاء يومي من ميدان</b> • ${esc(emp.name)} • ${esc(r.date)}<br/>المبلغ: ${esc(r.amount)} ${esc(code)}${r.note ? "<br/>" + esc(r.note) : ""}</p>`);
    model = "ir.attachment";
  } else {
    // الإيداع والمصروف والمتابعة: تُسجل في دفعة اليوم كملاحظة حتى يُعتمد لها نموذج خاص
    batch = await dayBatch(emp, r.date, code);
    const label: Record<string, string> = { deposit: "سند إيداع", expense: "مصروف", visit: "متابعة ميدانية" };
    odooId = await note("x_payment_bulk_receipt_wizard", batch, `<p><b>${label[r.kind]} من ميدان</b> • ${esc(emp.name)} • ${esc(r.date)}<br/>${r.customer ? "العميل: " + esc(r.customer) + "<br/>" : ""}${r.kind !== "visit" ? "المبلغ: " + esc(r.amount) + " " + esc(code) + "<br/>" : ""}${r.ref ? "الرقم: " + esc(r.ref) + "<br/>" : ""}${esc(r.note)}</p>`);
    model = "mail.message";
  }
  const payload = { ...r }; delete payload.photo;
  await db.from("midan_entries").insert({ uuid: r.uuid, employee: emp.id, kind: r.kind, date: r.date, payload, odoo_model: model, odoo_id: odooId, batch_id: batch || null });
  return odooId;
}

Deno.serve(async req => {
  if (req.method !== "POST") return answer({}, 405);
  try {
    if (Number(req.headers.get("content-length")) > 6_000_000) return answer({}, 413);
    const { ticket, op, body } = await req.json();
    if (typeof ticket !== "string" || !/^[a-f0-9]{64}$/.test(ticket)) return answer({}, 401);
    const { data: emp } = await db.from("midan_access").select("id,name,journals,partner_domain").eq("digest", await sha256(ticket)).eq("active", true).maybeSingle();
    if (!emp) return answer({ error: "invalid access" }, 401);
    if (op === "login") {
      const partners = await odoo<any[]>("res.partner", "search_read", { domain: emp.partner_domain || [["customer_rank", ">", 0], ["parent_id", "=", false]], fields: ["id", "name"], limit: 5000, order: "name" });
      return answer({ id: emp.id, name: emp.name, environment: "odoo_test", customers: partners.map(p => [p.id, p.name]) });
    }
    if (op === "check") { if (!ODOO_KEY) return answer({ ready: false, state: "unconfigured" }); await odoo("res.currency", "search_read", { domain: [["name", "=", "YER"]], fields: ["id"], limit: 1 }); return answer({ ready: true }); }
    if (op === "submit") { const id = await submit(emp as Employee, body); return answer({ uuid: body.uuid, odoo_id: id, state: "draft" }); }
    if (op === "list") {
      const { data } = await db.from("midan_entries").select("payload,odoo_model,odoo_id").eq("employee", emp.id).order("created_at", { ascending: false }).limit(300);
      return answer({ items: (data || []).map(e => ({ ...e.payload, odoo_id: e.odoo_id, attached: e.odoo_model === "ir.attachment" })) });
    }
    if (op === "legacy") return answer({ items: [] });
    if (op === "release") return answer({ code: 0 });
    return answer({}, 400);
  } catch (e) {
    const f = e instanceof Fail ? e : new Fail(String((e as Error)?.message || e), 500);
    if (f.message === "unconfigured") return answer({ ready: false, state: "unconfigured" }, 503);
    console.error(f.message);
    return answer({ error: f.message }, f.status);
  }
});
