import { fireEvent, render, screen, waitFor, within } from "@testing-library/react"
import { StrictMode } from "react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import DashboardPage from "../../../src/app/(dashboard)/dashboard/DashboardHome"
import { OverviewKpis } from "../../../src/features/dashboard/components/OverviewKpis"
import { StaffDashboardScreen } from "../../../src/features/dashboard/components/StaffDashboardScreen"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { useAuthStore } from "../../../src/stores/authStore"
import type { StaffAnalytics, StaffJourneyDetail } from "../../../src/types/dashboard"
import { aUser } from "../../support/fakeApi"

const getStaffAnalytics = vi.fn()
const listStaffJourneys = vi.fn()
const getStaffJourneyRouteFilterOptions = vi.fn()
const listStaffExceptions = vi.fn()
const getStaffExceptionFilterOptions = vi.fn()
const getStaffExceptionSummary = vi.fn()
const listStaffRoutes = vi.fn()
const getStaffRouteFilterOptions = vi.fn()
const getTopBusiestStops = vi.fn()
const getStaffJourney = vi.fn()
const getSettlementRuns = vi.fn()
const getSettlementRun = vi.fn()

vi.mock("../../../src/services/dashboardService", async (importOriginal) => {
  const actual = await importOriginal<typeof import("../../../src/services/dashboardService")>()
  return {
    ...actual,
    getStaffAnalytics: (...args: unknown[]) => getStaffAnalytics(...args),
    listStaffJourneys: (...args: unknown[]) => listStaffJourneys(...args),
    getStaffJourneyRouteFilterOptions: (...args: unknown[]) => getStaffJourneyRouteFilterOptions(...args),
    getStaffJourney: (...args: unknown[]) => getStaffJourney(...args),
    listStaffTapEvents: vi.fn(),
    listStaffExceptions: (...args: unknown[]) => listStaffExceptions(...args),
    getStaffExceptionFilterOptions: (...args: unknown[]) => getStaffExceptionFilterOptions(...args),
    getStaffExceptionSummary: (...args: unknown[]) => getStaffExceptionSummary(...args),
    fetchAllStaffExceptions: vi.fn(),
    listStaffRoutes: (...args: unknown[]) => listStaffRoutes(...args),
    getStaffRouteFilterOptions: (...args: unknown[]) => getStaffRouteFilterOptions(...args),
    getTopBusiestStops: (...args: unknown[]) => getTopBusiestStops(...args),
    fetchAllStaffRoutes: vi.fn(),
    getStopTapTrend: vi.fn(),
    getStopTapFilterOptions: vi.fn(),
  }
})
vi.mock("../../../src/services/clearingService", () => ({
  getSettlementRuns: (...args: unknown[]) => getSettlementRuns(...args),
  getSettlementRun: (...args: unknown[]) => getSettlementRun(...args),
}))
vi.mock("../../../src/services/networkCatalogService", () => ({
  listRoutes: async () => [
    { routeId: 1, routeCode: "BUS_01", routeName: "Tuyến 01", modeId: 1, routeKind: "BUS_CITY", isSubsidized: false, status: "ACTIVE" },
    { routeId: 2, routeCode: "METRO_2A", routeName: "Metro 2A", modeId: 2, routeKind: "METRO_LINE", isSubsidized: false, status: "ACTIVE" },
  ],
  fetchRouteStopSequence: async () => ({ routeId: 1, routeCode: "BUS_01", routeName: "Tuyến 01", routeVariantId: 1, directionCode: "OUT", stops: [] }),
}))

