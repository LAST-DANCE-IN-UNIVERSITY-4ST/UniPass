import { expect, test } from "@playwright/test"
import { json, stubPassengerApi } from "./helpers/passengerApi"

/** UNI-80 S3, S13: the old addresses move, and the ride history sends the filters the server reads. */
test.describe("Trips and old addresses", () => {
  test("S3 the old /history address lands on the history tab of /trips", async ({ page }) => {
    await stubPassengerApi(page, {
      "GET /rides/mine": (route) => json(route, { page: 0, size: 10, totalElements: 0, totalPages: 0, items: [] }),
    })

    await page.goto("/history")

    await page.waitForURL(/\/trips\?tab=history/)
    await expect(page.getByPlaceholder("Tìm tuyến hoặc điểm lên, điểm xuống")).toBeVisible()
  })

  test("S3 the old /card address lands on the home page", async ({ page }) => {
    await stubPassengerApi(page, { "GET /fare-media/mine": (route) => json(route, []) })

    await page.goto("/card")

    await page.waitForURL(/\/home$/)
    await expect(page.getByRole("heading", { name: "Trang chủ" })).toBeVisible()
  })

  test("S13 typing a route and choosing Metro send q and mode to /rides/mine", async ({ page }) => {
    const seen = await stubPassengerApi(page, {
      "GET /rides/mine": (route) => json(route, { page: 0, size: 10, totalElements: 0, totalPages: 0, items: [] }),
    })

    await page.goto("/trips?tab=history")
    await page.getByPlaceholder("Tìm tuyến hoặc điểm lên, điểm xuống").fill("cát linh")
    await page.getByText("Metro", { exact: true }).click()

    await expect.poll(() => seen.some((call) => /q=c%C3%A1t\+linh/.test(call) && call.includes("mode=METRO"))).toBe(true)
    await expect(page.getByText("Không có chuyến nào khớp bộ lọc")).toBeVisible()
  })

  test("trips opens history first and refreshes the filtered list on return from search", async ({ page }) => {
    let tripRecorded = false
    const historyRequests: URLSearchParams[] = []
    const ride = {
      rideId: 1,
      mode: "METRO",
      routeCode: "METRO_2A",
      status: "COMPLETED",
      originStopName: "Cát Linh",
      destinationStopName: "Thượng Đình",
      boardedAt: "2026-12-19T10:25:00Z",
      alightedAt: "2026-12-19T10:34:00Z",
      fareAmountVnd: 12000,
      coverageType: "SINGLE_TICKET",
    }
    const seen = await stubPassengerApi(page, {
      "GET /timetables": (route) => json(route, []),
      "GET /rides/mine": (route, url) => {
        historyRequests.push(url.searchParams)
        const items = tripRecorded ? [ride] : []
        return json(route, { page: 0, size: 10, totalElements: items.length, totalPages: tripRecorded ? 1 : 0, items })
      },
    })

    await page.goto("/trips")
    await expect(page.getByRole("heading", { name: "Lịch sử chuyến đi" })).toBeVisible()
    const history = page.getByRole("tab", { name: "Đã đi" })
    const search = page.getByRole("tab", { name: "Tìm chuyến" })
    await expect(page.getByRole("tab")).toHaveText(["Đã đi", "Tìm chuyến"])
    await expect(history).toHaveAttribute("aria-selected", "true")
    await expect(page.getByRole("button", { name: "Tìm chuyến đi" })).toHaveCount(0)
    await expect(page.getByText("Bạn chưa có chuyến đi nào")).toBeVisible()
    expect(historyRequests).toHaveLength(1)
    expect(seen.some((call) => call.startsWith("GET /timetables"))).toBe(false)
    await page.getByText("Metro", { exact: true }).filter({ visible: true }).click()
    await expect(page.getByText("Không có chuyến nào khớp bộ lọc")).toBeVisible()

    const before = historyRequests.length
    await search.click()
    await expect(page).toHaveURL(/\/trips\?tab=search$/)
    await expect(search).toHaveAttribute("aria-selected", "true")
    await expect(page.getByRole("heading", { name: "Lịch sử chuyến đi" })).toBeVisible()
    await expect(page.getByPlaceholder("Tìm tuyến, ga hoặc bến")).toBeVisible()
    await expect.poll(() => seen.some((call) => call.startsWith("GET /timetables"))).toBe(true)
    expect(historyRequests).toHaveLength(before)
    tripRecorded = true
    await history.click()
    await expect(history).toHaveAttribute("aria-selected", "true")
    await expect(page).toHaveURL(/\/trips\?tab=history$/)
    await expect(page.getByText("Thượng Đình", { exact: true })).toBeVisible()
    expect(historyRequests).toHaveLength(before + 1)
    expect(historyRequests.at(-1)?.get("mode")).toBe("METRO")
  })

  test("a direct search link selects the second tab without loading history", async ({ page }) => {
    const seen = await stubPassengerApi(page, {
      "GET /timetables": (route) => json(route, []),
      "GET /rides/mine": (route) => json(route, { page: 0, size: 10, totalElements: 0, totalPages: 0, items: [] }),
    })
    await page.goto("/trips?tab=search")
    await expect(page.getByRole("tab", { name: "Tìm chuyến" })).toHaveAttribute("aria-selected", "true")
    await expect(page.getByPlaceholder("Tìm tuyến, ga hoặc bến")).toBeVisible()
    expect(seen.some((call) => call.startsWith("GET /rides/mine"))).toBe(false)
    await page.getByRole("tab", { name: "Đã đi" }).click()
    await expect(page).toHaveURL(/\/trips\?tab=history$/)
    await expect(page.getByText("Bạn chưa có chuyến đi nào")).toBeVisible()
  })

  test("browser back and forward keep history and route search separate", async ({ page }) => {
    await stubPassengerApi(page, {
      "GET /timetables": (route) => json(route, []),
      "GET /rides/mine": (route) => json(route, { page: 0, size: 10, totalElements: 0, totalPages: 0, items: [] }),
    })
    await page.goto("/trips?tab=history")
    const historyFilter = page.getByPlaceholder("Tìm tuyến hoặc điểm lên, điểm xuống")
    const routeSearch = page.getByPlaceholder("Tìm tuyến, ga hoặc bến")
    await historyFilter.fill("Cát Linh")
    await page.getByRole("tab", { name: "Tìm chuyến" }).click()
    await routeSearch.fill("Gia Lâm")
    await page.goBack()
    await expect(historyFilter).toHaveValue("Cát Linh")
    await page.goForward()
    await expect(routeSearch).toHaveValue("Gia Lâm")
  })

  test("metro shows only outbound trains in the timetable and route details", async ({ page }) => {
    const stations = [
      { stationSlug: "nhon", stationName: "Nhổn" },
      { stationSlug: "minh-khai", stationName: "Minh Khai" },
      { stationSlug: "cau-giay", stationName: "Cầu Giấy" },
    ]
    const line = { lineCode: "3.1", lineName: "Nhổn - Ga Hà Nội", stations, fetchedOn: "2026-11-11" }
    const catalog = { routeId: 3, routeCode: "METRO_3A", routeName: line.lineName, modeId: 2 }
    const outbound = { directionCode: "outbound", destName: "Cầu Giấy", departTime: "05:30", sortOrder: 1 }
    const inbound = { directionCode: "inbound", destName: "Nhổn", departTime: "05:40", sortOrder: 2 }
    await stubPassengerApi(page, {
      "GET /timetables": (route) => json(route, []),
      "GET /routes": (route) => json(route, [catalog]),
      "GET /routes/3/stop-sequence": (route) => json(route, { ...catalog, directionCode: "OUT", stops: [] }),
      "GET /metro-timetables": (route) => json(route, [line]),
      "GET /metro-timetables/3.1/stations/nhon": (route) => json(route, { ...line, ...stations[0], departures: [outbound] }),
      "GET /metro-timetables/3.1/stations/minh-khai": (route) => json(route, {
        ...line, ...stations[1], departures: [inbound, { ...outbound, departTime: "05:45" }],
      }),
      "GET /metro-timetables/3.1/stations/cau-giay": (route) => json(route, { ...line, ...stations[2], departures: [inbound] }),
    })

    await page.goto("/trips?tab=search")
    await page.getByText("Metro", { exact: true }).click()
    await page.getByRole("option", { name: /Ngày mai/ }).click()
    await expect(page.getByRole("button", { name: /^05:30/ })).toBeVisible()
    await expect(page.getByText("Chiều đi · Cầu Giấy", { exact: true })).toBeVisible()
    await expect(page.getByText(/Chiều về/)).toHaveCount(0)

    await page.getByRole("button", { name: "Minh Khai", exact: true }).click()
    await expect(page.getByRole("button", { name: /^05:45/ })).toBeVisible()
    await expect(page.getByText(/Chiều về|05:40/)).toHaveCount(0)
    await page.getByRole("button", { name: "Tối", exact: true }).click()
    await expect(page.getByText("Không có chuyến khớp bộ lọc.")).toBeVisible()
    await page.getByRole("button", { name: "Cả ngày", exact: true }).click()

    await page.getByRole("button", { name: "Cầu Giấy", exact: true }).click()
    await expect(page.getByText("Ga này không có chuyến chiều đi.")).toBeVisible()
    await expect(page.getByText(/Chiều về|05:40/)).toHaveCount(0)

    await page.getByText("Tuyến & bản đồ", { exact: true }).click()
    await page.getByRole("button", { name: "METRO_3A Nhổn - Ga Hà Nội" }).click()
    const dialog = page.getByRole("dialog", { name: "METRO_3A - Nhổn - Ga Hà Nội" })
    await dialog.getByRole("button", { name: "Minh Khai", exact: true }).click()
    await expect(dialog.getByRole("button", { name: /^05:45/ })).toBeVisible()
    await expect(dialog.getByText("Chiều đi · Cầu Giấy", { exact: true })).toBeVisible()
    await expect(dialog.getByText(/Chiều về|05:40/)).toHaveCount(0)
  })

  test("bus details show the itinerary without operating notes from either search view", async ({ page }) => {
    const route = {
      routeCode: "01", routeName: "Gia Lâm – Yên Nghĩa", terminalAName: "Gia Lâm", terminalBName: "Yên Nghĩa",
      terminalAFirst: "05:00", terminalALast: "21:00", tripsPerDay: 1, headwayMinutes: "10–15",
      noticeNumber: "2048/TB-TCT", effectiveFrom: "2026-09-01", sourceUrl: "https://example.com/notice",
    }
    const stops = ["Gia Lâm", "Ga A — Ga B", "Yên Nghĩa"].map((stopName, index) => ({
      stopName, directionCode: "A", stopId: index + 1, stopCode: `S${index}`, seqNo: index + 1,
      latitude: 21.03, longitude: 105.8 + index / 100, cumulativeDistanceM: index * 500, segmentDistanceM: 500,
    }))
    const catalog = { routeId: 1, routeCode: "BUS_01", routeName: "Gia Lâm—Yên Nghĩa", modeId: 1 }
    await stubPassengerApi(page, {
      "GET /timetables": (request) => json(request, [route]),
      "GET /timetables/01": (request) => json(request, {
        ...route, stops, departures: [{ directionCode: "A", vehicleNo: 1, departTime: "23:59", sortOrder: 1 }],
      }),
      "GET /metro-timetables": (request) => json(request, []),
      "GET /routes": (request) => json(request, [catalog]),
      "GET /routes/1/stop-sequence": (request) => json(request, { ...catalog, directionCode: "OUT", stops }),
    })
    const checkDeparture = async () => {
      await page.getByRole("button", { name: /^23:59/ }).click()
      const detail = page.getByRole("dialog", { name: "Chi tiết chuyến", exact: true })
      await expect(detail.getByText("Gia Lâm - Yên Nghĩa", { exact: true })).toBeVisible()
      await expect(detail).not.toContainText(/Nốt xe|Khung giờ|Transerco|Xem thông báo gốc|Nét nối|[–—]/)
      await expect(detail.getByRole("link", { name: "Xem thông báo gốc" })).toHaveCount(0)
      await page.keyboard.press("Escape")
      await expect(detail).toBeHidden()
    }

    await page.goto("/trips?tab=search")
    await expect(page.getByText("05:00 - 21:00", { exact: true })).toBeVisible()
    await expect(page.getByText(/Tần suất 10 - 15 phút/)).toBeVisible()
    await page.getByRole("button", { name: "Xem chi tiết" }).click()
    const map = page.getByRole("dialog")
    await expect(map.getByText("Ga A - Ga B", { exact: true })).toBeVisible()
    await expect(page.getByText(/Nét nối|điểm dừng theo chiều này/)).toHaveCount(0)
    await page.keyboard.press("Escape")
    await expect(map).toBeHidden()
    await checkDeparture()
    await page.getByText("Tuyến & bản đồ", { exact: true }).click()
    await page.getByRole("button", { name: "BUS_01 Gia Lâm - Yên Nghĩa" }).click()
    const line = page.getByRole("dialog", { name: "BUS_01 - Gia Lâm - Yên Nghĩa" })
    await expect(line.getByText("Ga A - Ga B", { exact: true })).toBeVisible()
    await expect(line).not.toContainText(/Biến thể OUT|cự ly tích lũy|Nốt 1|[–—]/)
    await checkDeparture()
  })

  test("reopening the same history row reloads its map without reloading the history", async ({ page }) => {
    const ride = {
      rideId: 71, routeCode: "BUS_01", mode: "BUS", status: "COMPLETED", originStopName: "Ga A",
      routeName: "Ga A – Ga B",
      boardedAt: "2026-12-19T10:25:00Z", alightedAt: "2026-12-19T10:34:00Z", coverageType: "STORED_VALUE",
    }
    const seen = await stubPassengerApi(page, {
      "GET /rides/mine": (route) => json(route, { page: 0, size: 10, totalElements: 1, totalPages: 1, items: [ride] }),
      "GET /routes": (route) => json(route, [{ routeId: 1, routeCode: "BUS_01" }]),
      "GET /routes/1/stop-sequence": (route) => json(route, { stops: [] }),
    })
    await page.goto("/trips?tab=history")
    await expect(page.getByText("Ga A - Ga B", { exact: true })).toBeVisible()
    const mapRequests = () => seen.filter((call) => call === "GET /routes/1/stop-sequence").length
    for (const attempt of [1, 2]) {
      await page.getByRole("button", { name: "Xem chi tiết" }).click()
      const dialog = page.getByRole("dialog", { name: "Chi tiết chuyến đi" })
      await expect(dialog.getByText("#71")).toBeVisible()
      await expect(dialog.getByText("Ga A - Ga B", { exact: true })).toBeVisible()
      await expect.poll(mapRequests).toBe(attempt)
      expect(seen.filter((call) => call.startsWith("GET /rides/mine?"))).toHaveLength(1)
      await dialog.getByRole("button", { name: "Đóng", exact: true }).last().click()
      await expect(dialog).toBeHidden()
    }
  })
})
