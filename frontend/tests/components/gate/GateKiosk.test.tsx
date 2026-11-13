import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { GateKiosk } from "../../../src/features/gate/components/GateKiosk"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { useAuthStore } from "../../../src/stores/authStore"
import type { TapRequestDto, TapResponseDto } from "../../../src/types/tap"

const processTap = vi.fn<(body: TapRequestDto) => Promise<TapResponseDto>>()
vi.mock("../../../src/services/tapService", () => ({ processTap: (body: TapRequestDto) => processTap(body) }))
vi.mock("../../../src/features/gate/lib/beep", () => ({ playBeep: vi.fn() }))
vi.mock("../../../src/features/gate/components/RouteStopDiagramModal", () => ({ RouteStopDiagramModal: () => null }))
vi.mock("../../../src/services/networkCatalogService", () => ({
  listRoutes: async () => [{ routeId: 1, routeCode: "BUS_01", routeName: "Tuyến 01", modeId: 1, routeKind: "BUS_CITY", isSubsidized: false, status: "ACTIVE" }],
  listDevices: async () => [{ deviceId: 10, deviceSerial: "AFC-01", deviceType: "VALIDATOR", stopId: 2, status: "ACTIVE" }],
  fetchRouteStopSequence: async () => ({
    routeId: 1,
    routeCode: "BUS_01",
    routeName: "Tuyến 01",
    routeVariantId: 1,
    directionCode: "OUT",
    stops: [{ seqNo: 1, stopId: 2, stopCode: "S2", stopName: "Trần Nhật Duật", zoneCode: "OUTSIDE", cumulativeDistanceM: 0, segmentDistanceM: 0, latitude: 21, longitude: 105, terminal: false }],
  }),
}))
vi.mock("../../../src/features/gate/components/QrCameraScanner", () => ({
  QrCameraScanner: ({ onScan }: { onScan: (raw: string) => void }) => (
    <div>
      <button type="button" onClick={() => onScan("UP1.PASSENGER.A")}>scan-A</button>
      <button type="button" onClick={() => onScan("UP1.PASSENGER.B")}>scan-B</button>
    </div>
  ),
}))

const ALLOWED_BOARD: TapResponseDto = {
  allowed: true,
  resultCode: "ALLOW",
  denyReason: null,
  tapEventId: 1,
  rideId: 55,
  rideStatus: "OPEN",
  fareAmountVnd: 9_750,
  balanceVnd: 90_250,
  releasedAmountVnd: null,
}

function screenUnderTest() {
  return (
    <I18nProvider>
      <GateKiosk />
    </I18nProvider>
  )
}

beforeEach(() => {
  processTap.mockReset()
  processTap.mockResolvedValue(ALLOWED_BOARD)
  window.localStorage.setItem("unipass.gate.device", JSON.stringify({ routeId: 1, stopId: 2 }))
  useAuthStore.setState({
    status: "authenticated",
    user: { userAccountId: "u1", userType: "STAFF", email: "transerco.staff@unipass.vn", organizationType: "BUS_OPERATOR", roles: [], permissions: ["GATE:TAP"], mustChangePassword: false },
  })
})

describe("GateKiosk (UNI-89 Q18 to Q20)", () => {
  it("T80 the screen says ready, names the place and the device, and starts as an entry gate", async () => {
    render(screenUnderTest())

    expect(await screen.findByText("S2 — Trần Nhật Duật")).toBeTruthy()
    expect(screen.getByText("Sẵn sàng · Đưa mã QR vào")).toBeTruthy()
    expect(screen.getByText(/AFC-01/)).toBeTruthy()
  })

  it("T81 two passengers in a row on the entry gate are both sent as BOARD, nothing flips by itself", async () => {
    render(screenUnderTest())
    fireEvent.click(await screen.findByText("scan-A"))
    await waitFor(() => expect(processTap).toHaveBeenCalledTimes(1))
    fireEvent.click(screen.getByText("scan-B"))
    await waitFor(() => expect(processTap).toHaveBeenCalledTimes(2))

    expect(processTap.mock.calls.map(([body]) => body.direction)).toEqual(["BOARD", "BOARD"])
  })

  it("T82 after the switch to the exit gate the next tap is sent as ALIGHT", async () => {
    render(screenUnderTest())
    await screen.findByText("scan-A")
    fireEvent.click(screen.getByText(/MÁY RA/))
    fireEvent.click(screen.getByText("scan-A"))

    await waitFor(() => expect(processTap).toHaveBeenCalledTimes(1))
    expect(processTap.mock.calls[0][0]).toMatchObject({ direction: "ALIGHT", deviceId: 10, routeId: 1, stopId: 2 })
  })

  it("T83 a successful tap-in pops up the AFC toast with welcome, ticket type and the held amount, never the wallet balance", async () => {
    render(screenUnderTest())
    fireEvent.click(await screen.findByText("scan-A"))

    expect(await screen.findByText("Mời lên xe")).toBeTruthy()
    expect(screen.getAllByText("Vé cự ly").length).toBeGreaterThan(0)
    expect(screen.getByText("9.750 ₫")).toBeTruthy()
    expect(screen.queryByText("90.250 ₫")).toBeNull()
  })

  it("T84 a refused tap shows the refusal and the server's reason", async () => {
    processTap.mockResolvedValue({ ...ALLOWED_BOARD, allowed: false, resultCode: "DENY", denyReason: "Vé hết hạn" })
    render(screenUnderTest())
    fireEvent.click(await screen.findByText("scan-A"))

    expect(await screen.findByText("Từ chối")).toBeTruthy()
    expect(screen.getByText("Vé hết hạn")).toBeTruthy()
  })

  it("T85 the screen goes back to ready by itself after the configured AFC toast window", async () => {
    vi.stubEnv("NEXT_PUBLIC_AFC_TOAST_SECONDS", "5")
    render(screenUnderTest())
    fireEvent.click(await screen.findByText("scan-A"))
    await screen.findByText("Mời lên xe")

    await waitFor(() => expect(screen.getByText("Sẵn sàng · Đưa mã QR vào")).toBeTruthy(), { timeout: 7_500 })
    vi.unstubAllEnvs()
  }, 12_000)

  it("a gate with no saved device asks for the setting and does not offer a scan", async () => {
    window.localStorage.clear()
    render(screenUnderTest())

    expect(await screen.findByText("Cấu hình máy quét", { selector: ".ant-drawer-title" })).toBeTruthy()
    expect(screen.queryByText("scan-A")).toBeNull()
  })
})
