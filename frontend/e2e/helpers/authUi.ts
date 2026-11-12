import { expect, type Page } from "@playwright/test"
import { waitForOtp } from "./mailpit"

const PASSWORD = process.env.PLAYWRIGHT_NEW_PASSENGER_PASSWORD ?? "UniPass@E2e2026!"

export function newPassengerEmail(): string {
  const domain = process.env.PLAYWRIGHT_PASSENGER_DOMAIN ?? "unipass.local"
  return `e2e.tap.${Date.now()}@${domain}`
}

export async function login(page: Page, email: string, password: string) {
  await page.goto("/login")
  await page.getByLabel(/Email/i).fill(email)
  await page.getByLabel(/Mật khẩu/i).fill(password)
  await page.getByRole("button", { name: /Đăng nhập/i }).click()
  await page.waitForURL((url) => !url.pathname.startsWith("/login"), { timeout: 20_000 })
}

/** Register passenger via UI + Mailpit OTP (real BE). */
export async function registerPassenger(page: Page): Promise<{ email: string; password: string }> {
  const email = newPassengerEmail()
  const password = PASSWORD
  const sentAt = Date.now()
  await page.goto("/register")
  await expect(page.getByRole("heading", { name: /Đăng ký tài khoản hành khách/i })).toBeVisible()
  // Warm CSRF cookie before the first mutating call (apiClient also fetches /auth/csrf).
  await page.request.get("/api/v1/auth/csrf")
  await page.getByLabel(/Họ và tên/i).click()
  await page.getByLabel(/Họ và tên/i).fill("E2E Tap Journey")
  await page.getByLabel(/^Email$/i).fill(email)
  await page.getByLabel(/^Mật khẩu$/i).fill(password)
  await page.getByLabel(/Nhập lại mật khẩu/i).fill(password)
  await page.getByRole("button", { name: /^Gửi mã xác thực$/i }).click()
  const sent = page.getByText(/Mã 6 chữ số đã được gửi/i)
  const fail = page.locator(".ant-alert-error")
  await expect(sent.or(fail)).toBeVisible({ timeout: 30_000 })
  if (await fail.isVisible().catch(() => false)) {
    throw new Error(`Register failed: ${await fail.textContent()}`)
  }
  const code = await waitForOtp(email, sentAt)
  const otp = page.locator(".ant-otp input").first()
  await otp.click()
  await page.keyboard.type(code)
  await page.getByRole("button", { name: /Xác minh và tạo tài khoản/i }).click()
  await page.waitForURL((url) => !url.pathname.startsWith("/register"), { timeout: 20_000 })
  return { email, password }
}
