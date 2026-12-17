/**
 * "My location" for the journey planner (UNI-91 Q8, Q30): one function that reads the browser's position and reports a result or
 * the exact reason it could not. Sources: W3C Geolocation (timeout does not count the permission prompt; a non-secure context
 * is refused with PERMISSION_DENIED; accuracy is metres at 68% confidence) and MDN Geolocation / Permissions API.
 * The position is used once by the caller and never stored.
 */

export type LocateFailure =
  | "unsupported"
  | "insecure"
  | "denied"
  | "unavailable"
  | "timeout"
  | "cancelled"

export type Located = { latitude: number; longitude: number; accuracyM: number }

export type LocateOutcome =
  | { ok: true; position: Located }
  | { ok: false; failure: LocateFailure; detail: string }

export type LocateOptions = {
  /** Aborts the search; the result is `cancelled`. */
  signal?: AbortSignal
  /** How long to wait for a position once permission is granted. */
  waitMs?: number
  /** How long to wait for the user to answer the permission prompt. */
  promptWaitMs?: number
  /** After this long without a position, also ask for a high-accuracy fix (GPS on a phone). */
  highAccuracyAfterMs?: number
  /** A position this old may be used. */
  maxAgeMs?: number
  /** For tests: replace the browser objects. */
  geolocation?: Geolocation
  isSecureContext?: boolean
  permissions?: Pick<Permissions, "query">
}

const DEFAULTS = {
  waitMs: 30_000,
  promptWaitMs: 60_000,
  highAccuracyAfterMs: 5_000,
  maxAgeMs: 600_000,
}

type Timer = ReturnType<typeof setTimeout>

/** Reads the position of the device. Resolves with the first position found, or the reason none was found. */
export function locate(options: LocateOptions = {}): Promise<LocateOutcome> {
  const settings = { ...DEFAULTS, ...options }
  const geo = options.geolocation ?? (typeof navigator !== "undefined" ? navigator.geolocation : undefined)
  const secure = options.isSecureContext ?? (typeof window !== "undefined" ? window.isSecureContext : true)
  const permissions = options.permissions ?? (typeof navigator !== "undefined" ? navigator.permissions : undefined)

  if (!geo) return Promise.resolve({ ok: false, failure: "unsupported", detail: "navigator.geolocation is missing" })
  if (!secure) {
    return Promise.resolve({ ok: false, failure: "insecure", detail: "page is not a secure context (needs HTTPS or localhost)" })
  }

  return new Promise<LocateOutcome>((resolve) => {
    let settled = false
    let lastCode = 0
    let lastDetail = ""
    const watchIds: number[] = []
    const timers: Timer[] = []
    let waitTimer: Timer | null = null
    let permissionStatus: PermissionStatus | null = null

    const finish = (outcome: LocateOutcome) => {
      if (settled) return
      settled = true
      watchIds.forEach((id) => geo.clearWatch(id))
      timers.forEach((timer) => clearTimeout(timer))
      if (permissionStatus) permissionStatus.onchange = null
      options.signal?.removeEventListener("abort", onAbort)
      resolve(outcome)
    }
    const fail = (failure: LocateFailure, detail: string) => finish({ ok: false, failure, detail })
    const onAbort = () => fail("cancelled", "cancelled by the caller")
    if (options.signal?.aborted) return fail("cancelled", "cancelled by the caller")
    options.signal?.addEventListener("abort", onAbort)

    const onSuccess = (position: GeolocationPosition) =>
      finish({
        ok: true,
        position: {
          latitude: position.coords.latitude,
          longitude: position.coords.longitude,
          accuracyM: Math.round(position.coords.accuracy),
        },
      })
    const onError = (error: GeolocationPositionError) => {
      lastCode = error.code
      lastDetail = `${error.code}: ${error.message}`
      // Only a refusal ends the search at once; "unavailable" and "timeout" may be followed by a position from another source.
      if (error.code === 1) fail("denied", lastDetail)
    }

    // The clock for a position starts once permission is granted, because the prompt time is not part of the timeout.
    const startWaiting = () => {
      if (waitTimer !== null) return
      waitTimer = setTimeout(
        () => fail(lastCode === 2 ? "unavailable" : "timeout", lastDetail || `no position within ${settings.waitMs} ms`),
        settings.waitMs,
      )
      timers.push(waitTimer)
    }

    const startWatching = () => {
      // A coarse fix (cached, Wi-Fi, network) comes quickly and may be a few minutes old.
      watchIds.push(
        geo.watchPosition(onSuccess, onError, { enableHighAccuracy: false, maximumAge: settings.maxAgeMs, timeout: 15_000 }),
      )
      // A device with GPS may have no coarse source: ask for a precise fix too if nothing came yet.
      timers.push(
        setTimeout(() => {
          if (settled) return
          watchIds.push(geo.watchPosition(onSuccess, onError, { enableHighAccuracy: true, maximumAge: 0, timeout: 20_000 }))
        }, settings.highAccuracyAfterMs),
      )
    }

    const begin = async () => {
      let state: PermissionState | "unknown" = "unknown"
      try {
        if (permissions) {
          permissionStatus = await permissions.query({ name: "geolocation" as PermissionName })
          state = permissionStatus.state
        }
      } catch {
        state = "unknown"
      }
      if (settled) return
      if (state === "denied") return fail("denied", "permission state is denied for this page")

      if (state === "prompt" && permissionStatus) {
        // Wait for the answer without a position clock; give up if the prompt is never answered.
        timers.push(
          setTimeout(() => fail("timeout", "the permission prompt was not answered"), settings.promptWaitMs),
        )
        permissionStatus.onchange = () => {
          if (permissionStatus?.state === "granted") startWaiting()
          if (permissionStatus?.state === "denied") fail("denied", "permission was refused at the prompt")
        }
      } else {
        startWaiting()
      }
      startWatching()
    }
    void begin()
  })
}

/** Accuracy above this many metres is shown as an approximate position. */
export const APPROXIMATE_ACCURACY_M = 3000
