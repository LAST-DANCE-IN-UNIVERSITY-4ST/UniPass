import { expect, test } from "@playwright/test"
import { ACCOUNT_ID, json, stubPassengerApi } from "./helpers/passengerApi"

/**
 * UNI-80 S7, S8 and UNI-83 S1–S6: top up through the gateway on the wallet screen. A quick amount, the PIN, the ZaloPay scan
 * code, the result in the same screen, and the result page that asks the server for the real outcome. The gateway and the
 * API are stubbed; ZaloPay is never called.
 */
const inMinutes = (minutes: number) => new Date(Date.now() + minutes * 60_000).toISOString()

test.describe("Wallet top-up", () => {
  test("S3 a quick amount and the PIN show the QR; 'I have paid' shows the success screen with the new balance", async ({ page }) => {
    const seen = await stubPassengerApi(page, {
      [`POST /wallets/${ACCOUNT_ID}/top-up-requests`]: (route) =>
        json(route, {
          paymentId: "pay-1",
          transitAccountId: ACCOUNT_ID,
          amountVnd: 100_000,
          status: "PENDING",
          paymentUrl: "https://qcgateway.zalopay.vn/openinapp?order=eyJ6cHRyYW5zdG9rZW4iOiJBQ1NNQVJsYlhrSXpjU0NOSERXQ181akEiLCJhcHBpZCI6MTI0NzA1fQ==",
          appTransId: "261111_0b1d1a522b864e0e9a380f4f6d9b2a11",
          expiresAt: inMinutes(15),
          createdAt: inMinutes(0),
          sandbox: true,
        }),
      "GET /payments/zalopay/return": (route) =>
        json(route, {
          status: "SUCCEEDED",
          amountVnd: 100_000,
          appTransId: "261111_0b1d1a522b864e0e9a380f4f6d9b2a11",
          expiresAt: inMinutes(15),
          paidAt: inMinutes(0),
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

    await expect(page.getByRole("heading", { name: /Thanh toán với/ })).toBeVisible()
    await expect(page.getByRole("button", { name: /Huỷ|Hủy/ })).toHaveCount(0)
    await page.getByRole("button", { name: "Tôi đã thanh toán" }).click()

    await expect(page.getByText("Nạp tiền thành công")).toBeVisible()
    await expect(page.getByText("+100.000đ")).toBeVisible()
    await expect(page.getByText("261111-9B2A11")).toBeVisible()
    await expect(page.getByText("261111_0b1d1a522b864e0e9a380f4f6d9b2a11")).toHaveCount(0)
    expect(seen.some((call) => call.startsWith("POST /wallets/") && call.includes("/top-up-requests"))).toBe(true)
    expect(seen.some((call) => call.includes("fresh=true"))).toBe(true)
  })

  test("S6 an open order shows in the wallet as 'waiting for payment' with a Continue button", async ({ page }) => {
    await stubPassengerApi(page, {
      [`GET /wallets/${ACCOUNT_ID}/top-up-requests`]: (route) =>
        json(route, [
          {
            paymentId: "pay-1",
            transitAccountId: ACCOUNT_ID,
            amountVnd: 200_000,
            status: "PENDING",
            paymentUrl: "https://qcgateway.zalopay.vn/openinapp?order=abc",
            appTransId: "261111_e2e",
            expiresAt: inMinutes(10),
            createdAt: inMinutes(-5),
            sandbox: true,
          },
        ]),
    })

    await page.goto("/wallet?tab=topup")

    await expect(page.getByText("Đơn nạp đang chờ thanh toán").first()).toBeVisible()
    await expect(page.getByText("200.000đ").first()).toBeVisible()
    await page.getByRole("button", { name: "Tiếp tục thanh toán" }).click()
    await expect(page.getByRole("heading", { name: /Thanh toán với/ })).toBeVisible()
  })

  test("S8 a pending order keeps the wallet unchanged and offers Check again", async ({ page }) => {
    await stubPassengerApi(page, {
      "GET /payments/zalopay/return": (route) =>
        json(route, {
          status: "PENDING",
          amountVnd: 100_000,
          appTransId: "261111_e2e",
          expiresAt: inMinutes(10),
          sandbox: true,
        }),
    })

    await page.goto("/wallet/topup-result?app_trans_id=261111_e2e")

    await expect(page.getByText("Đang xác nhận thanh toán")).toBeVisible()
    await expect(page.getByRole("button", { name: /Kiểm tra lại/ })).toBeVisible()
  })
})
