import { fireEvent, render, screen, waitFor, within } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { StaffDashboardScreen } from "../../../src/features/dashboard/components/StaffDashboardScreen"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { useAuthStore } from "../../../src/stores/authStore"
import type { StaffAnalytics, StaffJourney, StaffJourneyDetail } from "../../../src/types/dashboard"

const getStaffAnalytics = vi.fn()
const listStaffJourneys = vi.fn()
const getStaffJourney = vi.fn()
const listStaffTapEvents = vi.fn()
const listStaffExceptions = vi.fn()
vi.mock("../../../src/services/dashboardService", () => ({
  getStaffAnalytics: (...args: unknown[]) => getStaffAnalytics(...args),
  listStaffJourneys: (...args: unknown[]) => listStaffJourneys(...args),
  getStaffJourney: (...args: unknown[]) => getStaffJourney(...args),
  listStaffTapEvents: (...args: unknown[]) => listStaffTapEvents(...args),
  listStaffExceptions: (...args: unknown[]) => listStaffExceptions(...args),
}))
vi.mock("../../../src/services/networkCatalogService", () => ({
  listRoutes: async () => [
    { routeId: 1, routeCode: "BUS_01", routeName: "Tuyến 01", modeId: 1, routeKind: "BUS_CITY", isSubsidized: false, status: "ACTIVE" },
    { routeId: 2, routeCode: "METRO_2A", routeName: "Metro 2A", modeId: 2, routeKind: "METRO_LINE", isSubsidized: false, status: "ACTIVE" },
  ],
  listStops: async () => [],
  listDevices: async () => [],
  fetchRouteStopSequence: async () => ({ routeId: 1, routeCode: "BUS_01", routeName: "Tuyến 01", routeVariantId: 1, directionCode: "OUT", stops: [] }),
}))

// The figures of TEST.md T90: 4 taps in, 3 out, 1 refused; 3 completed, 1 in progress, 1 overdue, 1 closed by the system; 42,670 fare.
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
  totals: { tapIn: 4, tapOut: 3, tapDenied: 1, ridesCompleted: 3, ridesInProgress: 1, ridesOverdue: 1, ridesInferred: 1, eligibleRides: 5, totalFareVnd: 42_670 },
  previous: { tapIn: 2, tapOut: 2, tapDenied: 0, ridesCompleted: 2, ridesInProgress: 0, ridesOverdue: 0, ridesInferred: 0, eligibleRides: 2, totalFareVnd: 20_000 },
  trend: [{ bucket: "2026-11-12", tapIn: 3, tapOut: 2 }],
  heatmap: [{ weekday: 3, hour: 8, taps: 3 }],
  topStopsIn: [{ stopId: 1, stopCode: "A", stopName: "Ga A", taps: 3 }],
  topStopsOut: [{ stopId: 2, stopCode: "B", stopName: "Ga B", taps: 3 }],
  byMode: [{ modeCode: "BUS", modeName: "Xe buýt", rides: 4, fareVnd: 15_450 }],
  topRoutes: [{ routeId: 1, routeCode: "BUS_01", routeName: "Tuyến 01", modeCode: "BUS", rides: 4, fareVnd: 15_450 }],
  topPairs: [{ originName: "Ga A", destinationName: "Ga B", rides: 2 }],
}

const JOURNEY: StaffJourney = {
  rideId: 77,
  businessDate: "2026-11-12",
  passengerMask: "UP-••••1A2B",
  mode: "BUS",
  routeCode: "BUS_01",
  routeName: "Tuyến 01",
  originStopName: "Ga A",
  destinationStopName: "Ga B",
  boardedAt: "2026-11-12T01:00:00Z",
  alightedAt: "2026-11-12T01:20:00Z",
  durationMinutes: 20,
  fareAmountVnd: 5_700,
  coverageType: "STORED_VALUE",
  journeyStatus: "COMPLETED",
}

const DETAIL: StaffJourneyDetail = {
  journey: JOURNEY,
  heldAmountVnd: 9_750,
  releasedAmountVnd: 4_050,
  distanceM: 6_000,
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
  getStaffAnalytics.mockReset().mockResolvedValue(ANALYTICS)
  listStaffJourneys.mockReset().mockResolvedValue({ page: 0, size: 10, totalElements: 1, totalPages: 1, items: [JOURNEY] })
  getStaffJourney.mockReset().mockResolvedValue(DETAIL)
  listStaffTapEvents.mockReset().mockResolvedValue({ page: 0, size: 10, totalElements: 0, totalPages: 0, items: [] })
  listStaffExceptions.mockReset().mockResolvedValue([
    { kind: "TAP_DENIED", occurredAt: "2026-11-12T03:00:00Z", rideId: null, routeCode: "BUS_01", stopName: "Ga A", deviceSerial: "AFC-01", detail: "Mã QR đã hết hạn" },
    { kind: "RIDE_OVERDUE", occurredAt: "2026-11-12T01:00:00Z", rideId: 80, routeCode: "BUS_01", stopName: "Ga A", deviceSerial: null, detail: null },
  ])
  useAuthStore.setState({
    status: "authenticated",
    user: { userAccountId: "u1", userType: "STAFF", email: "fmc.staff@unipass.vn", roles: [], permissions: ["RIDE:READ"], mustChangePassword: false },
  })
})

