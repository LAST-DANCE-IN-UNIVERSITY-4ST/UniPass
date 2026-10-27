import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { GatePrepareForm } from "../../../src/features/network/components/GatePrepareForm"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { useAuthStore } from "../../../src/stores/authStore"
import { aUser, installFakeApi, ok, type RecordedCall } from "../../support/fakeApi"

vi.mock("next/navigation", () => ({
  usePathname: () => "/gate",
  useRouter: () => ({ replace: vi.fn(), push: vi.fn(), prefetch: vi.fn() }),
}))

function pageOf<T>(items: T[]) {
  return { page: 1, size: 50, totalElements: items.length, totalPages: 1, items }
}

const seedApis = {
  "GET /api/v1/routes?page=1&size=50": ok(
    pageOf([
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
    ]),
  ),
  "GET /api/v1/stops?page=1&size=50": ok(
    pageOf([
      { stopId: 1, stopCode: "M2A_01", stopName: "Cát Linh", zoneCode: "RING1", status: "ACTIVE" },
    ]),
  ),
  "GET /api/v1/afc-devices?page=1&size=50": ok(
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
}

describe("GatePrepareForm", () => {
  beforeEach(() => {
    vi.unstubAllGlobals()
    process.env.NEXT_PUBLIC_API_BASE_PATH = "/api/v1"
  })

  it("T8 shows selected route stop device and never calls a tap endpoint", async () => {
    const calls: RecordedCall[] = installFakeApi(seedApis)
    useAuthStore.getState().signedIn(aUser({ userType: "STAFF" }))
    render(
      <I18nProvider>
        <GatePrepareForm />
      </I18nProvider>,
    )
    await screen.findByText("Chuẩn bị cổng soát vé")

    fireEvent.mouseDown(screen.getByRole("combobox", { name: "Chọn tuyến" }))
    fireEvent.click(await screen.findByText("METRO_2A — Cat Linh – Ha Dong"))
    fireEvent.mouseDown(screen.getByRole("combobox", { name: "Chọn điểm dừng" }))
    fireEvent.click(await screen.findByText("M2A_01 — Cát Linh (RING1)"))
    fireEvent.mouseDown(screen.getByRole("combobox", { name: "Chọn thiết bị AFC" }))
    fireEvent.click(await screen.findByText("GATE-M2A-01 — GATE"))

    await waitFor(() => {
      expect(screen.getAllByText("METRO_2A").length).toBeGreaterThan(0)
      expect(screen.getAllByText("GATE-M2A-01").length).toBeGreaterThan(0)
    })
    expect(screen.getByText(/Chưa gọi API quẹt/)).toBeTruthy()
    expect(calls.every((call) => !call.url.includes("/taps") && call.method === "GET")).toBe(true)
  })
})
