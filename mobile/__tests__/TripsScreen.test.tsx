import { beforeEach, describe, expect, it, jest } from "@jest/globals"
import { act, fireEvent, render, screen } from "@testing-library/react-native"
import { TripsScreen } from "../src/features/trips/TripsScreen"
import { I18nProvider, type Locale } from "../src/lib/i18n/i18nContext"
import { listMyRides } from "../src/services/rideService"
import { getMetroStation, getTimetable, listMetroLines, listTimetables } from "../src/services/timetableService"

let mockParams: { tab?: string }
const mockRouter = { setParams: jest.fn((params: { tab: string }) => { mockParams = params }) }
jest.mock("expo-router", () => ({
  useRouter: () => mockRouter,
  useLocalSearchParams: () => mockParams,
}))
jest.mock("react-native-safe-area-context", () => ({ useSafeAreaInsets: () => ({ top: 0, bottom: 0, left: 0, right: 0 }) }))
jest.mock("../src/features/map/MapView", () => ({ MapView: () => null }))
jest.mock("../src/services/rideService", () => ({ listMyRides: jest.fn() }))
jest.mock("../src/services/timetableService", () => ({
  listTimetables: jest.fn(), getTimetable: jest.fn(), listMetroLines: jest.fn(), getMetroStation: jest.fn(),
}))

const trips = (locale: Locale = "vi") => <I18nProvider initialLocale={locale}><TripsScreen /></I18nProvider>

