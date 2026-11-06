import { fireEvent, render, screen, within, waitFor } from "@testing-library/react"
import { describe, expect, it, vi, beforeEach, afterEach } from "vitest"
import { GateContextForm } from "../../../src/features/gate/components/GateContextForm"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { installFakeApi, networkError, ok } from "../../support/fakeApi"

vi.mock("../../../src/features/gate/components/QrCameraScanner", () => ({
  SCAN_COOLDOWN_MS: 700,
  QrCameraScanner: () => <div data-testid="qr-scanner-stub" />,
}))

const authState = {
  user: {
    userAccountId: "staff-1",
    userType: "STAFF" as const,
    email: "transerco.operator-staff@example.com",
    organizationType: "BUS_OPERATOR",
    roles: ["OPERATOR_STAFF"],
    permissions: ["GATE:TAP"],
    mustChangePassword: false,
  },
}

vi.mock("../../../src/stores/authStore", () => ({
  useAuthStore: (selector: (s: typeof authState) => unknown) => selector(authState),
}))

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
  {
    routeId: 3,
    routeCode: "BRT_01",
    routeName: "BRT demo",
    modeId: 1,
    routeKind: "BUS_BRT",
    isSubsidized: true,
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

const busSequence = {
  routeId: 1,
  routeCode: "BUS_01",
  routeName: "Buýt demo 01",
  routeVariantId: 11,
  directionCode: "OUTBOUND",
  stops: [
    {
      seqNo: 1,
      stopId: 1,
      stopCode: "BUS_S01",
      stopName: "Buýt điểm lên demo",
      zoneCode: "OUTSIDE",
      cumulativeDistanceM: 0,
      segmentDistanceM: 0,
      latitude: 0,
      longitude: 0,
      terminal: false,
    },
    {
      seqNo: 2,
      stopId: 2,
      stopCode: "BUS_S02",
      stopName: "Buýt điểm giữa",
      zoneCode: "OUTSIDE",
      cumulativeDistanceM: 1000,
      segmentDistanceM: 1000,
      latitude: 0,
      longitude: 0,
      terminal: false,
    },
  ],
}

const brtSequence = {
  routeId: 3,
  routeCode: "BRT_01",
  routeName: "BRT demo",
  routeVariantId: 31,
  directionCode: "OUTBOUND",
  stops: [
    {
      seqNo: 1,
      stopId: 50,
      stopCode: "BRT_S01",
      stopName: "BRT điểm 1",
      zoneCode: "OUTSIDE",
      cumulativeDistanceM: 0,
      segmentDistanceM: 0,
      latitude: 0,
      longitude: 0,
      terminal: false,
    },
  ],
}

function renderForm() {
  return render(
    <I18nProvider>
      <GateContextForm />
    </I18nProvider>,
  )
}

function catalogOk(extra: Record<string, ReturnType<typeof ok>> = {}) {
  return installFakeApi({
    "GET /api/v1/routes": ok(sampleRoutes),
    "GET /api/v1/afc-devices": ok(sampleDevices),
    "GET /api/v1/routes/1/stop-sequence": ok(busSequence),
    "GET /api/v1/routes/3/stop-sequence": ok(brtSequence),
    ...extra,
  })
}

async function selectRoute(label: string | RegExp) {
  fireEvent.mouseDown(await screen.findByLabelText("Tuyến"))
  fireEvent.click(await screen.findByText(label))
}

async function selectStop(label: string | RegExp) {
  fireEvent.mouseDown(await screen.findByLabelText("Điểm dừng / ga"))
  fireEvent.click(await screen.findByText(label))
}

describe("GateContextForm UNI-104", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_PATH", "/api/v1")
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.unstubAllEnvs()
  })

  it("T1 shows trip steps and no single-tap mode label", async () => {
    catalogOk()
    renderForm()
    expect(await screen.findByText("Quẹt lên")).toBeTruthy()
    expect(screen.getByText("Quẹt xuống")).toBeTruthy()
    expect(screen.queryByText("Một lần quẹt")).toBeNull()
    expect(screen.queryByLabelText("Cách quẹt")).toBeNull()
  })

  it("T2 stop options come from stop-sequence; bus staff does not see metro routes", async () => {
    const calls = catalogOk()
    renderForm()
    fireEvent.mouseDown(await screen.findByLabelText("Tuyến"))
    expect(await screen.findByText("BUS_01 — Buýt demo 01")).toBeTruthy()
    expect(screen.getByText("BRT_01 — BRT demo")).toBeTruthy()
    expect(screen.queryByText("METRO_2A — Metro demo 2A")).toBeNull()
    fireEvent.click(screen.getByText("BUS_01 — Buýt demo 01"))
    await waitFor(() =>
      expect(calls.some((c) => c.url.includes("/routes/1/stop-sequence"))).toBe(true),
    )
    fireEvent.mouseDown(await screen.findByLabelText("Điểm dừng / ga"))
    expect(await screen.findByText(/BUS_S01 — Buýt điểm lên demo/)).toBeTruthy()
    expect(screen.getByText(/BUS_S02 — Buýt điểm giữa/)).toBeTruthy()
  })

  it("T3 selecting a stop fills read-only AFC device without a device Select", async () => {
    catalogOk()
    renderForm()
    await selectRoute("BUS_01 — Buýt demo 01")
    await waitFor(() => screen.getByLabelText("Điểm dừng / ga"))
    await selectStop(/BUS_S01 — Buýt điểm lên demo/)
    const deviceField = await screen.findByLabelText("Thiết bị AFC")
    expect((deviceField as HTMLInputElement).value).toContain("BUS-VAL-DEMO-01")
    expect((deviceField as HTMLInputElement).readOnly).toBe(true)
    const summary = await screen.findByText("Ngữ cảnh lần quẹt này")
    const card = summary.closest(".ant-card") ?? document.body
    expect(within(card as HTMLElement).getByText(/BUS-VAL-DEMO-01/)).toBeTruthy()
  })

  it("T4 stop without device shows warning and empty summary", async () => {
    catalogOk()
    renderForm()
    await selectRoute("BUS_01 — Buýt demo 01")
    await waitFor(() => screen.getByLabelText("Điểm dừng / ga"))
    await selectStop(/BUS_S02 — Buýt điểm giữa/)
    expect(await screen.findByText("Điểm này chưa có thiết bị AFC.")).toBeTruthy()
    expect(screen.getByText("Chưa chọn đủ tuyến, điểm, chiều và thiết bị.")).toBeTruthy()
  })

  it("T5 changing route clears stop and device display", async () => {
    catalogOk()
    renderForm()
    await selectRoute("BUS_01 — Buýt demo 01")
    await waitFor(() => screen.getByLabelText("Điểm dừng / ga"))
    await selectStop(/BUS_S01 — Buýt điểm lên demo/)
    expect(((await screen.findByLabelText("Thiết bị AFC")) as HTMLInputElement).value).toContain(
      "BUS-VAL-DEMO-01",
    )
    await selectRoute("BRT_01 — BRT demo")
    await waitFor(() => {
      const deviceField = screen.getByLabelText("Thiết bị AFC") as HTMLInputElement
      expect(deviceField.value).toBe("")
    })
  })

  it("T6 complete board context enables tap panel without posting taps from form alone", async () => {
    const calls = catalogOk()
    renderForm()
    await selectRoute("BUS_01 — Buýt demo 01")
    await waitFor(() => screen.getByLabelText("Điểm dừng / ga"))
    await selectStop(/BUS_S01 — Buýt điểm lên demo/)
    expect(await screen.findByText("Ngữ cảnh lần quẹt này")).toBeTruthy()
    expect(calls.every((c) => c.method === "GET")).toBe(true)
    expect(calls.every((c) => !c.url.includes("/taps"))).toBe(true)
  })

  it("shows load error when catalog GET fails", async () => {
    installFakeApi({
      "GET /api/v1/routes": networkError,
      "GET /api/v1/afc-devices": networkError,
    })
    renderForm()
    expect(
      await screen.findByText("Không tải được danh mục mạng. Kiểm tra kết nối máy chủ."),
    ).toBeTruthy()
  })
})