const ANALYTICS: StaffAnalytics = {
  scopeCode: "ALL",
  scopeLabel: "Toàn mạng (bus + metro)",
  modeFilterAllowed: true,
  from: "2026-11-07",
  to: "2026-11-13",
  previousFrom: "2026-10-31",
  previousTo: "2026-11-06",
  granularity: "DAY",
  timeZone: "Asia/Ho_Chi_Minh",
  generatedAt: "2026-11-13T05:00:00Z",
  overdueAfterHours: 12,
  intermodalWindowMinutes: 30,
  totals: { tapIn: 4, tapOut: 3, tapDenied: 1, ridesCompleted: 3, intermodalRides: 1, ridesInProgress: 1, ridesOverdue: 1, ridesInferred: 1, eligibleRides: 5, totalFareVnd: 42_670 },
  previous: { tapIn: 2, tapOut: 2, tapDenied: 0, ridesCompleted: 2, intermodalRides: 1, ridesInProgress: 0, ridesOverdue: 0, ridesInferred: 0, eligibleRides: 2, totalFareVnd: 20_000 },
  trend: [{ bucket: "2026-11-12", tapIn: 3, tapOut: 2 }],
  fareTrend: [
    { bucket: "2026-11-12", modeCode: "BUS", modeName: "Xe buýt", fareVnd: 15_450 },
    { bucket: "2026-11-11", modeCode: "BUS", modeName: "Xe buýt", fareVnd: 8_000 },
  ],
  heatmap: [{ weekday: 3, hour: 8, taps: 3 }],
  topStopsIn: [{ stopId: 1, stopCode: "A", stopName: "Ga A", taps: 3 }],
  topStopsOut: [{ stopId: 2, stopCode: "B", stopName: "Ga B", taps: 3 }],
  byMode: [{ modeCode: "BUS", modeName: "Xe buýt", rides: 4, fareVnd: 15_450 }],
  byPassengerGroup: [
    { groupCode: "REGULAR", groupName: "Khách thường", rides: 10 },
    { groupCode: "FREE_POOR", groupName: "Hộ nghèo", rides: 6 },
    { groupCode: "PRIORITY_STUDENT", groupName: "Sinh viên ưu tiên", rides: 4 },
  ],
  topRoutes: [{ routeId: 1, routeCode: "BUS_01", routeName: "Tuyến 01", modeCode: "BUS", rides: 4, fareVnd: 15_450 }],
  topPairs: [{ originName: "Ga A", destinationName: "Ga B", rides: 2 }],
}

const DETAIL: StaffJourneyDetail = {
  journey: {
    rideId: 80,
    businessDate: "2026-11-12",
    passengerMask: "UP-••••1A2B",
    mode: "BUS",
    routeCode: "BUS_01",
    routeName: "Tuyến 01",
    originStopName: "Ga A",
    destinationStopName: "Ga B",
    boardedAt: "2026-11-12T01:00:00Z",
    alightedAt: null,
    durationMinutes: null,
    fareAmountVnd: null,
    coverageType: "STORED_VALUE",
    journeyStatus: "OVERDUE",
  },
  heldAmountVnd: 9_750,
  releasedAmountVnd: null,
  distanceM: null,
  taps: [{ source: "EVENT", tapEventId: 1, tapType: "IN", tappedAt: "2026-11-12T01:00:00Z", resultCode: "ALLOW", denyReason: null, offline: false, stopName: "Ga A", deviceSerial: "AFC-01" }],
}

function screenUnderTest() {
  return (
    <I18nProvider>
      <StaffDashboardScreen />
    </I18nProvider>
  )
}

