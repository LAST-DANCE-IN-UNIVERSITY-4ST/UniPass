import { useState } from "react"
import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, afterEach, describe, expect, it, vi } from "vitest"
import { GateTapPanel } from "../../../src/features/gate/components/GateTapPanel"
import { TapResultBanner } from "../../../src/features/gate/components/TapResultBanner"
import { buildGateTapBannerItems } from "../../../src/features/gate/lib/buildTapBannerItems"
import { SCAN_COOLDOWN_MS } from "../../../src/features/gate/components/QrCameraScanner"
import { I18nProvider, useTranslation } from "../../../src/lib/i18n/i18nContext"
import { fail, installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"
import type { TapResponseDto } from "../../../src/types/tap"
import type { GateDirection } from "../../../src/types/network"

vi.mock("../../../src/features/gate/components/QrCameraScanner", async (importOriginal) => {
  const actual = await importOriginal<typeof import("../../../src/features/gate/components/QrCameraScanner")>()
  return {
    ...actual,
    QrCameraScanner: ({
      onScan,
      onCameraError,
      active,
    }: {
      onScan: (raw: string) => void
      onCameraError?: (message: string | null) => void
      active: boolean
    }) => (
      <div>
        <button type="button" disabled={!active} onClick={() => onScan("UP1.MOCK.QR.FROM.CAMERA")}>
          fake-scan
        </button>
        <button type="button" onClick={() => onCameraError?.("camera denied for test")}>
          fake-camera-error
        </button>
      </div>
    ),
  }
})

const context = {
  routeId: 1,
  stopId: 2,
  direction: "BOARD" as const,
  deviceId: 10,
}

const labels = {
  routeLabel: "07 · Bus 07",
  stopLabel: "S01 · Cát Linh",
  deviceLabel: "AFC-01 (VALIDATOR)",
  mode: "BUS" as const,
}

const tapOk = {
  allowed: true,
  resultCode: "ALLOW",
  denyReason: null,
  tapEventId: 101,
  rideId: 55,
  rideStatus: "OPEN",
  fareAmountVnd: 9750,
  balanceVnd: 91600,
  releasedAmountVnd: null,
}

function GateTapHarness({
  direction = "BOARD",
  onTapFeedback,
}: {
  direction?: GateDirection
  onTapFeedback?: (r: TapResponseDto, d: GateDirection) => void
}) {
  const { t } = useTranslation()
  const [banner, setBanner] = useState<{ result: TapResponseDto; direction: GateDirection } | null>(null)
  return (
    <>
      {banner ? (
        <TapResultBanner
          tone={banner.result.allowed ? "success" : "warning"}
          title={banner.result.allowed ? "Quẹt thành công" : "Quẹt bị từ chối"}
          items={buildGateTapBannerItems(t, banner.result, banner.direction, labels)}
        />
      ) : null}
      <GateTapPanel
        context={{ ...context, direction }}
        contextLabels={labels}
        onTapFeedback={(result, dir) => {
          setBanner({ result, direction: dir })
          onTapFeedback?.(result, dir)
        }}
      />
    </>
  )
}

function renderPanel(onTapFeedback?: (r: TapResponseDto, d: GateDirection) => void) {
  return render(
    <I18nProvider>
      <GateTapHarness onTapFeedback={onTapFeedback} />
    </I18nProvider>,
  )
}

// The send button shows a spinner while a tap is in flight; wait for it to settle before pressing it again.
async function sendPasted() {
  await waitFor(() => expect(document.querySelector(".ant-btn-loading")).toBeNull())
  fireEvent.click(screen.getByRole("button", { name: /Gửi quẹt/ }))
}

describe("GateTapPanel", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_PATH", "/api/v1")
    setCsrfCookie()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.unstubAllEnvs()
  })

  it("U1 SCAN_COOLDOWN_MS is 700 from SPECS Q3", () => {
    expect(SCAN_COOLDOWN_MS).toBe(700)
  })

  it("T1 defaults to camera scan; paste field hidden", async () => {
    renderPanel()
    expect(await screen.findByRole("button", { name: "fake-scan" })).toBeTruthy()
    expect(screen.queryByLabelText("Mã QR hành khách")).toBeNull()
    expect(screen.getByText("Dán mã")).toBeTruthy()
  })

  it("T2 U2 camera scan posts /taps and shows ride id", async () => {
    const calls = installFakeApi({
      "POST /api/v1/taps": ok(tapOk),
    })
    const onTapFeedback = vi.fn()
    renderPanel(onTapFeedback)

    fireEvent.click(await screen.findByRole("button", { name: "fake-scan" }))

    await waitFor(() => expect(screen.getByText(/Mã chuyến/)).toBeTruthy())
    expect(screen.getByText(/55/)).toBeTruthy()
    expect(screen.getByText(/Đã giữ \(đến cuối tuyến\)/)).toBeTruthy()
    expect(screen.getByText(/9\.750/)).toBeTruthy()
    expect(screen.queryByText(/91\.600/)).toBeNull()
    expect(onTapFeedback).toHaveBeenCalledWith(expect.objectContaining({ rideId: 55 }), "BOARD")

    const tapCalls = calls.filter((c) => c.url.includes("/taps") && c.method === "POST")
    expect(tapCalls).toHaveLength(1)
    expect(tapCalls[0]?.body).toMatchObject({
      deviceId: 10,
      deviceSeq: expect.any(Number),
      qrCode: "UP1.MOCK.QR.FROM.CAMERA",
      routeId: 1,
      stopId: 2,
      direction: "BOARD",
    })
  })

  it("shows trip fare and the amount given back after ALIGHT, not the wallet balance", async () => {
    const alightOk = {
      ...tapOk,
      rideStatus: "COMPLETED",
      fareAmountVnd: 5700,
      balanceVnd: 494300,
      releasedAmountVnd: 4050,
    }
    installFakeApi({ "POST /api/v1/taps": ok(alightOk) })
    render(
      <I18nProvider>
        <GateTapHarness direction="ALIGHT" />
      </I18nProvider>,
    )
    fireEvent.click(await screen.findByRole("button", { name: "fake-scan" }))
    await waitFor(() => expect(screen.getByText(/Phí chuyến/)).toBeTruthy())
    expect(screen.getByText(/5\.700/)).toBeTruthy()
    expect(screen.getByText(/Đã hoàn \(không đi hết tuyến\)/)).toBeTruthy()
    expect(screen.queryByText(/494\.300/)).toBeNull()
  })

  it("T5 camera error switches to paste mode", async () => {
    renderPanel()
    fireEvent.click(await screen.findByRole("button", { name: "fake-camera-error" }))
    expect(await screen.findByLabelText("Mã QR hành khách")).toBeTruthy()
    expect(screen.queryByRole("button", { name: "fake-scan" })).toBeNull()
  })

  it("T3 paste mode still submits manually", async () => {
    const calls = installFakeApi({
      "POST /api/v1/taps": ok(tapOk),
    })
    renderPanel()

    fireEvent.click(screen.getByText("Dán mã"))
    const input = await screen.findByLabelText("Mã QR hành khách")
    fireEvent.change(input, { target: { value: "UP1.PASTED" } })
    fireEvent.click(screen.getByRole("button", { name: "Gửi quẹt" }))

    await waitFor(() => expect(screen.getByText(/Mã chuyến/)).toBeTruthy())
    const tapCalls = calls.filter((c) => c.url.includes("/taps"))
    expect(tapCalls[0]?.body).toMatchObject({ qrCode: "UP1.PASTED", deviceSeq: expect.any(Number) })
  })

  it("UNI-89 Q18 a resend after a failed tap keeps the same deviceSeq, so the server never charges it twice (review F1)", async () => {
    // Only the clock is faked, so the same QR is let through again after its 3.5 second lock.
    vi.useFakeTimers({ toFake: ["Date"] })
    const calls = installFakeApi({ "POST /api/v1/taps": [fail(500, "Lỗi máy chủ"), ok(tapOk)] })
    renderPanel()
    fireEvent.click(screen.getByText("Dán mã"))
    const input = await screen.findByLabelText("Mã QR hành khách")
    fireEvent.change(input, { target: { value: "UP1.FIRST" } })
    await sendPasted()
    await waitFor(() => expect(calls.filter((c) => c.url.includes("/taps"))).toHaveLength(1))

    vi.setSystemTime(new Date(Date.now() + 4_000))
    fireEvent.change(input, { target: { value: "UP1.FIRST" } })
    await sendPasted()
    await waitFor(() => expect(calls.filter((c) => c.url.includes("/taps"))).toHaveLength(2))

    const [first, second] = calls.filter((c) => c.url.includes("/taps"))
    expect((second.body as { deviceSeq: number }).deviceSeq).toBe((first.body as { deviceSeq: number }).deviceSeq)
  })

  it("UNI-89 Q18 a different passenger after a failed tap never takes over the number of the failed one (review G1)", async () => {
    const calls = installFakeApi({ "POST /api/v1/taps": [fail(500, "Lỗi máy chủ"), ok(tapOk)] })
    renderPanel()
    fireEvent.click(screen.getByText("Dán mã"))
    const input = await screen.findByLabelText("Mã QR hành khách")
    fireEvent.change(input, { target: { value: "UP1.PASSENGER.A" } })
    await sendPasted()
    await waitFor(() => expect(calls.filter((c) => c.url.includes("/taps"))).toHaveLength(1))

    fireEvent.change(input, { target: { value: "UP1.PASSENGER.B" } })
    await sendPasted()
    await waitFor(() => expect(calls.filter((c) => c.url.includes("/taps"))).toHaveLength(2))

    const [first, second] = calls.filter((c) => c.url.includes("/taps"))
    expect((second.body as { deviceSeq: number }).deviceSeq).not.toBe((first.body as { deviceSeq: number }).deviceSeq)
  })

  it("UNI-89 Q18 after a successful tap the next tap gets a new, larger deviceSeq", async () => {
    const calls = installFakeApi({ "POST /api/v1/taps": ok(tapOk) })
    renderPanel()
    fireEvent.click(screen.getByText("Dán mã"))
    const input = await screen.findByLabelText("Mã QR hành khách")
    fireEvent.change(input, { target: { value: "UP1.ONE" } })
    await sendPasted()
    await waitFor(() => expect(calls.filter((c) => c.url.includes("/taps"))).toHaveLength(1))
    await screen.findByText(/Mã chuyến/)

    fireEvent.change(input, { target: { value: "UP1.TWO" } })
    await sendPasted()
    await waitFor(() => expect(calls.filter((c) => c.url.includes("/taps"))).toHaveLength(2))

    const [first, second] = calls.filter((c) => c.url.includes("/taps"))
    expect((second.body as { deviceSeq: number }).deviceSeq).toBeGreaterThan((first.body as { deviceSeq: number }).deviceSeq)
  })

  it("T4 double scan while in flight posts only once", async () => {
    const calls: { method: string; url: string }[] = []
    let resolveTap!: (value: Response) => void
    const deferred = new Promise<Response>((resolve) => {
      resolveTap = resolve
    })
    vi.stubGlobal(
      "fetch",
      vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
        const url = String(input)
        const method = init?.method ?? "GET"
        calls.push({ method, url })
        if (method === "POST" && url.includes("/taps")) {
          return deferred
        }
        return new Response(JSON.stringify({ code: 500, message: `unexpected ${method} ${url}` }), { status: 500 })
      }),
    )
    renderPanel()

    const scan = await screen.findByRole("button", { name: "fake-scan" })
    fireEvent.click(scan)
    fireEvent.click(scan)

    await waitFor(() => expect(calls.filter((c) => c.url.includes("/taps"))).toHaveLength(1))

    resolveTap(
      new Response(JSON.stringify({ code: 200, message: "Thành công", data: tapOk }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      }),
    )
    await waitFor(() => expect(screen.getByText(/Mã chuyến/)).toBeTruthy())
  })
})
