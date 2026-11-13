import { describe, expect, it } from "vitest"
import { describeTapError, describeTapOutcome } from "../../../src/features/gate/lib/tapOutcome"
import { translate } from "../../../src/lib/i18n/i18nContext"
import type { TapResponseDto } from "../../../src/types/tap"

const t = (key: string, options?: { fallback?: string; [k: string]: unknown }) => translate("vi", key, options)

function result(partial: Partial<TapResponseDto>): TapResponseDto {
  return {
    allowed: true,
    resultCode: "ALLOW",
    denyReason: null,
    tapEventId: 1,
    rideId: 1,
    rideStatus: "OPEN",
    fareAmountVnd: null,
    balanceVnd: null,
    releasedAmountVnd: null,
    ...partial,
  }
}

describe("describeTapOutcome (UNI-89 Q20)", () => {
  it("a bus tap-in says welcome and shows the amount held and the balance the server sent (UNI-27 T1: hold 9,750)", () => {
    const view = describeTapOutcome(t, result({ fareAmountVnd: 9_750, balanceVnd: 90_250 }), "BOARD")

    expect(view.tone).toBe("success")
    expect(view.title).toBe("Mời lên xe")
    expect(view.rows).toEqual([
      { label: "Tạm giữ", value: "9.750 ₫", strong: true },
      { label: "Số dư ví", value: "90.250 ₫" },
    ])
  })

  it("a tap-in with a pass says the wallet is not charged", () => {
    const view = describeTapOutcome(t, result({ fareAmountVnd: 0 }), "BOARD")

    expect(view.rows[0]).toMatchObject({ value: "Không trừ ví", strong: true })
  })

  it("a bus tap-out shows the fare 5,700 and the 4,050 given back (CLAUDE.md: 9,750 - 5,700)", () => {
    const view = describeTapOutcome(
      t,
      result({ rideStatus: "COMPLETED", fareAmountVnd: 5_700, releasedAmountVnd: 4_050, balanceVnd: 94_300 }),
      "ALIGHT",
    )

    expect(view.title).toBe("Quẹt xuống thành công")
    expect(view.rows.map((row) => row.value)).toEqual(["5.700 ₫", "4.050 ₫", "94.300 ₫"])
  })

  it("a metro tap-out shows 8,595 (CLAUDE.md: station 1 to 2)", () => {
    const view = describeTapOutcome(t, result({ rideStatus: "COMPLETED", fareAmountVnd: 8_595 }), "ALIGHT")

    expect(view.rows[0]).toMatchObject({ label: "Cước chuyến", value: "8.595 ₫", strong: true })
  })

  it("a tap-in that closed the earlier open ride is a warning with the reason", () => {
    const view = describeTapOutcome(t, result({ fareAmountVnd: 9_750, closedMissedRouteId: 3 }), "BOARD")

    expect(view.tone).toBe("warning")
    expect(view.detail).toContain("chưa quẹt xuống")
  })

  it("a tap-out of a ride closed as inferred is a warning", () => {
    const view = describeTapOutcome(t, result({ rideStatus: "EXIT_INFERRED", fareAmountVnd: 9_750 }), "ALIGHT")

    expect(view.tone).toBe("warning")
  })

  it("a refused tap says refused with the server's reason", () => {
    const view = describeTapOutcome(t, result({ allowed: false, denyReason: "Vé hết hạn" }), "BOARD")

    expect(view).toMatchObject({ tone: "denied", title: "Từ chối", detail: "Vé hết hạn", rows: [] })
  })
})

describe("describeTapError", () => {
  it("shows the balance, the amount to hold and the shortfall of an insufficient balance error", () => {
    const view = describeTapError(t, "Số dư ví không đủ", { balanceVnd: 5_000, requiredAmountVnd: 9_750, shortfallVnd: 4_750 })

    expect(view.tone).toBe("denied")
    expect(view.rows.map((row) => row.value)).toEqual(["5.000 ₫", "9.750 ₫", "4.750 ₫"])
  })

  it("shows only the message when the error has no wallet detail", () => {
    const view = describeTapError(t, "Mã QR không hợp lệ", null)

    expect(view).toMatchObject({ detail: "Mã QR không hợp lệ", rows: [] })
  })
})
