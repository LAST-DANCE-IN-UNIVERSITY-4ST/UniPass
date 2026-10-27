import { act, fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { NetworkCatalogView } from "../../../src/features/network/components/NetworkCatalogView"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { useAuthStore } from "../../../src/stores/authStore"
import { aUser, fail, installFakeApi, networkError, ok, type RecordedCall } from "../../support/fakeApi"

vi.mock("next/navigation", () => ({
  usePathname: () => "/network",
  useRouter: () => ({ replace: vi.fn(), push: vi.fn(), prefetch: vi.fn() }),
}))

function pageOf<T>(items: T[], page = 1, size = 10) {
  return {
    page,
    size,
    totalElements: items.length,
    totalPages: items.length === 0 ? 0 : 1,
    items,
  }
}

const routeItems = [
  {
    routeId: 1,
    routeCode: "BUS_01",
    routeName: "Bus demo",
    modeId: 1,
    organizationId: 4,
    organizationCode: "TRANSERCO",
    isSubsidized: true,
    status: "ACTIVE",
  },
  {
    routeId: 2,
    routeCode: "METRO_2A",
    routeName: "Cat Linh – Ha Dong",
    modeId: 2,
    organizationId: 5,
    organizationCode: "METRO_HN",
    isSubsidized: false,
    status: "ACTIVE",
  },
]

function catalogApis(extra: Record<string, ReturnType<typeof ok> | ReturnType<typeof fail>> = {}) {
  return {
    "GET /api/v1/routes?page=1&size=50": ok(pageOf(routeItems, 1, 50)),
    "GET /api/v1/routes?page=1&size=10": ok(pageOf(routeItems)),
    "GET /api/v1/stops?page=1&size=10": ok(
      pageOf([
        { stopId: 2, stopCode: "M2A_02", stopName: "La Thành", zoneCode: "RING1", status: "ACTIVE" },
      ]),
    ),
    "GET /api/v1/afc-devices?page=1&size=10": ok(
      pageOf([
        {
          deviceId: 1,
          deviceSerial: "GATE-M2A-01",
          deviceType: "GATE",
          organizationId: 5,
          organizationCode: "METRO_HN",
          stopId: 1,
          stopCode: "M2A_01",
          status: "ACTIVE",
        },
      ]),
    ),
    ...extra,
  }
}

function renderCatalog() {
  useAuthStore.getState().signedIn(aUser({ userType: "STAFF" }))
  return render(
    <I18nProvider>
      <NetworkCatalogView />
    </I18nProvider>,
  )
}

describe("NetworkCatalogView UNI-51", () => {
  beforeEach(() => {
    vi.unstubAllGlobals()
    vi.useRealTimers()
    process.env.NEXT_PUBLIC_API_BASE_PATH = "/api/v1"
  })

  it("T2 shows BUS_01 and METRO_2A from paged GET /routes", async () => {
    installFakeApi(catalogApis())
    renderCatalog()
    expect(await screen.findByText("BUS_01")).toBeTruthy()
    expect(screen.getByText("METRO_2A")).toBeTruthy()
  })

  it("T9 after 300ms search calls API with q and page=1", async () => {
    // UNI-51 T9 / Q4
    vi.useFakeTimers({ shouldAdvanceTime: true })
    const calls: RecordedCall[] = installFakeApi({
      ...catalogApis(),
      "GET /api/v1/routes?q=METRO&page=1&size=10": ok(
        pageOf([routeItems[1]!]),
      ),
    })
    renderCatalog()
    await screen.findByText("BUS_01")

    fireEvent.change(screen.getByRole("textbox", { name: /Tìm mã hoặc tên tuyến/ }), {
      target: { value: "METRO" },
    })
    const before = calls.filter((c) => c.url.includes("q=METRO")).length
    expect(before).toBe(0)

    await act(async () => {
      vi.advanceTimersByTime(300)
    })

    await waitFor(() => {
      expect(calls.some((c) => c.url.includes("q=METRO") && c.url.includes("page=1"))).toBe(true)
    })
    vi.useRealTimers()
  })

  it("T10 changing page calls API immediately", async () => {
    // UNI-51 T10 — size change resets to page 1; use a second page reply
    const calls: RecordedCall[] = installFakeApi({
      ...catalogApis({
        "GET /api/v1/routes?page=1&size=10": ok({
          page: 1,
          size: 10,
          totalElements: 12,
          totalPages: 2,
          items: routeItems,
        }),
        "GET /api/v1/routes?page=2&size=10": ok({
          page: 2,
          size: 10,
          totalElements: 12,
          totalPages: 2,
          items: [routeItems[0]!],
        }),
      }),
    })
    renderCatalog()
    await screen.findByText("BUS_01")
    const before = calls.length

    // Ant Design pagination next
    const next = document.querySelector(".ant-pagination-next")
    expect(next).toBeTruthy()
    fireEvent.click(next!)

    await waitFor(() => {
      expect(calls.some((c) => c.url.includes("page=2"))).toBe(true)
      expect(calls.length).toBeGreaterThan(before)
    })
  })

  it("T11 exact lookup drawer still works separately from list search", async () => {
    // UNI-51 T11 / Q6 a
    installFakeApi({
      ...catalogApis(),
      "GET /api/v1/routes/METRO_2A": ok(routeItems[1]),
    })
    renderCatalog()
    await screen.findByText("BUS_01")
    expect(screen.getByRole("button", { name: "Tra cứu" })).toBeTruthy()
    fireEvent.click(screen.getByText("METRO_2A"))
    expect(await screen.findByText("Chi tiết tuyến")).toBeTruthy()
  })

  it("T6 shows network i18n when fetch drops", async () => {
    installFakeApi({
      "GET /api/v1/routes?page=1&size=50": networkError,
      "GET /api/v1/routes?page=1&size=10": networkError,
    })
    renderCatalog()
    expect(
      await screen.findByText("Không kết nối được máy chủ. Vui lòng thử lại sau."),
    ).toBeTruthy()
  })
})