describe("TripsScreen", () => {
  beforeEach(() => {
    jest.clearAllMocks()
    mockParams = {}
    jest.mocked(listMyRides).mockResolvedValue({ page: 0, size: 10, totalElements: 0, totalPages: 0, items: [] })
    jest.mocked(listTimetables).mockResolvedValue([])
  })

  it.each([
    ["vi", 3695, "3,7 km"],
    ["vi", 850, "0,85 km"],
    ["en", 3695, "3.7 km"],
  ] as const)("shows the ride distance in km for %s and %s metres", async (locale, distanceM, expected) => {
    jest.mocked(listMyRides).mockResolvedValueOnce({
      page: 0, size: 10, totalElements: 1, totalPages: 1,
      items: [{
        rideId: 1, routeCode: "BUS_01", routeName: null, mode: "BUS", status: "COMPLETED", distanceM,
        originStopName: "A", originStopCode: null, originLatitude: null, originLongitude: null,
        destinationStopName: "B", destinationStopCode: null, destinationLatitude: null, destinationLongitude: null,
        boardedAt: "2026-11-13T00:42:00Z", alightedAt: "2026-11-13T01:05:00Z",
        fareAmountVnd: 5700, paymentClass: "ELECTRONIC", coverageType: "STORED_VALUE",
      }],
    })
    await render(trips(locale))
    await fireEvent.press(screen.getByText("BUS_01"))
    expect(screen.getByText(expected)).toBeTruthy()
  })

  it("opens history first, loads the timetable on demand and keeps filters when returning", async () => {
    const page = await render(trips())
    expect(screen.getByText("Lịch sử chuyến đi")).toBeTruthy()
    const [history, search] = screen.getAllByRole("tab")
    expect(history).toBe(screen.getByRole("tab", { name: "Đã đi", selected: true }))
    expect(search).toBe(screen.getByRole("tab", { name: "Tìm chuyến", selected: false }))
    expect(listMyRides).toHaveBeenCalledTimes(1)
    expect(listTimetables).not.toHaveBeenCalled()
    await fireEvent.press(screen.getByText("Metro"))
    expect(listMyRides).toHaveBeenLastCalledWith(0, 10, { mode: "METRO" })

    await fireEvent.press(screen.getByRole("tab", { name: "Tìm chuyến" }))
    expect(mockRouter.setParams).toHaveBeenCalledWith({ tab: "search" })
    await page.rerender(trips())
    expect(screen.getByRole("tab", { name: "Tìm chuyến", selected: true })).toBeTruthy()
    expect(screen.getByText("Lịch sử chuyến đi")).toBeTruthy()
    expect(screen.getByLabelText("Tìm tuyến, ga hoặc bến")).toBeTruthy()
    expect(listTimetables).toHaveBeenCalledTimes(1)
    expect(listMyRides).toHaveBeenCalledTimes(2)

    await fireEvent.press(screen.getByRole("tab", { name: "Đã đi" }))
    await page.rerender(trips())
    expect(screen.getByRole("tab", { name: "Đã đi", selected: true })).toBeTruthy()
    expect(listMyRides).toHaveBeenCalledTimes(3)
    expect(listMyRides).toHaveBeenLastCalledWith(0, 10, { mode: "METRO" })
  }, 30_000)

  it("ignores a late error from the history request made before opening search", async () => {
    let rejectFirst!: (reason: Error) => void
    jest.mocked(listMyRides).mockReturnValueOnce(new Promise((_, reject) => { rejectFirst = reject }))
    const page = await render(trips())
    await fireEvent.press(screen.getByRole("tab", { name: "Tìm chuyến" }))
    await page.rerender(trips())
    await fireEvent.press(screen.getByRole("tab", { name: "Đã đi" }))
    await page.rerender(trips())
    expect(listMyRides).toHaveBeenCalledTimes(2)
    expect(screen.getByText("Bạn chưa có chuyến đi nào")).toBeTruthy()
    await act(async () => { rejectFirst(new Error("timeout")) })
    expect(screen.queryByText("Không tải được lịch sử chuyến đi")).toBeNull()
  })

  it("allows a direct search link without requesting history until the user returns", async () => {
    mockParams = { tab: "search" }
    const page = await render(trips("en"))
    expect(screen.getByRole("tab", { name: "Find a trip", selected: true })).toBeTruthy()
    expect(listMyRides).not.toHaveBeenCalled()
    await fireEvent.press(screen.getByRole("tab", { name: "Past rides" }))
    await page.rerender(trips("en"))
    expect(screen.getByText("Trip history")).toBeTruthy()
    expect(listMyRides).toHaveBeenCalledTimes(1)
  })

  it("formats timetable labels and omits duty, service window and notice from the bus detail", async () => {
    mockParams = { tab: "search" }
    const route = {
      routeCode: "01", routeName: "A – B—C", terminalAName: "A", terminalBName: "C",
      terminalALatitude: null, terminalALongitude: null, terminalBLatitude: null, terminalBLongitude: null,
      headwayMinutes: null, terminalAFirst: "05:00", terminalALast: "23:59", terminalBFirst: "05:00", terminalBLast: "23:59",
      tripsPerDay: 1, vehicleCount: 1, effectiveFrom: "2026-01-01", publishedOn: "2026-01-01", noticeNumber: "42", sourceUrl: "",
    }
    jest.mocked(listTimetables).mockResolvedValueOnce([route])
    jest.mocked(getTimetable).mockResolvedValueOnce({
      ...route,
      departures: [{ directionCode: "A", terminalName: "A", vehicleNo: 7, departTime: "23:59", sortOrder: 1 }],
      stops: [],
    })
    await render(trips())
    expect(screen.getByText("A - B - C")).toBeTruthy()
    expect(screen.queryByText(/Nốt/)).toBeNull()
    await fireEvent.press(screen.getByText("23:59"))
    expect(screen.getByText("01 - A - B - C")).toBeTruthy()
    expect(screen.queryByText(/Nốt xe|Khung giờ|Transerco|Xem thông báo gốc/)).toBeNull()
    expect(getTimetable).toHaveBeenCalledTimes(1)
  })

  it("keeps station hours in the picker and frequency in metro detail", async () => {
    mockParams = { tab: "search" }
    const station = { stationSlug: "a", stationName: "A", sortOrder: 1, hoursStart: "05:00", hoursEnd: "23:59", frequencyText: "5–7 min" }
    const line = {
      lineCode: "2A", lineName: "A — B", operatingHoursText: null, status: "ACTIVE", fetchedOn: "2026-01-01",
      sourceUrl: "", stations: [station],
    }
    jest.mocked(listMetroLines).mockResolvedValueOnce([line])
    jest.mocked(getMetroStation).mockResolvedValueOnce({
      ...line, ...station, address: null, dayType: "weekday", hasParking: true, hasElevator: true, hasWc: true, hasWifi: false,
      departures: [{ directionCode: "outbound", departTime: "23:59", originName: "A", destName: "B", sortOrder: 1 }],
    })
    await render(trips("en"))
    await fireEvent.press(screen.getByText("Metro"))
    expect(screen.getByText("05:00 - 23:59")).toBeTruthy()
    await fireEvent.press(screen.getByText("23:59"))
    expect(screen.getByText("2A - A - B")).toBeTruthy()
    expect(screen.getByText("5 - 7 min")).toBeTruthy()
    expect(screen.queryByText("Service window")).toBeNull()
  })

  it("shows only outbound metro trips and never switches to inbound at the terminal", async () => {
    mockParams = { tab: "search" }
    const minhKhai = { stationSlug: "minh-khai", stationName: "Minh Khai", sortOrder: 1, hoursStart: null, hoursEnd: null, frequencyText: null }
    const cauGiay = { ...minhKhai, stationSlug: "cau-giay", stationName: "Cầu Giấy", sortOrder: 2 }
    const line = {
      lineCode: "3.1", lineName: "Nhổn - Cầu Giấy", operatingHoursText: null, status: "ACTIVE",
      fetchedOn: "2026-01-01", sourceUrl: "", stations: [minhKhai, cauGiay],
    }
    const inbound = { directionCode: "inbound", departTime: "23:59", originName: "Cầu Giấy", destName: "Nhổn", sortOrder: 1 } as const
    const outbound = { directionCode: "outbound", departTime: "23:59", originName: "Nhổn", destName: "Cầu Giấy", sortOrder: 2 } as const
    jest.mocked(listMetroLines).mockResolvedValueOnce([line])
    jest.mocked(getMetroStation).mockImplementation(async (_, slug, dayType) => ({
      ...line, ...(slug === "minh-khai" ? minhKhai : cauGiay), dayType, address: null,
      hasParking: false, hasElevator: true, hasWc: true, hasWifi: false,
      departures: slug === "minh-khai" ? [inbound, outbound] : [inbound],
    }))
    await render(trips())
    await fireEvent.press(screen.getByText("Metro"))
    expect(screen.getByText("Chiều đi · Cầu Giấy")).toBeTruthy()
    expect(screen.queryByRole("button", { name: /^Chiều đi/ })).toBeNull()
    expect(screen.queryByText(/^Chiều về/)).toBeNull()
    expect(screen.getByText("Nhổn → Cầu Giấy")).toBeTruthy()
    expect(screen.queryByText("Cầu Giấy → Nhổn")).toBeNull()
    await fireEvent.press(screen.getByText("Sáng"))
    expect(screen.getByText("Không có chuyến khớp bộ lọc.")).toBeTruthy()
    await fireEvent.press(screen.getByText("Cả ngày"))
    expect(screen.getByText("23:59")).toBeTruthy()
    expect(getMetroStation).toHaveBeenCalledTimes(1)
    await fireEvent.press(screen.getByText("Cầu Giấy"))
    expect(screen.getByText("Ga này không có chuyến chiều đi.")).toBeTruthy()
    expect(screen.queryByText(/^Chiều về/)).toBeNull()
    expect(screen.queryByText("23:59")).toBeNull()
    expect(getMetroStation).toHaveBeenCalledTimes(2)
  })
})
