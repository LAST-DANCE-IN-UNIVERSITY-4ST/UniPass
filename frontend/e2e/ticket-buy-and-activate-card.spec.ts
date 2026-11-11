import { expect, test, type Page } from "@playwright/test"
import { demoPassengerCredentials } from "./helpers/demoPassenger"

/**
 * Playwright journey (real API): login passenger → mua vé liên thông → kích hoạt thẻ ảo.
 * Chạy headed để thấy thao tác: `npm run test:e2e:headed -- e2e/ticket-buy-and-activate-card.spec.ts`
 *
 * Pref: backend + `npm run dev` đang chạy; SEED_WALLET_DEMO=true (pax02).
 */

async function loginAsDemoPassenger(page: Page) {
  const { email, password } = demoPassengerCredentials()
  await page.goto("/login")
  await page.getByLabel("Email").fill(email)
  await page.getByLabel("Mật khẩu").fill(password)
  await page.getByRole("button", { name: "Đăng nhập" }).click()
  await expect(page).not.toHaveURL(/\/login/, { timeout: 20_000 })
}

test.describe("Mua vé liên thông + kích hoạt thẻ ảo", () => {
  test("T1 passenger buys MULTI_DAY then activates APP_QR (or sees QR if already active)", async ({
    page,
  }) => {
    test.setTimeout(90_000)

    await loginAsDemoPassenger(page)

    // --- Mua vé ---
    await page.goto("/tickets")
    await expect(page.getByRole("heading", { name: /Mua vé liên thông|Loại vé/i }).first()).toBeVisible({
      timeout: 20_000,
    })

    await page.getByRole("radio", { name: /Vé ngày/i }).check({ force: true })
    await page.getByRole("button", { name: /Xem giá và tiếp tục/i }).click()

    await expect(page.getByRole("heading", { name: /Xác nhận đơn hàng/i })).toBeVisible({
      timeout: 15_000,
    })
    await page.getByRole("button", { name: /Thanh toán bằng ví/i }).click()

    await expect(page.getByRole("heading", { name: /Mua vé thành công/i })).toBeVisible({
      timeout: 20_000,
    })

    // --- Thẻ ảo ---
    await page.goto("/card")
    await expect(page.getByRole("heading", { name: /Thẻ ảo và mã QR/i })).toBeVisible({
      timeout: 15_000,
    })

    const activate = page.getByRole("button", { name: /Kích hoạt thẻ ảo/i })
    const qrCanvas = page.locator("canvas").first()
    // Wait until Spin finishes: either activate CTA or an existing QR.
    await expect(activate.or(qrCanvas)).toBeVisible({ timeout: 20_000 })
    if (await activate.isVisible()) {
      await activate.click()
    }

    await expect(qrCanvas).toBeVisible({ timeout: 20_000 })
    await expect(page.getByText(/\d{2}:\d{2}/).first()).toBeVisible()
  })
})
