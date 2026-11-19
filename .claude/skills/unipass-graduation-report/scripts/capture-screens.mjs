#!/usr/bin/env node
/**
 * Takes the screen images of chapter 4.5 from the running UniPass web app and saves them in the repo
 * (docs/report/screens/*.png). The human then copies each PNG into the Google Doc by hand.
 *
 * Needs (all local): the stack up (bash scripts/unipass.sh start), the web app running (cd frontend; npm run dev, port 3000),
 * Google Chrome installed (the script uses it, nothing is downloaded), and one seeded demo login per role in the ENVIRONMENT.
 * The logins are never written in a file, never printed and never passed on the command line:
 *
 *   role "public"     no login (login and register pages)
 *   role "passenger"  SHOT_PASSENGER_EMAIL, SHOT_PASSENGER_PASSWORD   (a demo passenger with a wallet)
 *   role "gate"       SHOT_GATE_EMAIL, SHOT_GATE_PASSWORD             (staff with the gate permission)
 *   role "review"     SHOT_REVIEW_EMAIL, SHOT_REVIEW_PASSWORD         (staff who review identity, entitlements and statistics)
 *   role "clearing"   SHOT_CLEARING_EMAIL, SHOT_CLEARING_PASSWORD     (staff who run and approve settlement)
 *
 * A role with no variables set is skipped and named at the end. Base address: PLAYWRIGHT_BASE_URL (default http://localhost:3000).
 *
 * Usage, from the repo root (type it with "! " in front inside Claude Code, so the login stays in your shell):
 *   SHOT_PASSENGER_EMAIL=... SHOT_PASSENGER_PASSWORD=... node .claude/skills/unipass-graduation-report/scripts/capture-screens.mjs docs/report/screens/manifest.json
 *   ... --only ui-03-vi          take one screen
 *   ... --role passenger         take the screens of one role
 *
 * Manifest entry: { "id", "role", "route", "title" (the caption of the figure), "out", "steps": [...], "fullPage": false }
 * Steps: { "click": "text=..." } | { "fill": { "selector": "...", "value": "..." } } | { "waitFor": "css or text selector" } | { "wait": ms }
 * A step marked "optional": true is skipped when its element is missing. A failed screen is reported and the run goes on.
 * Output: one PNG per entry (1366 x 768, language vi-VN) and docs/report/screens/capture-log.md (id, time, SHA-256 prefix).
 */
import { createHash } from "node:crypto"
import { appendFileSync, existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs"
import { createRequire } from "node:module"
import { dirname, resolve } from "node:path"

const argv = process.argv.slice(2)
const manifestPath = argv.find((a) => !a.startsWith("--") && argv[argv.indexOf(a) - 1] !== "--only" && argv[argv.indexOf(a) - 1] !== "--role")
if (!manifestPath) {
  console.error("Usage: capture-screens.mjs <manifest.json> [--only <id>] [--role <role>]")
  process.exit(2)
}
const flag = (name) => (argv.includes(name) ? argv[argv.indexOf(name) + 1] : null)
const only = flag("--only")
const onlyRole = flag("--role")
const base = process.env.PLAYWRIGHT_BASE_URL ?? "http://localhost:3000"
const requireFrontend = createRequire(resolve("frontend/package.json"))
const { chromium } = requireFrontend("@playwright/test")

const shots = JSON.parse(readFileSync(manifestPath, "utf8")).filter((s) => (!only || s.id === only) && (!onlyRole || s.role === onlyRole))
const roles = [...new Set(shots.map((s) => s.role))]
const credentials = (role) => {
  if (role === "public") return { none: true }
  const key = role.toUpperCase()
  const email = process.env[`SHOT_${key}_EMAIL`] ?? (role === "passenger" ? process.env.SHOT_EMAIL : undefined)
  const password = process.env[`SHOT_${key}_PASSWORD`] ?? (role === "passenger" ? process.env.SHOT_PASSWORD : undefined)
  return email && password ? { email, password } : null
}

const logPath = resolve("docs/report/screens/capture-log.md")
mkdirSync(dirname(logPath), { recursive: true })
if (!existsSync(logPath)) writeFileSync(logPath, "# Screen capture log\n\n| id | role | route | time | sha256 |\n|---|---|---|---|---|\n")

const browser = await chromium.launch({ channel: "chrome", headless: true })
let failed = 0
const skipped = []
for (const role of roles) {
  const cred = credentials(role)
  if (!cred) {
    skipped.push(role)
    continue
  }
  const context = await browser.newContext({ viewport: { width: 1366, height: 768 }, locale: "vi-VN" })
  const page = await context.newPage()
  if (!cred.none) {
    await page.goto(`${base}/login`, { waitUntil: "networkidle" })
    await page.locator('input[type="email"], input[name="email"], input[id*="email" i], input[id*="login" i]').first().fill(cred.email)
    await page.locator('input[type="password"]').first().fill(cred.password)
    await page.locator('button[type="submit"]').first().click()
    try {
      await page.waitForURL((u) => !u.pathname.startsWith("/login"), { timeout: 20000 })
    } catch {
      console.error(`FAIL login of role ${role}: still on the login page. Check the login in the environment.`)
      failed += shots.filter((s) => s.role === role).length
      await context.close()
      continue
    }
  }
  for (const s of shots.filter((x) => x.role === role)) {
    try {
      await page.goto(`${base}${s.route}`, { waitUntil: "networkidle" })
      for (const step of s.steps ?? []) {
        try {
          if (step.click) await page.locator(step.click).first().click({ timeout: 8000 })
          else if (step.fill) await page.locator(step.fill.selector).first().fill(step.fill.value)
          else if (step.waitFor) await page.locator(step.waitFor).first().waitFor({ timeout: 10000 })
          else if (step.wait) await page.waitForTimeout(step.wait)
        } catch (error) {
          if (!step.optional) throw error
        }
      }
      await page.waitForTimeout(600)
      const out = resolve(s.out)
      mkdirSync(dirname(out), { recursive: true })
      await page.screenshot({ path: out, fullPage: Boolean(s.fullPage) })
      const sha = createHash("sha256").update(readFileSync(out)).digest("hex").slice(0, 12)
      appendFileSync(logPath, `| ${s.id} | ${s.role} | ${s.route} | ${new Date().toISOString().slice(0, 16)} | \`${sha}\` |\n`)
      console.log(`OK   ${s.id} -> ${s.out}`)
    } catch (error) {
      failed++
      console.error(`FAIL ${s.id}: ${String(error.message).split("\n")[0]}`)
    }
  }
  await context.close()
}
await browser.close()
if (skipped.length) console.log(`Skipped roles with no login in the environment: ${skipped.join(", ")}`)
process.exit(failed ? 1 : 0)