beforeEach(() => {
  sessionStorage.clear()
  getStaffAnalytics.mockReset().mockResolvedValue(ANALYTICS)
  getStaffJourneyRouteFilterOptions.mockReset().mockResolvedValue(["BUS_01"])
  listStaffJourneys.mockReset().mockResolvedValue({
    page: 0,
    size: 10,
    totalElements: 1,
    totalPages: 1,
    items: [
      {
        rideId: 42,
        businessDate: "2026-11-12",
        passengerMask: "UP-••••A1B2",
        mode: "BUS",
        routeCode: "BUS_01",
        routeName: "Tuyến 01",
        originStopName: "Ga A",
        destinationStopName: "Ga B",
        boardedAt: "2026-11-12T01:00:00Z",
        alightedAt: "2026-11-12T02:00:00Z",
        durationMinutes: 60,
        fareAmountVnd: 5_700,
        coverageType: "STORED_VALUE",
        journeyStatus: "COMPLETED",
      },
    ],
  })
  getStaffJourney.mockReset().mockImplementation((rideId: number) =>
    Promise.resolve({
      ...DETAIL,
      journey: { ...DETAIL.journey, rideId },
    }),
  )
  getSettlementRuns.mockReset().mockResolvedValue([])
  getSettlementRun.mockReset()
  getStaffExceptionSummary.mockReset().mockResolvedValue({
    TAP_DENIED: 1,
    RIDE_OVERDUE: 1,
    RIDE_EXIT_INFERRED: 0,
    FRAUD_ALERT: 0,
  })
  getStaffExceptionFilterOptions.mockReset().mockResolvedValue({
    kinds: ["TAP_DENIED", "RIDE_OVERDUE"],
    routeCodes: ["BUS_01"],
    stopNames: ["Ga A"],
    details: ["Mã QR đã hết hạn"],
    businessDates: ["2026-11-12"],
  })
  getStaffRouteFilterOptions.mockReset().mockResolvedValue({
    modeCodes: ["BUS"],
    routeCodes: ["BUS_01"],
    routeNames: ["Tuyến 01"],
    businessDates: ["2026-11-12"],
  })
  listStaffRoutes.mockReset().mockResolvedValue({
    page: 0,
    size: 10,
    totalElements: 1,
    totalPages: 1,
    items: [{ routeId: 1, routeCode: "BUS_01", routeName: "Tuyến 01", modeCode: "BUS", rides: 4, fareVnd: 15_450 }],
  })
  getTopBusiestStops.mockReset().mockResolvedValue([{ stopId: 1, stopCode: "A", stopName: "Ga A", taps: 6 }])
  listStaffExceptions.mockReset().mockResolvedValue({
    page: 0,
    size: 10,
    totalElements: 2,
    totalPages: 1,
    items: [
      { kind: "TAP_DENIED", occurredAt: "2026-11-12T03:00:00Z", rideId: null, routeCode: "BUS_01", stopName: "Ga A", deviceSerial: "AFC-01", detail: "Mã QR đã hết hạn" },
      { kind: "RIDE_OVERDUE", occurredAt: "2026-11-12T01:00:00Z", rideId: 80, routeCode: "BUS_01", stopName: "Ga A", deviceSerial: null, detail: null },
    ],
  })
  useAuthStore.setState({
    status: "authenticated",
    user: { userAccountId: "u1", userType: "STAFF", email: "fmc.staff@unipass.vn", roles: [], permissions: ["RIDE:READ"], mustChangePassword: false },
  })
})

describe("operator dashboard", () => {
  const managerPermissions = ["RIDE:READ", "AI:FRAUD_REVIEW"]

  it.each(["TRANSERCO", "METRO"])("does not render a dashboard or request analytics for %s staff", (organizationCode) => {
    useAuthStore.getState().signedIn(aUser({
      userType: "STAFF", organizationCode, roles: ["OPERATOR_STAFF"], permissions: ["GATE:TAP", "AI:FRAUD_REVIEW"],
    }))
    const view = render(<I18nProvider><DashboardPage /></I18nProvider>)
    expect(view.container.childElementCount).toBe(0)
    view.rerender(screenUnderTest())
    expect(view.container.childElementCount).toBe(0)
    expect(getStaffAnalytics).not.toHaveBeenCalled()
  })

  it.each([["TRANSERCO", "BUS"], ["METRO", "METRO"]])("shows %s managers statistics and only the fraud review task", async (organizationCode, mode) => {
    sessionStorage.setItem("unipass.dashboard.filter.v2", JSON.stringify({
      from: "2026-11-01", to: "2026-11-02", mode: mode === "BUS" ? "METRO" : "BUS", routeIds: [99],
    }))
    useAuthStore.getState().signedIn(aUser({
      userType: "STAFF", organizationCode, roles: ["OPERATOR_MANAGER"], permissions: managerPermissions,
    }))
    render(<I18nProvider><DashboardPage /></I18nProvider>)
    expect(screen.getByText("Quản lý vận hành")).toBeTruthy()
    expect(screen.getByRole("tab", { name: /Thống kê/ }).getAttribute("aria-selected")).toBe("true")
    await waitFor(() => expect(getStaffAnalytics).toHaveBeenCalledWith(expect.objectContaining({ mode, routeIds: [] })))
    fireEvent.click(screen.getByRole("tab", { name: /Công việc/ }))
    expect(screen.queryByRole("link", { name: "Cổng soát vé" })).toBeNull()
    expect(screen.getByRole("link", { name: "Cảnh báo gian lận" }).getAttribute("href")).toBe("/fraud-alerts")
  })

  it("keeps filters for the same manager only", async () => {
    function signIn(userAccountId: string) {
      useAuthStore.getState().signedIn(aUser({
        userAccountId, userType: "STAFF", organizationCode: "TRANSERCO", roles: ["OPERATOR_MANAGER"],
        permissions: managerPermissions,
      }))
    }
    signIn("manager-1")
    const first = render(screenUnderTest())
    fireEvent.click(await screen.findByRole("button", { name: "Hôm nay" }))
    fireEvent.click(screen.getByRole("button", { name: /Áp dụng/ }))
    await waitFor(() => expect(getStaffAnalytics).toHaveBeenCalledTimes(2))
    const today = getStaffAnalytics.mock.calls[1][0]
    expect(today.from).toBe(today.to)
    first.unmount()

    signIn("manager-2")
    const second = render(screenUnderTest())
    await waitFor(() => expect(getStaffAnalytics).toHaveBeenCalledTimes(3))
    expect(getStaffAnalytics.mock.calls[2][0]).toEqual(getStaffAnalytics.mock.calls[0][0])
    second.unmount()

    signIn("manager-1")
    render(screenUnderTest())
    await waitFor(() => expect(getStaffAnalytics).toHaveBeenLastCalledWith(today))
  })
})

