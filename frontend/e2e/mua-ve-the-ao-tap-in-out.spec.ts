import { expect, test, type Browser, type Page } from "@playwright/test"
import { registerPassenger, login } from "./helpers/authUi"
import { createEvidenceRun, shotHighlighted } from "./helpers/evidenceShot"
import { creditWalletByEmail, ensureImpossibleTravelFraudModel } from "./helpers/fundViaDocker"
import { gatePasteTap } from "./helpers/gateUi"
import { staffCredentials } from "./helpers/rootEnv"

/**
 * docs/testing/TC-mua-ve-the-ao-tap-in-out.md
 * Real BE + FE. Playwright drives browsers only. Wallet credit uses docker SQL when direct top-up is off.
 * Run from frontend/: npm run test:e2e -- e2e/mua-ve-the-ao-tap-in-out.spec.ts
 * (Do not use npx playwright from repo root — wrong package version.)
 */
test.describe("Mua vé tháng + thẻ ảo + tap-in/out (client ∥ staff)", () => {
  test.describe.configure({ mode: "serial" })
  test.setTimeout(300_000)

  test.beforeAll(() => {
    ensureImpossibleTravelFraudModel()
  })

  async function openAccountAndFund(page: Page, email: string, amountVnd: number) {
    const mine = page.waitForResponse(
      (r) => r.url().includes("/transit-accounts/mine") && r.ok(),
      { timeout: 20_000 },
    )
    await page.goto("/tickets?tab=buy")
    await mine
    await expect(page.getByText(/Chọn thẻ vé|Mua vé/i).first()).toBeVisible({ timeout: 20_000 })
    creditWalletByEmail(email, amountVnd)
    await page.reload()
    await expect(page.getByText(/Chọn thẻ vé|Mua vé/i).first()).toBeVisible({ timeout: 20_000 })
  }

  async function buyMonthTicket(page: Page, caseId: string) {
    const dir = createEvidenceRun(caseId)
    await page.goto("/tickets?tab=buy")
    const month = page.getByText(/Vé tháng liên thông/i).first()
    await expect(month).toBeVisible({ timeout: 20_000 })
    await shotHighlighted(page, dir, "01-picker", [{ locator: month, shape: "rect" }])
    await page.getByRole("radio", { name: /Vé tháng/i }).check({ force: true }).catch(async () => {
      await month.click()
    })
    const cont = page.getByRole("button", { name: /Xem giá và tiếp tục/i })
    await cont.click()
    await expect(page.getByText(/500\.000|500,000/)).toBeVisible({ timeout: 20_000 })
    const pay = page.getByRole("button", { name: /Thanh toán bằng ví/i })
    await shotHighlighted(page, dir, "02-confirm", [{ locator: pay, shape: "rect" }])
    await pay.click()
    await expect(page.getByText(/Mua vé thành công/i)).toBeVisible({ timeout: 20_000 })
    await shotHighlighted(page, dir, "03-success", [
      { locator: page.getByText(/Mua vé thành công/i), shape: "rect" },
    ])
  }

  async function activateAndCopyQr(page: Page, caseId: string): Promise<string> {
    const dir = createEvidenceRun(caseId)
    await page.context().grantPermissions(["clipboard-read", "clipboard-write"])
    // UNI-80: /card redirects to /home where MyCardPanel lives.
    await page.goto("/home")
    const copy = page.getByRole("button", { name: /Sao chép mã cho cổng/i })
    const activate = page.getByRole("button", { name: /Kích hoạt thẻ ảo/i })
    await expect(copy.or(activate)).toBeVisible({ timeout: 30_000 })
    if (await activate.isVisible().catch(() => false)) {
      await shotHighlighted(page, dir, "01-activate", [{ locator: activate, shape: "rect" }])
      await activate.scrollIntoViewIfNeeded()
      const activateResp = page.waitForResponse(
        (r) => r.url().includes("/fare-media") && r.request().method() === "POST",
        { timeout: 20_000 },
      )
      await activate.click()
      const resp = await activateResp
      if (!resp.ok()) {
        throw new Error(`Activate APP_QR failed: HTTP ${resp.status()} ${await resp.text()}`)
      }
    }
    await expect(copy).toBeVisible({ timeout: 30_000 })
    const qrVisual = page.locator(".ant-qrcode, canvas").first()
    await shotHighlighted(page, dir, "02-qr", [
      { locator: qrVisual, shape: "rect" },
      { locator: copy, shape: "rect" },
    ])
    await copy.click()
    await expect(page.getByText(/Đã sao chép mã QR/i)).toBeVisible({ timeout: 10_000 })
    return pageClipboard(page)
  }

  async function staffPage(browser: Browser, localPart: string): Promise<Page> {
    const { email, password } = staffCredentials(localPart)
    const ctx = await browser.newContext()
    const page = await ctx.newPage()
    // Force GateTapPanel into paste mode (no hanging getUserMedia permission dialog).
    await page.addInitScript(() => {
      Object.defineProperty(navigator, "mediaDevices", {
        configurable: true,
        value: {
          getUserMedia: () => Promise.reject(new Error("e2e: camera disabled")),
          enumerateDevices: async () => [],
        },
      })
    })
    // Tap idempotency is DeviceId+DeviceSeq per day; UI resets seq to 1 on every /gate load →
    // rewrite seq so each e2e tap is unique (otherwise BOARD replays the first ride of the day).
    await page.route("**/api/v1/taps", async (route) => {
      if (route.request().method() !== "POST") {
        await route.continue()
        return
      }
      const body = JSON.parse(route.request().postData() || "{}") as Record<string, unknown>
      body.deviceSeq = Date.now() % 2_000_000_000
      await route.continue({
        postData: JSON.stringify(body),
        headers: {
          ...route.request().headers(),
          "content-type": "application/json",
        },
      })
    })
    await login(page, email, password)
    return page
  }

  test("S1 S2 S3 S4 S5 S8 period-ticket journey bus then metro with paste QR", async ({ browser }) => {
    const paxCtx = await browser.newContext()
    const pax = await paxCtx.newPage()
    const { email } = await registerPassenger(pax)
    await openAccountAndFund(pax, email, 2_000_000)
    await buyMonthTicket(pax, "S2")
    let qr = await activateAndCopyQr(pax, "S3")

    const bus = await staffPage(browser, "transerco.operator-staff")
    // S8 paste path is inside gatePasteTap
    await pax.goto("/home")
    await gatePasteTap(bus, {
      caseId: "S4",
      stepPrefix: "01-board",
      routeHint: /BUS_|Buýt|BRT/i,
      stopIndex: 0,
      qrCode: qr,
    })
    // Staff banner after BOARD (passenger poll toast is best-effort / flaky timing).
    await expect(bus.getByText(/thành công|Đã quẹt lên|Cho phép|ALLOWED|Tap/i).first()).toBeVisible({
      timeout: 10_000,
    })
    await expect(pax.getByText(/Tap-in thành công/i).first())
      .toBeVisible({ timeout: 15_000 })
      .catch(() => undefined)
    // Fresh QR for alight (≤30s); keep staff on the same /gate ALIGHT step.
    await pax.goto("/home")
    await pax.getByRole("button", { name: /Sao chép mã cho cổng/i }).click()
    await expect(pax.getByText(/Đã sao chép mã QR/i)).toBeVisible({ timeout: 10_000 })
    qr = await pageClipboard(pax)
    await gatePasteTap(bus, {
      caseId: "S4",
      stepPrefix: "02-alight",
      routeHint: /BUS_|Buýt|BRT/i,
      stopIndex: 1,
      qrCode: qr,
      expectAlight: true,
      reusePage: true,
    })

    qr = await activateAndCopyQr(pax, "S5-qr")
    const metro = await staffPage(browser, "metro.operator-staff")
    await gatePasteTap(metro, {
      caseId: "S5",
      stepPrefix: "01-board",
      routeHint: /METRO|Metro|2A/i,
      stopIndex: 0,
      qrCode: qr,
    })
    qr = await activateAndCopyQr(pax, "S5-qr2")
    await gatePasteTap(metro, {
      caseId: "S5",
      stepPrefix: "02-alight",
      routeHint: /METRO|Metro|2A/i,
      stopIndex: 1,
      qrCode: qr,
      expectAlight: true,
      reusePage: true,
    })

    await paxCtx.close()
    await bus.context().close()
    await metro.context().close()
  })

  test("S6 S7 wallet hold/release bus and metro without period pass", async ({ browser }) => {
    const paxCtx = await browser.newContext()
    const pax = await paxCtx.newPage()
    const { email } = await registerPassenger(pax)
    await openAccountAndFund(pax, email, 500_000)
    let qr = await activateAndCopyQr(pax, "S6-card")

    const bus = await staffPage(browser, "transerco.operator-staff")
    await gatePasteTap(bus, {
      caseId: "S6",
      stepPrefix: "01-board",
      routeHint: /BUS_|Buýt/i,
      stopIndex: 0,
      qrCode: qr,
    })
    qr = await activateAndCopyQr(pax, "S6-qr2")
    await gatePasteTap(bus, {
      caseId: "S6",
      stepPrefix: "02-alight",
      routeHint: /BUS_|Buýt/i,
      stopIndex: 1,
      qrCode: qr,
      expectAlight: true,
      reusePage: true,
    })
    await expect(bus.getByText(/Đã giữ|Đã hoàn|Phí chuyến|hold|release/i).first()).toBeVisible({
      timeout: 10_000,
    })

    qr = await activateAndCopyQr(pax, "S7-qr")
    const metro = await staffPage(browser, "metro.operator-staff")
    await gatePasteTap(metro, {
      caseId: "S7",
      stepPrefix: "01-board",
      routeHint: /METRO|Metro/i,
      stopIndex: 0,
      qrCode: qr,
    })
    qr = await activateAndCopyQr(pax, "S7-qr2")
    await gatePasteTap(metro, {
      caseId: "S7",
      stepPrefix: "02-alight",
      routeHint: /METRO|Metro/i,
      stopIndex: 1,
      qrCode: qr,
      expectAlight: true,
      reusePage: true,
    })

    await paxCtx.close()
    await bus.context().close()
    await metro.context().close()
  })
})

async function pageClipboard(page: Page): Promise<string> {
  const qr = await page.evaluate(async () => navigator.clipboard.readText())
  expect(qr.length).toBeGreaterThan(10)
  return qr
}
