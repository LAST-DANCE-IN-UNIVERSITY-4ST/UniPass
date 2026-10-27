import { beforeEach, describe, expect, it, vi } from "vitest"
import { ApiError } from "../../../src/lib/api/apiClient"
import {
  getRoute,
  getStop,
  listAfcDevices,
  listRoutes,
  listStops,
  listVariantStops,
} from "../../../src/services/networkService"
import { fail, installFakeApi, ok } from "../../support/fakeApi"

const emptyPage = {
  page: 1,
  size: 10,
  totalElements: 0,
  totalPages: 0,
  items: [] as unknown[],
}

describe("networkService (UNI-51 paging)", () => {
  beforeEach(() => {
    vi.unstubAllGlobals()
    process.env.NEXT_PUBLIC_API_BASE_PATH = "/api/v1"
  })

  it("U1 listRoutes sends page and size and returns items", async () => {
    // Given — UNI-51 Q3
    const calls = installFakeApi({
      "GET /api/v1/routes?page=1&size=10": ok({
        page: 1,
        size: 10,
        totalElements: 2,
        totalPages: 1,
        items: [
          { routeCode: "BUS_01", routeName: "Bus demo", modeId: 1 },
          { routeCode: "METRO_2A", routeName: "Cat Linh – Ha Dong", modeId: 2 },
        ],
      }),
    })

    // When
    const page = await listRoutes({ page: 1, size: 10 })

    // Then
    expect(page.items.map((r) => r.routeCode)).toEqual(["BUS_01", "METRO_2A"])
    expect(calls[0]?.url).toContain("page=1")
    expect(calls[0]?.url).toContain("size=10")
  })

  it("U2 listStops passes q in query string", async () => {
    // Given — UNI-51 Q3
    const calls = installFakeApi({
      "GET /api/v1/stops?q=M2A_02&page=1&size=10": ok({
        ...emptyPage,
        totalElements: 1,
        totalPages: 1,
        items: [{ stopCode: "M2A_02", stopName: "La Thanh", zoneCode: "RING1" }],
      }),
    })

    // When
    const page = await listStops({ q: "M2A_02", page: 1, size: 10 })

    // Then
    expect(page.items[0]?.zoneCode).toBe("RING1")
    expect(calls[0]?.url).toContain("q=M2A_02")
  })

  it("U3 listAfcDevices returns deviceSerial from items", async () => {
    installFakeApi({
      "GET /api/v1/afc-devices?page=1&size=10": ok({
        ...emptyPage,
        totalElements: 1,
        totalPages: 1,
        items: [{ deviceSerial: "GATE-M2A-01", deviceType: "GATE" }],
      }),
    })
    const page = await listAfcDevices({ page: 1, size: 10 })
    expect(page.items[0]?.deviceSerial).toBe("GATE-M2A-01")
  })

  it("U4 listVariantStops keeps cumulativeDistanceM 700 from API", async () => {
    // 04 §1 / UNI-15 — do not recompute
    installFakeApi({
      "GET /api/v1/routes/METRO_2A/variants/OUT/stops?page=1&size=10": ok({
        page: 1,
        size: 10,
        totalElements: 3,
        totalPages: 1,
        items: [
          { seqNo: 1, stopCode: "M2A_01", cumulativeDistanceM: 0, zoneCode: "RING1" },
          { seqNo: 2, stopCode: "M2A_02", cumulativeDistanceM: 700, zoneCode: "RING1" },
          { seqNo: 12, stopCode: "M2A_12", cumulativeDistanceM: 12500, zoneCode: "OUTSIDE" },
        ],
      }),
    })
    const page = await listVariantStops("METRO_2A", "OUT", { page: 1, size: 10 })
    expect(page.items[1]?.cumulativeDistanceM).toBe(700)
    expect(page.items[2]?.cumulativeDistanceM).toBe(12500)
  })

  it("U8 getRoute returns one route by code", async () => {
    installFakeApi({
      "GET /api/v1/routes/METRO_2A": ok({
        routeCode: "METRO_2A",
        organizationCode: "METRO_HN",
        modeId: 2,
      }),
    })
    const row = await getRoute("METRO_2A")
    expect(row.routeCode).toBe("METRO_2A")
  })

  it("U9 getStop returns zoneCode RING1", async () => {
    installFakeApi({
      "GET /api/v1/stops/M2A_02": ok({ stopCode: "M2A_02", zoneCode: "RING1" }),
    })
    const row = await getStop("M2A_02")
    expect(row.zoneCode).toBe("RING1")
  })

  it("U10 getRoute unknown code throws ApiError 404", async () => {
    installFakeApi({
      "GET /api/v1/routes/NOPE": fail(404, "Không tìm thấy tuyến"),
    })
    await expect(getRoute("NOPE")).rejects.toMatchObject({ status: 404 } satisfies Partial<ApiError>)
  })
})
