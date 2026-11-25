#!/usr/bin/env node
/**
 * Fills the local UniPass stack with demo data for the thesis screenshots (chapter 4.5): passengers with a verified
 * identity, a card, a wallet with top-ups, tickets, bus and metro rides, concession applications, and a settlement run.
 * Everything goes through the real HTTP API of the running server, so ledger, balance and allocation stay consistent.
 *
 * Needs the local stack up with direct top-up on (the demo only):
 *   PAYMENT_DIRECT_TOPUP_ENABLED=true docker compose up -d server
 * Logins of the seeded staff come from the e2e helper rules: the shared staff seed password is read from the repo .env by
 * THIS process only, never printed and never written anywhere (SEED_STAFF_PASSWORD, SEED_STAFF_EMAIL_DOMAIN).
 *
 * Usage (repo root):  node .claude/skills/unipass-graduation-report/scripts/seed-report-data.mjs [--passengers 12] [--api http://localhost:8088/api/v1]
 * The accounts it makes are kh.NN@<domain> and use the shared staff seed password, never printed.
 */
import { existsSync, readFileSync, writeFileSync } from "node:fs"
import { execFileSync } from "node:child_process"
import { resolve } from "node:path"

const args = process.argv.slice(2)
const flag = (name, fallback) => (args.includes(name) ? args[args.indexOf(name) + 1] : fallback)
const API = flag("--api", "http://localhost:8088/api/v1")
const COUNT = Number(flag("--passengers", "12"))
const MAILPIT = process.env.MAILPIT_URL ?? "http://127.0.0.1:8025"

