import { describe, expect, it } from "vitest"
import { shouldPayInsideZaloPay } from "../../../src/features/wallet/lib/zalopayBridge"

describe("shouldPayInsideZaloPay", () => {
  it("pays in the app only when the page is the ZaloPay client and a token came back", () => {
    expect(shouldPayInsideZaloPay("Mozilla ZaloPayClient/2.0", "token")).toBe(true)
    expect(shouldPayInsideZaloPay("Mozilla Chrome", "token")).toBe(false)
    expect(shouldPayInsideZaloPay("Mozilla ZaloPayClient/2.0", "")).toBe(false)
  })
})