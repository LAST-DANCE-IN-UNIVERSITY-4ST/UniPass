import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { SpendingScreen } from "../../../src/features/spending/components/SpendingScreen"
import { spendingRangePreset } from "../../../src/features/spending/lib/spendingRange"
import { vietnamDay } from "../../../src/features/wallet/lib/ledgerPresentation"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import type { SpendingSummary } from "../../../src/types/spending"

const getSpendingSummary = vi.fn()
vi.mock("../../../src/services/spendingService", () => ({ getSpendingSummary: (...args: unknown[]) => getSpendingSummary(...args) }))
vi.mock("../../../src/services/transitAccountService", () => ({
  fetchMyTransitAccount: async () => ({ transitAccountId: "acc-1", accountType: "STORED_VALUE", status: "ACTIVE" }),
}))
vi.mock("../../../src/services/networkCatalogService", () => ({ listRoutes: async () => [] }))
vi.mock("../../../src/services/rideService", () => ({
  listMyRides: async () => ({ page: 0, size: 10, totalElements: 0, totalPages: 0, items: [] }),
}))
vi.mock("../../../src/services/walletService", () => ({
  getWalletLedger: async () => ({ page: 0, size: 10, totalElements: 0, totalPages: 0, items: [] }),
}))

// Figures of TEST.md T20: bus 5,700 + metro 27,220 (8,595 + 18,625) + ticket 300,000 = 332,920, 3 rides.
const SUMMARY: SpendingSummary = {
  from: "2026-11-01",
  to: "2026-11-30",
  granularity: "DAY",
  ticketExcludedByFilter: false,
  totals: { totalVnd: 332_920, busVnd: 5_700, metroVnd: 27_220, ticketVnd: 300_000, refundVnd: 0, rideCount: 3, distanceM: 19_200 },
  previousFrom: "2026-10-02",
  previousTo: "2026-10-31",
  previous: { totalVnd: 5_700, busVnd: 5_700, metroVnd: 0, ticketVnd: 0, refundVnd: 0, rideCount: 1, distanceM: 6_000 },
  series: [],
  byRoute: [],
}

beforeEach(() => {
  getSpendingSummary.mockReset()
  getSpendingSummary.mockResolvedValue(SUMMARY)
})

describe("SpendingScreen (UNI-89 C4)", () => {
  it("T40 shows the totals the API sent", async () => {
    render(
      <I18nProvider>
        <SpendingScreen />
      </I18nProvider>,
    )

    expect(await screen.findByText("332.920đ")).toBeTruthy()
    expect(screen.getByText("5.700đ")).toBeTruthy()
    expect(screen.getByText("27.220đ")).toBeTruthy()
    expect(screen.getByText("300.000đ")).toBeTruthy()
    expect(screen.getByText("3")).toBeTruthy()
  })

  it("shows the difference with the period before as the two integers subtracted", async () => {
    render(
      <I18nProvider>
        <SpendingScreen />
      </I18nProvider>,
    )

    expect(await screen.findByText("+327.220đ so với kỳ trước")).toBeTruthy()
  })

  it("T41 the Last month button asks for the whole of the month before", async () => {
    render(
      <I18nProvider>
        <SpendingScreen />
      </I18nProvider>,
    )
    await screen.findByText("332.920đ")

    fireEvent.click(screen.getByRole("button", { name: "Tháng trước" }))

    const range = spendingRangePreset("lastMonth", vietnamDay(new Date()))
    await waitFor(() => {
      expect(getSpendingSummary).toHaveBeenCalledWith("acc-1", expect.objectContaining({ from: range.from, to: range.to }))
    })
  })

  it("T42 choosing Metro asks for metro only and says tickets are not part of the filter", async () => {
    getSpendingSummary.mockImplementation(async (_account: string, query: { mode?: string }) =>
      query.mode === "METRO"
        ? { ...SUMMARY, ticketExcludedByFilter: true, totals: { ...SUMMARY.totals, totalVnd: 27_220, busVnd: 0, ticketVnd: 0, rideCount: 2 } }
        : SUMMARY,
    )
    render(
      <I18nProvider>
        <SpendingScreen />
      </I18nProvider>,
    )
    await screen.findByText("332.920đ")

    fireEvent.click(screen.getByRole("radio", { name: "Metro" }))

    expect(await screen.findByText("Vé không thuộc bộ lọc này")).toBeTruthy()
    expect(getSpendingSummary).toHaveBeenLastCalledWith("acc-1", expect.objectContaining({ mode: "METRO" }))
  })

  it("T45 a period with no spending shows the empty state, not an error", async () => {
    getSpendingSummary.mockResolvedValue({
      ...SUMMARY,
      totals: { ...SUMMARY.totals, totalVnd: 0, busVnd: 0, metroVnd: 0, ticketVnd: 0, rideCount: 0, distanceM: 0 },
    })
    render(
      <I18nProvider>
        <SpendingScreen />
      </I18nProvider>,
    )

    expect(await screen.findByText("Chưa có khoản chi nào trong kỳ này.")).toBeTruthy()
  })
})