function rootEnv(key) {
  const file = resolve(".env")
  if (!existsSync(file)) return undefined
  const line = readFileSync(file, "utf8").split("\n").find((l) => l.startsWith(`${key}=`))
  return line ? line.slice(key.length + 1).trim().replace(/^['"]|['"]$/g, "") || undefined : undefined
}
const DOMAIN = process.env.PLAYWRIGHT_STAFF_DOMAIN ?? rootEnv("SEED_STAFF_EMAIL_DOMAIN") ?? "unipass.local"
const STAFF_PASSWORD = process.env.PLAYWRIGHT_STAFF_PASSWORD ?? rootEnv("SEED_STAFF_PASSWORD")
if (!STAFF_PASSWORD) throw new Error("The staff seed password is not set (SEED_STAFF_PASSWORD in .env or PLAYWRIGHT_STAFF_PASSWORD).")
// The demo passengers share the password of the staff seed, as the seeded pax01 to pax03 do. No new password is invented or written.
const DEMO_PASSWORD = STAFF_PASSWORD

/** A tiny HTTP session: cookie jar plus the CSRF header. */
class Session {
  constructor(label) {
    this.label = label
    this.cookies = new Map()
  }
  absorb(res) {
    for (const raw of res.headers.getSetCookie?.() ?? []) {
      const [pair] = raw.split(";")
      const i = pair.indexOf("=")
      this.cookies.set(pair.slice(0, i).trim(), pair.slice(i + 1).trim())
    }
  }
  header(extra = {}) {
    const jar = [...this.cookies].map(([k, v]) => `${k}=${v}`).join("; ")
    const csrf = this.cookies.get("XSRF-TOKEN")
    return { ...(jar ? { cookie: jar } : {}), ...(csrf ? { "X-XSRF-TOKEN": decodeURIComponent(csrf) } : {}), ...extra }
  }
  async call(method, path, { json, form, headers } = {}) {
    if (method !== "GET" && !this.cookies.has("XSRF-TOKEN")) {
      const r = await fetch(`${API}/auth/csrf`, { headers: this.header() })
      this.absorb(r)
    }
    const init = { method, headers: this.header(headers) }
    if (json !== undefined) {
      init.body = JSON.stringify(json)
      init.headers["content-type"] = "application/json"
    }
    if (form) init.body = form
    const res = await fetch(`${API}${path}`, init)
    this.absorb(res)
    const text = await res.text()
    let body = null
    try {
      body = text ? JSON.parse(text) : null
    } catch {
      body = text
    }
    if (!res.ok) throw new Error(`${this.label} ${method} ${path} -> ${res.status} ${typeof body === "string" ? body.slice(0, 160) : JSON.stringify(body).slice(0, 220)}`)
    return body?.data !== undefined ? body.data : body
  }
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
async function otpFor(email, after) {
  for (let i = 0; i < 40; i++) {
    const list = await fetch(`${MAILPIT}/api/v1/messages`).then((r) => r.json())
    const mine = (list.messages ?? []).filter((m) => (m.To ?? []).some((t) => (t.Address ?? "").toLowerCase() === email.toLowerCase()))
    for (const m of mine) {
      const raw = await fetch(`${MAILPIT}/api/v1/message/${m.ID}`).then((r) => r.json())
      if (Date.parse(raw.Date ?? m.Created ?? 0) + 3000 < after) continue
      const hit = `${raw.Text ?? ""} ${raw.HTML ?? ""}`.match(/\b(\d{6})\b/)
      if (hit) return hit[1]
    }
    await sleep(500)
  }
  throw new Error(`No OTP mail for ${email}`)
}

// A 1x1 PNG, used as the demo photo of an identity card or a proof document.
const PNG = Uint8Array.from(Buffer.from("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==", "base64"))
const photo = (name) => new File([PNG], name, { type: "image/png" })

async function staffSession(localPart) {
  const s = new Session(localPart)
  await s.call("POST", "/auth/login", { json: { email: `${localPart}@${DOMAIN}`, password: STAFF_PASSWORD } })
  return s
}

const log = (m) => console.log(`[seed] ${m}`)
const state = { passengers: [], notes: [] }

async function registerPassenger(n) {
  const email = `kh.${String(n).padStart(2, "0")}@${DOMAIN}`
  const FIRST = ["Nguyễn Văn An", "Trần Thị Bình", "Lê Hoàng Cường", "Phạm Thu Dung", "Hoàng Minh Đức", "Vũ Thị Hà", "Đặng Quốc Huy", "Bùi Thị Lan", "Ngô Văn Long", "Đỗ Thị Mai", "Phan Anh Nam", "Lý Thị Oanh"]
  const fullName = FIRST[(n - 1) % FIRST.length]
  const s = new Session(email)
  const sentAt = Date.now()
  const verify = async (fresh) => {
    if (!fresh) await s.call("POST", "/auth/register/resend-otp", { json: { email } })
    const code = await otpFor(email, fresh ? sentAt : Date.now() - 2000)
    await s.call("POST", "/auth/register/verify-otp", { json: { code, email, fullName } })
  }
  try {
    await s.call("POST", "/auth/register", { json: { email, fullName, password: DEMO_PASSWORD } })
    await verify(true)
  } catch (first) {
    try {
      await verify(false) // registered earlier but never verified
    } catch {
      await s.call("POST", "/auth/login", { json: { email, password: DEMO_PASSWORD } }) // already a full account
    }
  }
  return { s, email, fullName }
}

export { API, DOMAIN, Session, staffSession, registerPassenger, photo, log, state, DEMO_PASSWORD, COUNT, sleep }

const idNumberOf = (n) => `0010${String(91000000 + n * 137).padStart(8, "0")}`

function psql(sql) {
  const db = rootEnv("POSTGRES_DB") ?? "unipass"
  const user = rootEnv("POSTGRES_USER") ?? "unipass"
  return execFileSync("docker", ["exec", "-i", "unipass-postgres-1", "psql", "-U", user, "-d", db, "-tAc", sql], { encoding: "utf8" }).trim()
}

/**
 * The server asks Gemini whether the photos are a real citizen card, and a demo has none, so the identity row of a demo
 * passenger is written straight into the table, as already reviewed (APPROVED) or still waiting (PENDING).
 */
function writeIdentity(email, n, status) {
  const number = idNumberOf(n)
  const safe = email.replace(/'/g, "''")
  psql(`
    INSERT INTO tblpassengeridentity (passengerid, identitytype, idnumberhash, idnumberenc, idnumberlast4, issueddate, expirydate,
      verifiedat, verifiedmethod, verifiedby, isprimary, reviewstatus, idfullname, iddateofbirth, idplaceoforigin, createdby, updatedby)
    SELECT p.passengerid, 'CCCD', decode(md5('${number}') || md5('${number}x'), 'hex'), convert_to('${number}', 'UTF8'), '${number.slice(-4)}',
      DATE '2021-03-15', DATE '2036-03-15',
      ${status === "APPROVED" ? "NOW()" : "NULL"}, ${status === "APPROVED" ? "'EKYC_OCR'" : "NULL"}, NULL, ${status === "APPROVED" ? "TRUE" : "FALSE"}, '${status}',
      p.fullname, DATE '1990-05-20', 'Hà Nội',
      '00000000-0000-7000-8000-000000000001'::uuid, '00000000-0000-7000-8000-000000000001'::uuid
    FROM tblpassenger p WHERE lower(p.email) = lower('${safe}')
      AND NOT EXISTS (SELECT 1 FROM tblpassengeridentity i WHERE i.passengerid = p.passengerid)`)
}

async function walletOf(p) {
  const a = await p.s.call("GET", "/transit-accounts/mine")
  return a.transitAccountId ?? a.id
}

const PIN = "135790"
let seq = (Date.now() % 900000) + 1000
const uuid = () => crypto.randomUUID()
const step = async (label, fn) => {
  try {
    return await fn()
  } catch (e) {
    log(`  ! ${label}: ${String(e.message).slice(0, 170)}`)
    return null
  }
}

async function tap(staff, p, { routeId, stopId, direction }) {
  const card = await p.s.call("GET", `/fare-media/${p.cardId}/qr`)
  return staff.call("POST", "/taps", { json: { deviceId: stopId, deviceSeq: seq++, direction, qrCode: card.qrCode, routeId, stopId, routeDirection: "OUT" } })
}

async function passengerFlow(p, n, staffs) {
  const id = p.accountId
  await step("pin", () => p.s.call("POST", `/wallets/${id}/pin`, { json: { newPin: PIN } }))
  const card = await step("card", () => p.s.call("POST", "/fare-media/app-qr", { json: { transitAccountId: id } }))
  p.cardId = card?.fareMediumId ?? card?.id
  for (const amount of [300000, 200000 + (n % 4) * 100000]) {
    await step("top-up", () => p.s.call("POST", `/wallets/${id}/top-up`, { json: { amountVnd: amount, pin: PIN }, headers: { "Idempotency-Key": uuid() } }))
  }
  const product = ["MULTI_MONTH", "MULTI_WEEK", null][n % 3]
  if (product) {
    const order = await step("order", () => p.s.call("POST", "/ticket-orders", { json: { transitAccountId: id, lines: [{ productCode: product, quantity: 1 }] }, headers: { "Idempotency-Key": uuid() } }))
    const orderId = order?.ticketOrderId ?? order?.id
    if (orderId) await step("pay", () => p.s.call("POST", `/ticket-orders/${orderId}/payments`, { json: { method: "WALLET", pin: PIN }, headers: { "Idempotency-Key": uuid() } }))
  }
  if (!p.cardId) return
  const rides = 2 + (n % 3)
  for (let r = 0; r < rides; r++) {
    const metro = (n + r) % 2 === 0
    const from = metro ? 1 + ((n + r) % 6) : 21 + ((n + r) % 6)
    const to = from + 2 + ((n + r) % 4)
    const staff = metro ? staffs.metro : staffs.bus
    const routeId = metro ? 1 : 3
    await step(`tap-in ${r}`, () => tap(staff, p, { routeId, stopId: from, direction: "BOARD" }))
    await step(`tap-out ${r}`, () => tap(staff, p, { routeId, stopId: to, direction: "ALIGHT" }))
  }
}

/** Concession applications are written straight into the table for the same reason as identities: the proof photo is checked by Gemini. */
function writeEntitlement(email, n, status) {
  const codes = ["PRIORITY_STUDENT", "FREE_POOR", "FREE_DISABLED", "FREE_MERIT"]
  const code = codes[n % codes.length]
  const safe = email.replace(/'/g, "''")
  psql(`
    INSERT INTO tblpassengerentitlement (passengerentitlementid, passengerid, entitlementtypeid, approvalstatus, validfrom, validto, sourcechannel,
      issuername, issuerreference, reviewedby, reviewedat, rejectreason, matchnote, createdby, updatedby)
    SELECT gen_random_uuid(), p.passengerid, t.entitlementtypeid, '${status}', CURRENT_DATE, ${status === "APPROVED" ? "CURRENT_DATE + 365" : "NULL"}, 'APP',
      'UBND phường Demo', 'GCN-2026-${1000 + n}',
      ${status === "PENDING" ? "NULL" : "(SELECT staffid FROM tblstaff WHERE staffcode = 'FMC-005')"}, ${status === "PENDING" ? "NULL" : "NOW()"},
      ${status === "REJECTED" ? "'Ảnh giấy tờ bị mờ, vui lòng chụp lại rõ bốn góc'" : "NULL"}, 'Tên và ngày sinh khớp với căn cước',
      '00000000-0000-7000-8000-000000000001'::uuid, '00000000-0000-7000-8000-000000000001'::uuid
    FROM tblpassenger p, tblentitlementtype t
    WHERE lower(p.email) = lower('${safe}') AND t.entitlementcode = '${code}'
      AND NOT EXISTS (SELECT 1 FROM tblpassengerentitlement e WHERE e.passengerid = p.passengerid)`)
}

async function main() {
  const only = flag("--only", null)
  const staffs = { bus: await staffSession("transerco.operator-staff"), metro: await staffSession("metro.operator-staff") }
  const numbers = only ? [Number(only)] : Array.from({ length: COUNT }, (_, i) => i + 1)
  const applications = []
  for (const n of numbers) {
    const p = await registerPassenger(n)
    const pending = numbers.length > 4 && n > numbers.length - 2
    writeIdentity(p.email, n, pending ? "PENDING" : "APPROVED")
    if (!pending) psql(`UPDATE tblpassenger SET verificationlevel = 'EKYC_ID' WHERE lower(email) = lower('${p.email}')`)
    p.accountId = await step("account", () => walletOf(p))
    log(`passenger ${n}: ${p.email} (${pending ? "identity waiting" : "identity approved"})`)
    if (!pending && p.accountId) {
      await passengerFlow(p, n, staffs)
      if (n % 3 === 2 || n % 4 === 1) {
        writeEntitlement(p.email, n, ["PENDING", "PENDING", "APPROVED", "REJECTED"][applications.length % 4])
        applications.push(p.email)
      }
    }
    state.passengers.push(p)
  }
  const month = new Date().toISOString().slice(0, 7)
  const clearing = await staffSession("fmc.clearing-operator")
  await step("settlement run", () => clearing.call("POST", "/settlement-runs", { json: { periodMonth: month } }))
  const runs = await step("runs", () => clearing.call("GET", "/settlement-runs"))
  const run = (Array.isArray(runs) ? runs : runs?.items ?? [])[0]
  if (run) {
    const runId = run.settlementRunId ?? run.id
    await step("allocation job", () => clearing.call("POST", `/settlement-runs/${runId}/allocation-jobs`))
    await step("calculation", () => clearing.call("POST", `/settlement-runs/${runId}/calculations`))
  }
  log(`done: ${state.passengers.length} passengers, ${applications.filter(Boolean).length} concession applications`)
}

if (process.argv[1] && resolve(process.argv[1]) === resolve(new URL(import.meta.url).pathname)) {
  await main()
}
