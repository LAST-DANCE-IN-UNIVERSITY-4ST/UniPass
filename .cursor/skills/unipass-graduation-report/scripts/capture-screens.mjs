#!/usr/bin/env node
/**
 * Takes the screen images a scenario table needs, from the running UniPass web app, with the
 * browser library already locked in frontend/ and the Google Chrome already installed on the
 * machine (channel "chrome": nothing is downloaded). NOT RUN YET: written from the frontend
 * routes and its browser config; selectors are role and text based and must be checked on the
 * first run.
 *
 * Needs (all local): the stack up (bash scripts/unipass.sh start), the web app on
 * PLAYWRIGHT_BASE_URL (default http://localhost:3001, the value in frontend/playwright.config.ts),
 * and a seeded demo account whose login is given in the environment, never on the command line
 * and never printed: SHOT_EMAIL, SHOT_PASSWORD.
 *
 * Usage (repo root, after the human has approved a browser run for the task):
 *   node .cursor/skills/unipass-graduation-report/scripts/capture-screens.mjs docs/report/screens/manifest.json [--only <id>]
 *
 * Manifest: [{ "id": "the-01-danh-sach-the", "route": "/card", "title": "Màn hình Thẻ của tôi",
 *              "steps": [{ "click": "text=Hiện mã QR" }, { "waitFor": "canvas, img" }],
 *              "out": "docs/report/screens/the-01.png" }]
 * Output: one PNG per entry (1280 x 800, locale vi-VN) and docs/report/screens/capture-log.md
 * (id, route, time, SHA-256 prefix of the PNG). A failed step stops that screen and says which
 * one. The PNG is inserted into the Doc by the human at the line "Hình x.y. Màn hình ...".
 */
import { createHash } from "node:crypto"
import { appendFileSync, existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs"
import { dirname, resolve } from "node:path"
import { createRequire } from "node:module"

const manifestPath = process.argv[2]
if (!manifestPath) {
  console.error("Usage: capture-screens.mjs <manifest.json> [--only <id>]")
  process.exit(2)
}
const only = process.argv.includes("--only") ? process.argv[process.argv.indexOf("--only") + 1] : null
const email = process.env.SHOT_EMAIL
const password = process.env.SHOT_PASSWORD
if (!email || !password) {
  console.error("Set SHOT_EMAIL and SHOT_PASSWORD (a seeded demo passenger) in the environment. They are never printed.")
  process.exit(2)
}
const base = process.env.PLAYWRIGHT_BASE_URL ?? "http://localhost:3001"
const requireFrontend = createRequire(resolve("frontend/package.json"))
const { chromium } = requireFrontend("@playwright/test")

const shots = JSON.parse(readFileSync(manifestPath, "utf8")).filter((s) => !only || s.id === only)
const browser = await chromium.launch({ channel: "chrome", headless: true })
const context = await browser.newContext({ viewport: { width: 1280, height: 800 }, locale: "vi-VN" })
const page = await context.newPage()

await page.goto(`${base}/login`)
await page.locator('input[type="email"], input[name="email"]').first().fill(email)
await page.locator('input[type="password"]').first().fill(password)
await page.locator('button[type="submit"]').first().click()
await page.waitForURL((u) => !u.pathname.startsWith("/login"), { timeout: 15000 })

const logPath = resolve("docs/report/screens/capture-log.md")
mkdirSync(dirname(logPath), { recursive: true })
if (!existsSync(logPath)) writeFileSync(logPath, "# Screen capture log\n\n| id | route | time | sha256 |\n|---|---|---|---|\n")
let failed = 0
for (const s of shots) {
  try {
    await page.goto(`${base}${s.route}`, { waitUntil: "networkidle" })
    for (const step of s.steps ?? []) {
      if (step.click) await page.locator(step.click).first().click()
      else if (step.fill) await page.locator(step.fill.selector).first().fill(step.fill.value)
      else if (step.waitFor) await page.locator(step.waitFor).first().waitFor({ timeout: 10000 })
      else if (step.wait) await page.waitForTimeout(step.wait)
    }
    const out = resolve(s.out)
    mkdirSync(dirname(out), { recursive: true })
    await page.screenshot({ path: out })
    const sha = createHash("sha256").update(readFileSync(out)).digest("hex").slice(0, 12)
    appendFileSync(logPath, `| ${s.id} | ${s.route} | ${new Date().toISOString().slice(0, 16)} | \`${sha}\` |\n`)
    console.log(`OK   ${s.id} -> ${s.out}`)
  } catch (e) {
    failed++
    console.error(`FAIL ${s.id}: ${String(e.message).split("\n")[0]}`)
  }
}
await browser.close()
process.exit(failed ? 1 : 0)
