import { expect, test } from "@playwright/test"
import { ACCOUNT_ID, json, stubPassengerApi } from "./helpers/passengerApi"

/**
 * UNI-80 S7, S8: top up through the gateway on the wallet screen. A quick amount, the PIN, the ZaloPay scan code,
 * then the result page that asks the server for the real outcome. The gateway and the API are stubbed; ZaloPay is never called.
 */
test.describe("Wallet top-up", () => {
  test("S7 S8 a quick amount and the PIN lead to the result page that shows the server's answer", async ({ page }) => {
    const seen = await stubPassengerApi(page, {
      [`POST /wallets/${ACCOUNT_ID}/top-up-requests`]: (route) =>
        json(route, {
          paymentId: "pay-1",
          transitAccountId: ACCOUNT_ID,
          amountVnd: 100_000,
          status: "PENDING",
          paymentUrl: "https://qcgateway.zalopay.vn/openinapp?order=eyJ6cHRyYW5zdG9rZW4iOiJBQ1NNQVJsYlhrSXpjU0NOSERXQ181akEiLCJhcHBpZCI6MTI0NzA1fQ==",
          appTransId: "261111_e2e",
          expiresAt: "2026-11-11T03:15:00Z",
          createdAt: "2026-11-11T03:00:00Z",
          sandbox: true,
        }),
      "GET /payments/zalopay/return": (route) =>
        json(route, {
          status: "SUCCEEDED",
          amountVnd: 100_000,
          appTransId: "261111_e2e",
          expiresAt: "2026-11-11T03:15:00Z",
          sandbox: true,
        }),
    })

    await page.goto("/wallet?tab=topup")
    await expect(page.getByText(/SANDBOX: tiền giả lập qua cổng ZaloPay/)).toBeVisible()

    await page.getByRole("button", { name: "100.000đ" }).click()
    await expect(page.getByPlaceholder("Nhập số tiền cần nạp")).toHaveValue("100,000")
    await page.getByRole("button", { name: "Nạp tiền", exact: true }).click()

    await expect(page.getByText("Xác nhận bằng mã PIN")).toBeVisible()
    await page.locator(".ant-otp input").first().click()
    await page.keyboard.type("135790")
    await page.getByRole("button", { name: "Xác nhận nạp tiền" }).click()

    await expect(page.getByText("bằng mã QR")).toBeVisible()
    await page.getByRole("link", { name: "Tôi đã thanh toán" }).click()
    await page.waitForURL(/\/wallet\/topup-result\?app_trans_id=261111_e2e/)
    await expect(page.getByText("Nạp 100.000đ vào ví thành công")).toBeVisible()
    await expect(page.getByText("261111_e2e")).toBeVisible()
    expect(seen.some((call) => call.startsWith("POST /wallets/") && call.includes("/top-up-requests"))).toBe(true)
  })

  test("S8 a pending order keeps the wallet unchanged and offers Check again", async ({ page }) => {
    await stubPassengerApi(page, {
      "GET /payments/zalopay/return": (route) =>
        json(route, {
          status: "PENDING",
          amountVnd: 100_000,
          appTransId: "261111_e2e",
          expiresAt: "2026-11-11T03:15:00Z",
          sandbox: true,
        }),
    })

    await page.goto("/wallet/topup-result?app_trans_id=261111_e2e")

    await expect(page.getByText("Đang chờ cổng thanh toán xác nhận")).toBeVisible()
    await expect(page.getByRole("button", { name: /Kiểm tra lại/ })).toBeVisible()
    await expect(page.getByText("Hạn thanh toán")).toBeVisible()
  })
})
