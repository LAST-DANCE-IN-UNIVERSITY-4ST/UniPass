import { describe, expect, it } from "vitest"
import { buildTopUpReceiptDocument } from "../../../src/features/wallet/lib/topUpReceiptPdf"
import type { Translate } from "../../../src/lib/i18n/i18nContext"

const t: Translate = (_key, options) => options?.fallback ?? ""

const RECEIPT = {
  amountVnd: 100_000,
  reference: "261111_abc123",
  paidAt: "2026-11-11T03:00:00Z",
  balanceVnd: 150_000,
  balanceIsCurrent: false,
  sandbox: true,
  direct: false,
}

describe("buildTopUpReceiptDocument (UNI-80 U9, SPECS Q13)", () => {
  it("U9 prints the amount, the transaction code and the balance after, without a simulated-money label", () => {
    const text = JSON.stringify(buildTopUpReceiptDocument(RECEIPT, t))
    expect(text).toContain("100.000đ")
    expect(text).toContain("261111_abc123")
    expect(text).toContain("150.000đ")
    expect(text).not.toContain("SANDBOX")
  })

  it("U9 a live top-up carries no sandbox label and a direct demo credit says so", () => {
    const live = JSON.stringify(buildTopUpReceiptDocument({ ...RECEIPT, sandbox: false }, t))
    expect(live).not.toContain("SANDBOX")
    const direct = JSON.stringify(buildTopUpReceiptDocument({ ...RECEIPT, sandbox: false, direct: true }, t))
    expect(direct).toContain("chế độ demo")
  })

  it("UNI-80 U9 a gateway receipt calls the balance 'current', and no fee line is printed", () => {
    const text = JSON.stringify(buildTopUpReceiptDocument({ ...RECEIPT, balanceIsCurrent: true }, t))
    expect(text).toContain("Số dư hiện tại")
    expect(text).not.toContain("Phí giao dịch")
  })
})
