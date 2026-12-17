import { mkdirSync, readFileSync, writeFileSync } from "node:fs"
import path from "node:path"
import { test, type Page } from "@playwright/test"
import { login } from "./helpers/authUi"
import { staffCredentials } from "./helpers/rootEnv"

/**
 * Takes the screens of the thesis chapter 4.5 listed in docs/report/screens/screens.json, on top of the demo data written by
 * .claude/skills/unipass-graduation-report/scripts/seed-report-data.mjs. A long page is photographed part by part (one image
 * per viewport-high slice, at most MAX_PARTS), never as one tall picture. Images go to docs/report/screens/_raw and the list
 * of what was taken to _raw/captured.json; finalize-screens.mjs then numbers them and writes the Doc text.
 * Logins come from the e2e helpers, never from this file. Tooling for the report, not a product test.
 */
type Step = { click?: string; fill?: { selector: string; value: string }; waitFor?: string; wait?: number; optional?: boolean }
type Screen = { id: string; role: string; route: string; name: string; sentence: string; steps?: Step[] }

const ROOT = path.resolve(__dirname, "../..")
const RAW = path.join(ROOT, "docs/report/screens/_raw")
const screens: Screen[] = JSON.parse(readFileSync(path.join(ROOT, "docs/report/screens/screens.json"), "utf8"))
const only = process.env.SHOT_ONLY
const MAX_PARTS = 3
const VIEW = { width: 1366, height: 768 }

// The Google Chrome already installed on the machine: nothing is downloaded.
test.use({ channel: "chrome" })

const credentialsOf = (role: string): { email: string; password: string } | null => {
  switch (role) {
    case "passenger":
      return staffCredentials("kh.09")
    case "gate":
      return staffCredentials("transerco.operator-staff")
    case "review":
      return staffCredentials("fmc.support-agent")
    case "clearing":
      return staffCredentials("fmc.clearing-operator")
    default:
      return null
  }
}

async function runStep(page: Page, step: Step) {
  try {
    if (step.click) await page.locator(step.click).first().click({ timeout: 8000 })
    else if (step.fill) await page.locator(step.fill.selector).first().fill(step.fill.value)
    else if (step.waitFor) await page.locator(step.waitFor).first().waitFor({ timeout: 10_000 })
    else if (step.wait) await page.waitForTimeout(step.wait)
  } catch (error) {
    if (!step.optional) throw error
  }
}

/** The element that scrolls: the document, or the tallest scrollable block when the layout scrolls inside a container. */
async function scrollInfo(page: Page) {
  return page.evaluate(() => {
    const doc = document.scrollingElement as HTMLElement
    let best: HTMLElement = doc
    let bestExtra = doc.scrollHeight - doc.clientHeight
    for (const el of Array.from(document.querySelectorAll<HTMLElement>("main, div, section"))) {
      const style = getComputedStyle(el)
      if (!/(auto|scroll)/.test(style.overflowY)) continue
      const extra = el.scrollHeight - el.clientHeight
      if (extra > bestExtra + 40) {
        best = el
        bestExtra = extra
      }
    }
    best.setAttribute("data-shot-scroller", "1")
    return { extra: Math.max(0, bestExtra), client: best.clientHeight }
  })
}

type Captured = { id: string; name: string; sentence: string; role: string; files: string[] }
const captured: Captured[] = []

for (const role of ["public", "passenger", "gate", "review", "clearing"]) {
  const list = screens.filter((s) => s.role === role && (!only || s.id === only))
  if (!list.length) continue
  test(`screens of role ${role}`, async ({ browser }) => {
    test.setTimeout(420_000)
    mkdirSync(RAW, { recursive: true })
    const context = await browser.newContext({ viewport: VIEW, locale: "vi-VN" })
    const page = await context.newPage()
    const credentials = credentialsOf(role)
    if (credentials) await login(page, credentials.email, credentials.password)
    for (const screen of list) {
      try {
        await page.goto(screen.route, { waitUntil: "networkidle" })
        for (const step of screen.steps ?? []) await runStep(page, step)
        await page.addStyleTag({ content: "nextjs-portal, [data-nextjs-toast], [data-nextjs-dev-tools-button] { display: none !important }" })
        await page.waitForTimeout(500)
        const { extra, client } = await scrollInfo(page)
        const parts = Math.min(MAX_PARTS, Math.max(1, Math.ceil(extra / (client - 120)) + (extra > 60 ? 1 : 0)))
        const files: string[] = []
        for (let i = 0; i < parts; i++) {
          const y = parts === 1 ? 0 : Math.round((extra * i) / (parts - 1))
          await page.evaluate((top) => {
            const target = document.querySelector<HTMLElement>("[data-shot-scroller]") ?? (document.scrollingElement as HTMLElement)
            target.scrollTo(0, top)
          }, y)
          await page.waitForTimeout(500)
          const file = `${screen.id}-p${i + 1}.png`
          await page.screenshot({ path: path.join(RAW, file) })
          files.push(file)
        }
        captured.push({ id: screen.id, name: screen.name, sentence: screen.sentence, role, files })
        console.log(`OK   ${screen.id} (${parts} part${parts > 1 ? "s" : ""}, scroll ${extra}px)`)
      } catch (error) {
        console.log(`FAIL ${screen.id}: ${String((error as Error).message).split("\n")[0]}`)
      }
    }
    await context.close()
  })
}

test.afterAll(() => {
  const file = path.join(RAW, "captured.json")
  let previous: Captured[] = []
  try {
    previous = JSON.parse(readFileSync(file, "utf8"))
  } catch {
    /* first run */
  }
  const merged = new Map(previous.map((c) => [c.id, c]))
  for (const c of captured) merged.set(c.id, c)
  // The order of the figures follows screens.json, not the order the browser finished them.
  const ordered = screens.map((s) => merged.get(s.id)).filter((c): c is Captured => Boolean(c))
  writeFileSync(file, JSON.stringify(ordered, null, 2))
})
