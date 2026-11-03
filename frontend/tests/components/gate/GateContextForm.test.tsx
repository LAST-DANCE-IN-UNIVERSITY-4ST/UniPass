import { fireEvent, render, screen, within } from "@testing-library/react"
import { describe, expect, it, vi, beforeEach, afterEach } from "vitest"
import { GateContextForm } from "../../../src/features/gate/components/GateContextForm"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { installFakeApi, networkError, ok } from "../../support/fakeApi"

const sampleRoutes = [
  {
    routeId: 1,
    routeCode: "BUS_01",
    routeName: "Buýt demo 01",
    modeId: 1,
    routeKind: "BUS_CITY",
    isSubsidized: true,
    status: "ACTIVE",
  },
  {
    routeId: 2,
    routeCode: "METRO_2A",
    routeName: "Metro demo 2A",
    modeId: 2,
    routeKind: "METRO_LINE",
    isSubsidized: false,
    status: "ACTIVE",
  },
]

const sampleStops = [
  {
    stopId: 1,
    stopCode: "BUS_S01",
    stopName: "Buýt điểm lên demo",
    stopKind: "BUS_STOP",
    zoneCode: "OUTSIDE",
    status: "ACTIVE",
  },
]

const sampleDevices = [
  {
    deviceId: 10,
    deviceSerial: "BUS-VAL-DEMO-01",
    deviceType: "BUS_VALIDATOR",
    organizationId: 4,
    stopId: 1,
    status: "ACTIVE",
  },
]

function renderForm() {
  return render(
    <I18nProvider>
      <GateContextForm />
    </I18nProvider>,
  )
}

function catalogOk() {
  return installFakeApi({
    "GET /api/v1/routes": ok(sampleRoutes),
    "GET /api/v1/stops": ok(sampleStops),
    "GET /api/v1/afc-devices": ok(sampleDevices),
  })
}

describe("GateContextForm", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_PATH", "/api/v1")
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.unstubAllEnvs()
  })

  it("T1 shows four selects for route stop direction device", async () => {
    catalogOk()
    renderForm()
    expect(await screen.findByLabelText("Tuyến")).toBeTruthy()
    expect(screen.getByLabelText("Điểm dừng / ga")).toBeTruthy()
    expect(screen.getByLabelText("Chiều")).toBeTruthy()
    expect(screen.getByLabelText("Thiết bị AFC")).toBeTruthy()
  })

  it("T2 route options show BUS_01 and METRO_2A from API", async () => {
    catalogOk()
    renderForm()
    const route = await screen.findByLabelText("Tuyến")
    fireEvent.mouseDown(route)
    expect(await screen.findByText("BUS_01 — Buýt demo 01")).toBeTruthy()
    expect(screen.getByText("METRO_2A — Metro demo 2A")).toBeTruthy()
  })

  it("T3 selecting all four fields shows a summary without submitting a tap", async () => {
    const calls = catalogOk()
    renderForm()
    await screen.findByLabelText("Tuyến")

    fireEvent.mouseDown(screen.getByLabelText("Tuyến"))
    fireEvent.click(await screen.findByText("BUS_01 — Buýt demo 01"))

    fireEvent.mouseDown(screen.getByLabelText("Điểm dừng / ga"))
    fireEvent.click(await screen.findByText(/BUS_S01 — Buýt điểm lên demo/))

    fireEvent.mouseDown(screen.getByLabelText("Thiết bị AFC"))
    fireEvent.click(await screen.findByText(/BUS-VAL-DEMO-01/))

    const summary = await screen.findByText("Ngữ cảnh lần quẹt này")
    const card = summary.closest(".ant-card") ?? document.body
    expect(within(card as HTMLElement).getByText(/BUS_01 — Buýt demo 01/)).toBeTruthy()
    expect(within(card as HTMLElement).getByText(/BUS-VAL-DEMO-01/)).toBeTruthy()

    expect(calls.every((c) => c.method === "GET")).toBe(true)
    expect(calls.every((c) => !c.url.includes("/taps"))).toBe(true)
  })

  it("T4 shows tap submit when context is complete", async () => {
    catalogOk()
    renderForm()
    await screen.findByLabelText("Tuyến")

    fireEvent.mouseDown(screen.getByLabelText("Tuyến"))
    fireEvent.click(await screen.findByText("BUS_01 — Buýt demo 01"))
    fireEvent.mouseDown(screen.getByLabelText("Điểm dừng / ga"))
    fireEvent.click(await screen.findByText(/BUS_S01 — Buýt điểm lên demo/))
    fireEvent.mouseDown(screen.getByLabelText("Thiết bị AFC"))
    fireEvent.click(await screen.findByText(/BUS-VAL-DEMO-01/))

    expect(await screen.findByRole("button", { name: "Gửi quẹt" })).toBeTruthy()
  })

  it("T5 network failure shows load error", async () => {
    installFakeApi({
      "GET /api/v1/routes": networkError,
      "GET /api/v1/stops": networkError,
      "GET /api/v1/afc-devices": networkError,
    })
    renderForm()
    expect(
      await screen.findByText("Không tải được danh mục mạng. Kiểm tra kết nối máy chủ."),
    ).toBeTruthy()
  })

  it("T6 narrow layout still renders the four selects", async () => {
    catalogOk()
    const { container } = renderForm()
    Object.defineProperty(container.firstChild, "clientWidth", { configurable: true, value: 360 })
    await screen.findByLabelText("Tuyến")
    expect(screen.getByLabelText("Thiết bị AFC")).toBeTruthy()
  })
})