describe("StaffDashboardScreen (UNI-89 SPECS 4.11)", () => {
  it("T100 shows the eight figures the server counted, each by ride or by tap as defined", async () => {
    render(screenUnderTest())

    expect(await screen.findByText("42.670 ₫")).toBeTruthy()
    expect(screen.getByText("60%")).toBeTruthy()
    expect(screen.getByText("Hệ thống tự đóng chuyến: 1")).toBeTruthy()
    expect(screen.getByText("Trên 5 chuyến có thể đánh giá")).toBeTruthy()
    const denied = screen.getByText("Quẹt bị từ chối").closest("div") as HTMLElement
    expect(within(denied).getByText("1")).toBeTruthy()
  })

  it("T101 each figure is compared with the period before, as the two integers subtracted", async () => {
    render(screenUnderTest())

    expect(await screen.findByText("+2 (+100%)")).toBeTruthy()
    expect(screen.getByText("+22.670 ₫")).toBeTruthy()
  })

  it("T102 nothing is asked again until Apply: choosing Today only enables the button, pressing it asks for that day", async () => {
    render(screenUnderTest())
    await screen.findByText("42.670 ₫")
    expect(getStaffAnalytics).toHaveBeenCalledTimes(1)
    const apply = screen.getByRole("button", { name: /Áp dụng/ }) as HTMLButtonElement
    expect(apply.disabled).toBe(true)

    fireEvent.click(screen.getByRole("button", { name: "Hôm nay" }))
    expect(getStaffAnalytics).toHaveBeenCalledTimes(1)
    expect(apply.disabled).toBe(false)
    fireEvent.click(apply)

    await waitFor(() => expect(getStaffAnalytics).toHaveBeenCalledTimes(2))
    const query = getStaffAnalytics.mock.calls[1][0] as { from: string; to: string }
    expect(query.from).toBe(query.to)
  })

  it("T103 staff of one operator are locked to their mode: the mode switch is not offered", async () => {
    getStaffAnalytics.mockResolvedValue({ ...ANALYTICS, scopeCode: "BUS", scopeLabel: "Xe buýt (TRANSERCO)", modeFilterAllowed: false })
    render(screenUnderTest())
    await screen.findByText("Xe buýt (TRANSERCO)", { exact: false })

    expect(screen.queryByRole("radio", { name: "Metro" })).toBeNull()
  })

  it("T104 the stop filter needs exactly one route", async () => {
    render(screenUnderTest())
    await screen.findByText("42.670 ₫")

    expect(screen.getByText("Chọn đúng một tuyến để lọc theo ga")).toBeTruthy()
  })

  it("T105 the rides tab lists the ride with a masked passenger and its status; View opens the detail with the held, released and recorded fare", async () => {
    render(screenUnderTest())
    await screen.findByText("42.670 ₫")
    fireEvent.click(screen.getByRole("tab", { name: "Chuyến đi" }))

    expect(await screen.findByText("UP-••••1A2B")).toBeTruthy()
    fireEvent.click(screen.getByRole("button", { name: "Xem" }))

    expect(await screen.findByText("Chi tiết chuyến đi")).toBeTruthy()
    expect(await screen.findByText("9.750 ₫")).toBeTruthy()
    expect(screen.getByText("4.050 ₫")).toBeTruthy()
    expect(getStaffJourney).toHaveBeenCalledWith(77)
  })

  it("T106 the to-check tab lists the refused tap with its reason and the overdue ride, read only", async () => {
    render(screenUnderTest())
    await screen.findByText("42.670 ₫")
    fireEvent.click(screen.getByRole("tab", { name: "Cần kiểm tra" }))

    expect(await screen.findByText("Mã QR đã hết hạn", { exact: false })).toBeTruthy()
    expect(screen.getAllByText("Quá hạn chưa quẹt xuống").length).toBeGreaterThan(0)
    const panel = screen.getByRole("tabpanel", { name: "Cần kiểm tra" })
    expect(within(panel).queryByRole("button", { name: /Xóa|Sửa|Xử lý|Gán/ })).toBeNull()
  })

  it("T108 the taps tab lists an accepted tap and a refused one with its reason, the two ids not clashing", async () => {
    listStaffTapEvents.mockResolvedValue({
      page: 0,
      size: 10,
      totalElements: 2,
      totalPages: 1,
      items: [
        { source: "ATTEMPT", tapEventId: 1, tapType: "IN", tappedAt: "2026-11-12T03:00:00Z", resultCode: "INSUFFICIENT_BALANCE", denyReason: "Số dư ví không đủ", offline: false, routeCode: "BUS_01", stopName: "Ga A", deviceSerial: "AFC-01" },
        { source: "EVENT", tapEventId: 1, tapType: "IN", tappedAt: "2026-11-12T01:00:00Z", resultCode: "ALLOW", denyReason: null, offline: false, routeCode: "BUS_01", stopName: "Ga A", deviceSerial: "AFC-01" },
      ],
    })
    render(screenUnderTest())
    await screen.findByText("42.670 ₫")
    fireEvent.click(screen.getByRole("tab", { name: "Giao dịch quẹt" }))

    expect(await screen.findByText("Số dư ví không đủ")).toBeTruthy()
    expect(screen.getAllByText("Chấp nhận").length).toBeGreaterThan(0)
  })

  it("T107 a failed load shows an error, not an empty dashboard", async () => {
    getStaffAnalytics.mockRejectedValue(new Error("down"))
    render(screenUnderTest())

    expect(await screen.findByText("Không tải được dữ liệu. Hãy thử lại.")).toBeTruthy()
  })
})
