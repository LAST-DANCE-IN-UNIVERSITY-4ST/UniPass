import { expect, test, type Page } from "@playwright/test"
import { demoPassengerCredentials } from "./helpers/demoPassenger"
import { createEvidenceRun, shotHighlighted } from "./helpers/evidenceShot"

/**
 * Playwright journey + evidence có khoanh đỏ các control chủ chốt.
 * Ảnh → `docs/testing/evidence/T1-<timestamp>/`
 *
 *   cd frontend && npm run test:e2e:headed -- e2e/ticket-buy-and-activate-card.spec.ts
 */

async function fillLogin(page: Page) {
  const { email, password } = demoPassengerCredentials()
  await page.goto("/login")
  await page.getByLabel("Email").fill(email)
  await page.getByLabel("Mật khẩu").fill(password)
}

test.describe("Mua vé liên thông + kích hoạt thẻ ảo", () => {
  test("T1 passenger buys MULTI_DAY then activates APP_QR (or sees QR if already active)", async ({
    page,
  }) => {
    test.setTimeout(90_000)
    const evidence = createEvidenceRun("T1")

    // 01 — Login form: khoanh email, mật khẩu, nút Đăng nhập
    await fillLogin(page)
    await shotHighlighted(page, evidence, "01-login-form", [
      { locator: page.getByLabel("Email"), shape: "oval", pad: 10 },
      { locator: page.getByLabel("Mật khẩu"), shape: "oval", pad: 10 },
      { locator: page.getByRole("button", { name: "Đăng nhập" }), shape: "rect", pad: 6 },
    ])
    await page.getByRole("button", { name: "Đăng nhập" }).click()
    await expect(page).not.toHaveURL(/\/login/, { timeout: 20_000 })

    // --- Mua vé ---
    await page.goto("/tickets")
    await expect(page.getByRole("heading", { name: /Mua vé liên thông|Loại vé/i }).first()).toBeVisible({
      timeout: 20_000,
    })
    const dayRadio = page.getByRole("radio", { name: /Vé ngày/i })
    await dayRadio.check({ force: true })
    const continueBtn = page.getByRole("button", { name: /Xem giá và tiếp tục/i })
    await shotHighlighted(page, evidence, "02-tickets-picker", [
      { locator: dayRadio, shape: "rect", pad: 12 },
      { locator: continueBtn, shape: "rect", pad: 8 },
    ])

    await continueBtn.click()
    await expect(page.getByRole("heading", { name: /Xác nhận đơn hàng/i })).toBeVisible({
      timeout: 15_000,
    })
    const payBtn = page.getByRole("button", { name: /Thanh toán bằng ví/i })
    await shotHighlighted(page, evidence, "03-order-confirm", [
      { locator: page.getByText(/Số tiền cần trả/i).locator(".."), shape: "rect", pad: 10 },
      { locator: payBtn, shape: "rect", pad: 8 },
    ])

    await payBtn.click()
    await expect(page.getByRole("heading", { name: /Mua vé thành công/i })).toBeVisible({
      timeout: 20_000,
    })
    await shotHighlighted(page, evidence, "04-pay-success", [
      { locator: page.getByRole("heading", { name: /Mua vé thành công/i }), shape: "rect", pad: 10 },
      { locator: page.getByRole("button", { name: /Xem chi tiết|Mua vé khác/i }).first(), shape: "rect", pad: 6 },
    ])

    // --- Thẻ ảo ---
    await page.goto("/card")
    await expect(page.getByRole("heading", { name: /Thẻ ảo và mã QR/i })).toBeVisible({
      timeout: 15_000,
    })

    const activate = page.getByRole("button", { name: /Kích hoạt thẻ ảo/i })
    const qrCanvas = page.locator("canvas").first()
    await expect(activate.or(qrCanvas)).toBeVisible({ timeout: 20_000 })

    if (await activate.isVisible()) {
      await shotHighlighted(page, evidence, "05-card-before-activate", [
        { locator: activate, shape: "rect", pad: 10 },
        { locator: page.getByText(/Chưa có thẻ ảo đang dùng/i), shape: "rect", pad: 8 },
      ])
      await activate.click()
    } else {
      await shotHighlighted(page, evidence, "05-card-already-active", [
        { locator: qrCanvas, shape: "rect", pad: 14 },
      ])
    }

    await expect(qrCanvas).toBeVisible({ timeout: 20_000 })
    const countdown = page.getByText(/\d{2}:\d{2}/).first()
    await expect(countdown).toBeVisible()
    await shotHighlighted(page, evidence, "06-card-qr", [
      { locator: qrCanvas, shape: "rect", pad: 16 },
      { locator: countdown, shape: "oval", pad: 12 },
    ])
  })
})