describe("overview transfers", () => {
  it.each([
    { current: null, prior: 10, count: "20", change: "+10 (+100%)", note: "20% trên chuyến hoàn tất · Dữ liệu mẫu" },
    { current: 30, prior: null, count: "30", change: "+15 (+100%) · So sánh ước tính", note: "30% trên chuyến hoàn tất" },
    { current: null, prior: null, count: "40", change: "+20 (+100%)", note: "40% trên chuyến hoàn tất · Dữ liệu mẫu" },
    { current: 0, prior: 1, count: "0", change: "−1 (−100%)", note: "0% trên chuyến hoàn tất" },
    { current: 3, prior: 0, count: "3", change: "+3", note: "3% trên chuyến hoàn tất" },
  ])("fills only explicit nulls with current=$current and previous=$prior", ({ current, prior, count, change, note }) => {
    const data = {
      ...ANALYTICS,
      totals: { ...ANALYTICS.totals, ridesCompleted: 100, intermodalRides: current },
      previous: { ...ANALYTICS.previous, ridesCompleted: 50, intermodalRides: prior },
      byMode: [
        { modeCode: "BUS", modeName: "Xe buýt", rides: 60, fareVnd: 0 },
        { modeCode: "METRO", modeName: "Metro", rides: 40, fareVnd: 0 },
      ],
    }
    render(<I18nProvider><OverviewKpis data={data} /></I18nProvider>)
    const card = within(screen.getByText("Lượt liên thông").closest("div") as HTMLElement)
    expect(card.getByText(count)).toBeTruthy()
    expect(card.getByText(change)).toBeTruthy()
    expect(card.getByText(note)).toBeTruthy()
    expect(card.getByLabelText(/xe buýt và metro trong tối đa 30 phút/)).toBeTruthy()
  })

  it("does not invent transfers for older responses that omit the field", () => {
    const totals = { ...ANALYTICS.totals }
    delete totals.intermodalRides
    render(<I18nProvider><OverviewKpis data={{ ...ANALYTICS, totals }} /></I18nProvider>)
    expect(screen.getByText("—")).toBeTruthy()
    expect(screen.queryByText(/Dữ liệu mẫu/)).toBeNull()
  })
})

