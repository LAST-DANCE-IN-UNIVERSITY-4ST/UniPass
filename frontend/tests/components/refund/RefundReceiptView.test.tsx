import { render, screen } from "@testing-library/react"
import { describe, expect, it } from "vitest"
import { RefundReceiptView } from "../../../src/features/refund/components/RefundReceiptView"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import type { RefundReceipt } from "../../../src/types/refund"
import { fail, installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

const RECEIPT: RefundReceipt = {
  receiptId: "7b1d0c2e-1111-4a8f-9c35-0f2d6a4e9a10",
  receiptNo: "HT-202611-000001",
  entitlementName: "Học sinh, sinh viên",
  holderName: "Nguyễn Văn An",
  legalBasis: "NQ 07/2019/NQ-HĐND",
  approvedAt: "2026-11-10T03:00:00Z",
  totalRefundVnd: 30000,
  balanceAfterVnd: 530000,
  lines: [
    {
      ticketNo: "TK-202610-0000001",
      productCode: "MULTI_MONTH",
      standardPriceVnd: 200000,
      concessionPriceVnd: 100000,
      differenceVnd: 100000,
      validityDays: 30,
      refundDays: 9,
      effectiveFrom: "2026-11-10",
      refundVnd: 30000,
    },
  ],
}

function renderView() {
  return render(
    <I18nProvider initialLocale="vi">
      <RefundReceiptView receiptId={RECEIPT.receiptId} />
    </I18nProvider>,
  )
}

describe("RefundReceiptView", () => {
  it("TR-14 shows the bill number, the group in Vietnamese, the days covered and the refund of 30.000đ from the server", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/refund-receipts/${RECEIPT.receiptId}`]: ok(RECEIPT) })

    renderView()

    expect(await screen.findByText("HT-202611-000001")).toBeTruthy()
    expect(screen.getByText("Học sinh, sinh viên")).toBeTruthy()
    expect(screen.getByText("+30.000đ", { selector: "p" })).toBeTruthy()
    expect(screen.getByText(/9 trên 30 ngày/)).toBeTruthy()
    expect(screen.getByText("530.000đ")).toBeTruthy()
  })

  it("TR-12 tells the rider the bill was not found when the server answers 404", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/refund-receipts/${RECEIPT.receiptId}`]: fail(404, "Không tìm thấy hóa đơn hoàn tiền") })

    renderView()

    expect(await screen.findByText("Không tìm thấy hóa đơn hoàn tiền này trong tài khoản của bạn.")).toBeTruthy()
  })
})
