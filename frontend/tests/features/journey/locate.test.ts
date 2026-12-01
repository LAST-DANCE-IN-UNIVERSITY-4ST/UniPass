import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { locate, type LocateOptions } from "../../../src/features/journey/lib/locate"

/**
 * UNI-91 TEST.md T46 to T52, Q30: "my location" gives the first position found or the exact reason none was found. A fake geolocation
 * and a fake permission state stand for the browser; timers are fake so the 30 s and 60 s waits do not take time.
 */
type Handler = { success: (position: GeolocationPosition) => void; error: (error: GeolocationPositionError) => void; options: PositionOptions }

function fakeGeolocation() {
  const handlers: Handler[] = []
  const geolocation = {
    watchPosition: vi.fn((success: Handler["success"], error: Handler["error"], options: PositionOptions) => {
      handlers.push({ success, error, options })
      return handlers.length
    }),
    clearWatch: vi.fn(),
    getCurrentPosition: vi.fn(),
  } as unknown as Geolocation
  return { geolocation, handlers }
}

const position = (latitude: number, longitude: number, accuracy: number): GeolocationPosition =>
  ({ coords: { latitude, longitude, accuracy } }) as GeolocationPosition
const failure = (code: number, message = ""): GeolocationPositionError => ({ code, message }) as GeolocationPositionError

function permission(state: PermissionState) {
  const status = { state, onchange: null as (() => void) | null }
  return { permissions: { query: vi.fn().mockResolvedValue(status) } as unknown as LocateOptions["permissions"], status }
}

describe("locate", () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })
  afterEach(() => {
    vi.useRealTimers()
  })

  it("T46: a position that is there at once is returned with its accuracy in whole metres", async () => {
    const { geolocation, handlers } = fakeGeolocation()
    const outcome = locate({ geolocation, isSecureContext: true, permissions: permission("granted").permissions })
    await vi.advanceTimersByTimeAsync(0)

    handlers[0].success(position(21.0285, 105.8542, 17.6))

    expect(await outcome).toEqual({ ok: true, position: { latitude: 21.0285, longitude: 105.8542, accuracyM: 18 } })
    expect(geolocation.clearWatch).toHaveBeenCalled()
  })

  it("T47: a time-out error (3) does not end the search; a position 2 s later is used", async () => {
    const { geolocation, handlers } = fakeGeolocation()
    const outcome = locate({ geolocation, isSecureContext: true, permissions: permission("granted").permissions })
    await vi.advanceTimersByTimeAsync(0)

    handlers[0].error(failure(3, "timeout"))
    await vi.advanceTimersByTimeAsync(2_000)
    handlers[0].success(position(21.03, 105.85, 40))

    expect((await outcome).ok).toBe(true)
  })

  it("T47: after 5 s without a position a precise (GPS) fix is also asked for", async () => {
    const { geolocation, handlers } = fakeGeolocation()
    locate({ geolocation, isSecureContext: true, permissions: permission("granted").permissions })
    await vi.advanceTimersByTimeAsync(0)
    expect(handlers).toHaveLength(1)
    expect(handlers[0].options.enableHighAccuracy).toBe(false)

    await vi.advanceTimersByTimeAsync(5_000)

    expect(handlers).toHaveLength(2)
    expect(handlers[1].options.enableHighAccuracy).toBe(true)
  })

  it("T48: a refusal (code 1) ends the search at once as denied", async () => {
    const { geolocation, handlers } = fakeGeolocation()
    const outcome = locate({ geolocation, isSecureContext: true, permissions: permission("granted").permissions })
    await vi.advanceTimersByTimeAsync(0)

    handlers[0].error(failure(1, "denied"))

    expect(await outcome).toMatchObject({ ok: false, failure: "denied" })
  })

  it("T48: a page whose permission state is already denied is not asked at all", async () => {
    const { geolocation } = fakeGeolocation()

    const outcome = await locate({ geolocation, isSecureContext: true, permissions: permission("denied").permissions })

    expect(outcome).toMatchObject({ ok: false, failure: "denied" })
    expect(geolocation.watchPosition).not.toHaveBeenCalled()
  })

  it("T49: a page that is not a secure context is refused with the reason, and so is a browser without geolocation", async () => {
    const { geolocation } = fakeGeolocation()

    expect(await locate({ geolocation, isSecureContext: false })).toMatchObject({ ok: false, failure: "insecure" })
    expect(await locate({ geolocation: undefined, isSecureContext: true, permissions: undefined })).toMatchObject({ ok: false })
    expect(geolocation.watchPosition).not.toHaveBeenCalled()
  })

  it("T50: no position 30 s after permission is granted is a time-out; the last error being 2 makes it unavailable", async () => {
    const first = fakeGeolocation()
    const silent = locate({ geolocation: first.geolocation, isSecureContext: true, permissions: permission("granted").permissions })
    await vi.advanceTimersByTimeAsync(30_001)
    expect(await silent).toMatchObject({ ok: false, failure: "timeout" })

    const second = fakeGeolocation()
    const noSignal = locate({ geolocation: second.geolocation, isSecureContext: true, permissions: permission("granted").permissions })
    await vi.advanceTimersByTimeAsync(0)
    second.handlers[0].error(failure(2, "position unavailable"))
    await vi.advanceTimersByTimeAsync(30_001)
    expect(await noSignal).toMatchObject({ ok: false, failure: "unavailable" })
  })

  it("T51: while the permission prompt is open the position clock does not run; granting it later, then a position, succeeds", async () => {
    const { geolocation, handlers } = fakeGeolocation()
    const { permissions, status } = permission("prompt")
    const outcome = locate({ geolocation, isSecureContext: true, permissions })
    await vi.advanceTimersByTimeAsync(40_000) // longer than the 30 s position wait, shorter than the 60 s prompt wait

    status.state = "granted"
    status.onchange?.()
    handlers[0].success(position(21.0, 105.8, 25))

    expect(await outcome).toMatchObject({ ok: true })
  })

  it("T51: a prompt nobody answers ends in a time-out after 60 s", async () => {
    const { geolocation } = fakeGeolocation()
    const outcome = locate({ geolocation, isSecureContext: true, permissions: permission("prompt").permissions })

    await vi.advanceTimersByTimeAsync(60_001)

    expect(await outcome).toMatchObject({ ok: false, failure: "timeout" })
  })

  it("T52: a cancelled search answers cancelled, whether it was cancelled before or during", async () => {
    const { geolocation } = fakeGeolocation()
    const controller = new AbortController()
    const during = locate({ geolocation, isSecureContext: true, permissions: permission("granted").permissions, signal: controller.signal })
    await vi.advanceTimersByTimeAsync(0)
    controller.abort()
    expect(await during).toMatchObject({ ok: false, failure: "cancelled" })

    const already = new AbortController()
    already.abort()
    expect(await locate({ geolocation, isSecureContext: true, signal: already.signal })).toMatchObject({ failure: "cancelled" })
  })
})