describe("StaffDashboardScreen (simplified stats)", () => {
  it("shows overview export control", async () => {
    render(screenUnderTest())
    expect(await screen.findByRole("button", { name: /Xuất/i })).toBeTruthy()
  })

  it("shows three overview KPIs from the server totals", async () => {
    render(screenUnderTest())

    const passengersLabel = await screen.findByText("Lượt khách (quẹt lên)")
    const passengersCard = passengersLabel.closest("div")?.parentElement as HTMLElement
    expect(within(passengersCard).getByText("4")).toBeTruthy()
    const transfers = within(screen.getByText("Lượt liên thông").closest("div") as HTMLElement)
    expect(transfers.getByText("1")).toBeTruthy()
    expect(transfers.getByText("33,3% trên chuyến hoàn tất")).toBeTruthy()
    const faulty = screen.getByText("Hành trình lỗi").closest("div") as HTMLElement
    expect(within(faulty).getByText("2")).toBeTruthy()
    expect(screen.queryByText("42.670 ₫")).toBeNull()
  })

  it("reset refetches overview with the default 7-day filter after a custom period was applied", async () => {
    render(screenUnderTest())
    await screen.findByText("Toàn mạng", { exact: false })
    expect(getStaffAnalytics).toHaveBeenCalledTimes(1)

    fireEvent.click(screen.getByRole("button", { name: "Hôm nay" }))
    fireEvent.click(screen.getByRole("button", { name: /Áp dụng/ }))
    await waitFor(() => expect(getStaffAnalytics).toHaveBeenCalledTimes(2))

    getStaffAnalytics.mockClear()
    fireEvent.click(screen.getByRole("button", { name: "Xóa lọc" }))
    await waitFor(() => expect(getStaffAnalytics).toHaveBeenCalled())
    const lastQuery = getStaffAnalytics.mock.calls.at(-1)?.[0] as { from: string; to: string; mode?: string; routeIds?: number[] }
    expect(lastQuery.mode ?? "ALL").toBe("ALL")
    expect(lastQuery.routeIds ?? []).toEqual([])
    expect(lastQuery.from <= lastQuery.to).toBe(true)
  })

  it("disables reset at the default 7-day filter with no pending edits", async () => {
    render(screenUnderTest())
    await screen.findByText("Toàn mạng", { exact: false })
    expect((screen.getByRole("button", { name: "Xóa lọc" }) as HTMLButtonElement).disabled).toBe(true)
    fireEvent.click(screen.getByRole("button", { name: "Hôm nay" }))
    expect((screen.getByRole("button", { name: "Xóa lọc" }) as HTMLButtonElement).disabled).toBe(false)
    fireEvent.click(screen.getByRole("button", { name: "Xóa lọc" }))
    expect(screen.getByText("Lượt khách (quẹt lên)")).toBeTruthy()
    expect(getStaffAnalytics).toHaveBeenCalledTimes(1)
  })

  it("waits for Apply before refetching analytics", async () => {
    render(screenUnderTest())
    await screen.findByText("Toàn mạng", { exact: false })
    expect(getStaffAnalytics).toHaveBeenCalledTimes(1)
    const apply = screen.getByRole("button", { name: /Áp dụng/ }) as HTMLButtonElement
    expect(apply.disabled).toBe(true)

    fireEvent.click(screen.getByRole("button", { name: "Hôm nay" }))
    expect(apply.disabled).toBe(false)
    fireEvent.click(apply)

    await waitFor(() => expect(getStaffAnalytics).toHaveBeenCalledTimes(2))
  })

  it.each([
    ["BUS", "Xe buýt (TRANSERCO)", "Xe buýt"],
    ["METRO", "Metro (METRO)", "Metro"],
  ])("locks mode and hides the mode share chart and table for %s operator staff", async (scopeCode, scopeLabel, modeName) => {
    getStaffAnalytics.mockResolvedValue({
      ...ANALYTICS,
      scopeCode,
      scopeLabel,
      modeFilterAllowed: false,
      byMode: [{ ...ANALYTICS.byMode[0], modeCode: scopeCode, modeName }],
    })
    render(screenUnderTest())
    await screen.findByText(scopeLabel, { exact: false })

    const transfers = within(screen.getByText("Lượt liên thông").closest("div") as HTMLElement)
    expect(transfers.getByText("—")).toBeTruthy()
    expect(transfers.getByLabelText(/Chưa có dữ liệu liên thông/)).toBeTruthy()
    expect(transfers.queryByText(/Dữ liệu mẫu/)).toBeNull()
    expect(screen.queryByRole("radio", { name: "Metro" })).toBeNull()
    expect(screen.queryByRole("img", { name: "Tỷ trọng chuyến hoàn tất" })).toBeNull()
    expect(screen.queryByText("Tỷ trọng lượt khách theo phương tiện")).toBeNull()
    expect(screen.queryByText("Số chuyến hoàn tất theo phương tiện")).toBeNull()
    expect(screen.getByRole("heading", { name: "Chuyến hoàn tất" })).toBeTruthy()
    expect(screen.getByRole("img", { name: "Tỷ trọng theo đối tượng hành khách" })).toBeTruthy()
    expect(screen.queryByText("Chi tiết theo phương tiện")).toBeNull()
    expect(screen.getByText("Chi tiết theo đối tượng hành khách")).toBeTruthy()
  })

  it("keeps the mode share chart and table for network staff filtering to one mode", async () => {
    getStaffAnalytics.mockResolvedValue({ ...ANALYTICS, scopeCode: "BUS", scopeLabel: "Xe buýt" })
    render(screenUnderTest())

    expect(await screen.findByRole("img", { name: "Tỷ trọng chuyến hoàn tất" })).toBeTruthy()
    expect(screen.getByText("Tỷ trọng lượt khách theo phương tiện")).toBeTruthy()
    expect(screen.getByText("Số chuyến hoàn tất theo phương tiện")).toBeTruthy()
    expect(screen.getByText("Chi tiết theo phương tiện")).toBeTruthy()
  })

  it("reloads overview once on return from either tab using the applied filter, not pending edits", async () => {
    render(screenUnderTest())
    await screen.findByText("Lượt khách (quẹt lên)")
    expect(getStaffAnalytics).toHaveBeenCalledTimes(1)
    const applied = getStaffAnalytics.mock.calls[0][0]

    fireEvent.click(screen.getByRole("tab", { name: "Tuyến và ga" }))
    await screen.findByText("BUS_01")
    expect(getStaffAnalytics).toHaveBeenCalledTimes(1)
    fireEvent.click(screen.getByRole("tab", { name: "Tổng quan" }))
    await waitFor(() => expect(getStaffAnalytics).toHaveBeenCalledTimes(2))
    expect(getStaffAnalytics).toHaveBeenLastCalledWith(applied)

    fireEvent.click(screen.getByRole("tab", { name: "Ngoại lệ" }))
    await screen.findByText("2 kết quả")
    fireEvent.click(screen.getByRole("button", { name: "Hôm nay" }))
    expect(getStaffAnalytics).toHaveBeenCalledTimes(2)
    getStaffAnalytics.mockResolvedValueOnce({ ...ANALYTICS, totals: { ...ANALYTICS.totals, tapIn: 93 } })
    fireEvent.click(screen.getByRole("tab", { name: "Tổng quan" }))
    expect(await screen.findByText("93")).toBeTruthy()
    expect(getStaffAnalytics).toHaveBeenCalledTimes(3)
    expect(getStaffAnalytics).toHaveBeenLastCalledWith(applied)
  })

  it("loads the exceptions chart, list and filter options once each, then opens ride detail from a row", async () => {
    render(<StrictMode>{screenUnderTest()}</StrictMode>)
    await screen.findByText("Toàn mạng", { exact: false })
    expect(getStaffAnalytics).toHaveBeenCalledTimes(1)
    fireEvent.click(screen.getByRole("tab", { name: "Ngoại lệ" }))

    expect(await screen.findByText("2 kết quả")).toBeTruthy()
    expect(await screen.findByRole("img", { name: "Tỷ trọng ngoại lệ theo loại" })).toBeTruthy()
    expect(screen.getAllByText("1 · 50%")).toHaveLength(2)
    expect(listStaffExceptions).toHaveBeenCalledTimes(1)
    expect(getStaffExceptionSummary).toHaveBeenCalledTimes(1)
    expect(getStaffExceptionFilterOptions).toHaveBeenCalledTimes(1)
    expect(getStaffExceptionSummary.mock.calls[0][0]).toEqual(listStaffExceptions.mock.calls[0][0])

    fireEvent.click(screen.getByRole("row", { name: /Quá hạn chưa quẹt xuống/ }))
    const viewRide = await screen.findByRole("button", { name: "Xem chuyến đi" })
    expect(listStaffExceptions).toHaveBeenCalledTimes(1)
    expect(getStaffJourney).not.toHaveBeenCalled()
    fireEvent.click(viewRide)
    expect(await screen.findByText("Chi tiết chuyến đi")).toBeTruthy()
    expect(getStaffJourney).toHaveBeenCalledWith(80)
  }, 30_000)

  it("keeps the exceptions table usable when the summary fails and only reloads the rows on sort", async () => {
    getStaffExceptionSummary.mockRejectedValueOnce(new Error("down"))
    render(screenUnderTest())
    await screen.findByText("Toàn mạng", { exact: false })
    fireEvent.click(screen.getByRole("tab", { name: "Ngoại lệ" }))

    expect(await screen.findByText("Không tải được dữ liệu. Hãy thử lại.")).toBeTruthy()
    await screen.findByText("Mã QR đã hết hạn")
    fireEvent.click(screen.getByRole("columnheader", { name: /Loại ngoại lệ/ }))
    await waitFor(() => expect(listStaffExceptions).toHaveBeenCalledTimes(2))
    expect(listStaffExceptions.mock.calls[1][1]).toMatchObject({ sortBy: "kind" })
    expect(getStaffExceptionSummary).toHaveBeenCalledTimes(1)
    expect(getStaffExceptionFilterOptions).toHaveBeenCalledTimes(1)
  })

  it("drills from passenger group to journeys and ride detail", async () => {
    render(screenUnderTest())
    await screen.findByText("Chi tiết theo đối tượng hành khách", { exact: false })
    fireEvent.click(screen.getByText("Hộ nghèo"))

    expect(await screen.findByText("Chuyến đi — Hộ nghèo")).toBeTruthy()
    await waitFor(() => expect(listStaffJourneys).toHaveBeenCalled())
    const options = listStaffJourneys.mock.calls.at(-1)?.[4] as { passengerGroup?: string }
    expect(options.passengerGroup).toBe("FREE_POOR")

    fireEvent.click(await screen.findByText("UP-••••A1B2"))
    expect(await screen.findByText("Chi tiết chuyến đi")).toBeTruthy()
    expect(screen.getByText("Chuyến đi — Hộ nghèo")).toBeTruthy()
    expect(getStaffJourney).toHaveBeenCalledWith(42)
    expect(await screen.findByText("Cước ghi nhận")).toBeTruthy()
    expect(screen.getByText("Đã giữ khi lên xe")).toBeTruthy()
    const dialog = screen.getByRole("dialog", { name: "Chi tiết chuyến đi" })
    fireEvent.click(within(dialog).getByText("Đóng"))
    getStaffJourney.mockRejectedValueOnce(new Error("unavailable"))
    fireEvent.click(screen.getByText("UP-••••A1B2"))
    expect(await screen.findByText("Không tải được dữ liệu. Hãy thử lại.")).toBeTruthy()
    expect(getStaffJourney).toHaveBeenCalledTimes(2)
    expect(listStaffJourneys).toHaveBeenCalledTimes(1)
    expect(getStaffJourneyRouteFilterOptions).toHaveBeenCalledTimes(1)
    fireEvent.click(within(screen.getByRole("dialog", { name: "Chi tiết chuyến đi" })).getByText("Đóng"))
    fireEvent.click(within(screen.getByRole("dialog")).getByRole("button", { name: /close/i }))
    // Reopen before Ant Design finishes the close animation.
    fireEvent.click(screen.getByText("Hộ nghèo"))
    await waitFor(() => expect(listStaffJourneys).toHaveBeenCalledTimes(2))
    expect(getStaffJourneyRouteFilterOptions).toHaveBeenCalledTimes(2)
  }, 30_000)

  it("routes tab loads paged routes and top stops from the API", async () => {
    render(screenUnderTest())
    await screen.findByText("Toàn mạng", { exact: false })
    fireEvent.click(screen.getByRole("tab", { name: "Tuyến và ga" }))

    await waitFor(() => expect(listStaffRoutes).toHaveBeenCalled())
    expect(await screen.findByText("BUS_01")).toBeTruthy()
    await waitFor(() => expect(getTopBusiestStops).toHaveBeenCalled())
    expect(screen.getByRole("button", { name: /Xuất/ })).toBeTruthy()
  })

  it("accountant role sees operational tabs without fare KPIs", async () => {
    useAuthStore.setState({
      status: "authenticated",
      user: {
        userAccountId: "u2",
        userType: "STAFF",
        email: "acc@unipass.vn",
        roles: ["OPERATOR_ACCOUNTANT"],
        permissions: ["SETTLEMENT:READ", "RIDE:READ"],
        mustChangePassword: false,
      },
    })
    render(screenUnderTest())
    await screen.findByRole("tab", { name: "Tổng quan" })

    expect(screen.queryByRole("tab", { name: "Doanh thu và bù trừ" })).toBeNull()
    expect(screen.getByRole("tab", { name: "Ngoại lệ" })).toBeTruthy()
    expect(screen.queryByText("42.670 ₫")).toBeNull()
  })

  it("shows an error instead of empty charts when analytics fail", async () => {
    getStaffAnalytics.mockRejectedValue(new Error("down"))
    render(screenUnderTest())

    expect(await screen.findByText("Không tải được dữ liệu. Hãy thử lại.")).toBeTruthy()
  })
})
