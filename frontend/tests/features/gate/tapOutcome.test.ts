import { describe, expect, it } from "vitest"
import { describeTapError, describeTapOutcome, resolveAfcToastMs } from "../../../src/features/gate/lib/tapOutcome"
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
    tappedAt: "2026-11-13T14:30:00Z",
    ...partial,
  }
}

describe("describeTapOutcome (AFC toast & receipt)", () => {
  it("a bus tap-in with wallet labels Vé cự ly, shows the held amount, route, stop and time, never the balance", () => {
    const view = describeTapOutcome(
      t,
      result({ fareAmountVnd: 9_750, balanceVnd: 90_250, coverageType: "STORED_VALUE" }),
      "BOARD",
      { mode: "BUS", routeLabel: "BUS_01 — Tuyến 01", stopLabel: "S2 — Trần Nhật Duật" },
    )

    expect(view.tone).toBe("success")
    expect(view.title).toBe("Mời lên xe")
    expect(view.ticketBadge).toBe("Vé cự ly")
    expect(view.heroValue).toBe("9.750 ₫")
    expect(view.rows).toContainEqual({ label: "Tạm giữ", value: "9.750 ₫", strong: true })
    expect(view.rows).toContainEqual({ label: "Loại vé", value: "Vé cự ly" })
    expect(view.rows).toContainEqual({ label: "Tuyến", value: "BUS_01 — Tuyến 01" })
    expect(view.rows).toContainEqual({ label: "Trạm lên", value: "S2 — Trần Nhật Duật" })
    expect(view.rows.map((r) => r.value)).not.toContain("90.250 ₫")
  })

  it("distinguishes Vé ngày, Vé tuần and Vé tháng identically on both Bus and Metro", () => {
    for (const [code, label] of [
      ["MULTI_DAY", "Vé ngày"],
      ["MULTI_WEEK", "Vé tuần"],
      ["MULTI_MONTH", "Vé tháng"],
    ] as const) {
      const bus = describeTapOutcome(
        t,
        result({ fareAmountVnd: 0, coverageType: "TIME_PASS", ticketProductCode: code }),
        "BOARD",
        "BUS",
      )
      const metro = describeTapOutcome(
        t,
        result({ fareAmountVnd: 0, coverageType: "TIME_PASS", ticketProductCode: code }),
        "BOARD",
        "METRO",
      )
      expect(bus.ticketBadge).toBe(label)
      expect(metro.ticketBadge).toBe(label)
      expect(bus.heroValue).toBe("Không trừ ví")
      expect(metro.heroValue).toBe("Không trừ ví")
    }
  })

  it("a bus tap-out shows the trip fare 5,700, refund 4,050 and receipt code", () => {
    const view = describeTapOutcome(
      t,
      result({
        rideId: 42,
        rideStatus: "COMPLETED",
        coverageType: "STORED_VALUE",
        fareAmountVnd: 5_700,
        releasedAmountVnd: 4_050,
        balanceVnd: 94_300,
        originStopName: "Trần Nhật Duật",
        destinationStopName: "Bến xe Gia Lâm",
        distanceM: 6_000,
      }),
      "ALIGHT",
      "BUS",
    )

    expect(view.kind).toBe("receipt")
    expect(view.title).toBe("Quẹt xuống thành công")
    expect(view.ticketBadge).toBe("Vé cự ly")
    expect(view.receiptCode).toMatch(/^UP-\d{8}-000042$/)
    expect(view.rows).toContainEqual({ label: "Cước chuyến", value: "5.700 ₫", strong: true })
    expect(view.rows).toContainEqual({ label: "Hoàn lại", value: "4.050 ₫" })
  })

  it("a metro tap-in with wallet labels Vé lượt and says calculated at exit gate", () => {
    const view = describeTapOutcome(
      t,
      result({ fareAmountVnd: null, coverageType: "STORED_VALUE" }),
      "BOARD",
      { mode: "METRO", routeLabel: "METRO_2A — Cát Linh - Hà Đông", stopLabel: "Cát Linh" },
    )

    expect(view.tone).toBe("success")
    expect(view.title).toBe("Mời qua cổng vào ga")
    expect(view.ticketBadge).toBe("Vé lượt")
    expect(view.rows).toContainEqual({ label: "Cước", value: "Tính tiền khi quẹt ra ga", strong: true })
    expect(view.rows).toContainEqual({ label: "Ga vào", value: "Cát Linh" })
  })

  it("a metro tap-out shows Vé lượt and the exact 8,595 fare (CLAUDE.md: station 1 to 2)", () => {
    const view = describeTapOutcome(
      t,
      result({
        rideStatus: "COMPLETED",
        coverageType: "STORED_VALUE",
        fareAmountVnd: 8_595,
        originStopName: "Cát Linh",
        destinationStopName: "La Thành",
        distanceM: 700,
      }),
      "ALIGHT",
      "METRO",
    )

    expect(view.title).toBe("Mời qua cổng ra ga")
    expect(view.ticketBadge).toBe("Vé lượt")
    expect(view.rows[0]).toMatchObject({ label: "Cước chuyến", value: "8.595 ₫", strong: true })
    expect(view.rows).toContainEqual({ label: "Ga vào", value: "Cát Linh" })
    expect(view.rows).toContainEqual({ label: "Ga ra", value: "La Thành" })
  })

  it("a tap-in that closed the earlier open ride is a warning with the reason", () => {
    const view = describeTapOutcome(t, result({ fareAmountVnd: 9_750, closedMissedRouteId: 3 }), "BOARD", "BUS")

    expect(view.tone).toBe("warning")
    expect(view.detail).toContain("chưa quẹt xuống")
  })

  it("a tap-out of a ride closed as inferred is a warning", () => {
    const view = describeTapOutcome(t, result({ rideStatus: "EXIT_INFERRED", fareAmountVnd: 9_750 }), "ALIGHT", "BUS")

    expect(view.tone).toBe("warning")
  })

  it("a refused tap says refused with the server's reason", () => {
    const view = describeTapOutcome(t, result({ allowed: false, denyReason: "Vé hết hạn" }), "BOARD")

    expect(view).toMatchObject({ tone: "denied", title: "Từ chối", detail: "Vé hết hạn", rows: [] })
  })
})

describe("resolveAfcToastMs", () => {
  it("clamps env seconds into 5..10s and defaults to 7s", () => {
    expect(resolveAfcToastMs(undefined)).toBe(7_000)
    expect(resolveAfcToastMs("")).toBe(7_000)
    expect(resolveAfcToastMs("2")).toBe(5_000)
    expect(resolveAfcToastMs("6")).toBe(6_000)
    expect(resolveAfcToastMs("25")).toBe(10_000)
  })
})

describe("describeTapError", () => {
  it("shows the fare the gate must hold, and not the wallet balance, when the balance is too low", () => {
    const view = describeTapError(t, "Số dư ví không đủ", { balanceVnd: 5_000, requiredAmountVnd: 9_750, shortfallVnd: 4_750 })

    expect(view.tone).toBe("denied")
    expect(view.rows.map((row) => row.value)).toEqual(["9.750 ₫"])
  })

  it("shows only the message when the error has no wallet detail", () => {
    const view = describeTapError(t, "Mã QR không hợp lệ", null)

    expect(view).toMatchObject({ detail: "Mã QR không hợp lệ", rows: [] })
  })
})
