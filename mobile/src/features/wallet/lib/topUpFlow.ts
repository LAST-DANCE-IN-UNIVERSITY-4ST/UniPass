import type { PaymentStatus, TopUpRequestDto } from "../../../types/wallet"

/** What the QR screen shows: still waiting, paid, failed at the gateway, or past its payment window (UNI-83 Q3, Q4). */
export type PanelState = "waiting" | "paid" | "failed" | "expired"

/** Seconds left until `expiresAt`, never below 0; 0 when the time cannot be read. */
export function remainingSeconds(expiresAt: string, nowMs: number): number {
  const end = Date.parse(expiresAt)
  if (Number.isNaN(end)) return 0
  return Math.max(0, Math.floor((end - nowMs) / 1000))
}

/**
 * The screen state from what the server said. A PENDING order past its window is "expired": the server only closes it
 * when it is asked, and the rider must not be left staring at a dead code.
 */
export function panelState(status: PaymentStatus, expiresAt: string, nowMs: number): PanelState {
  if (status === "SUCCEEDED") return "paid"
  if (status === "FAILED" || status === "CANCELLED") return "failed"
  return remainingSeconds(expiresAt, nowMs) === 0 ? "expired" : "waiting"
}

export type CountdownTone = "normal" | "warning" | "ended"

const WARNING_BELOW_SECONDS = 120

/** Colour of the countdown: a warning for the last two minutes (UNI-83 Q9). */
export function countdownTone(remaining: number): CountdownTone {
  if (remaining <= 0) return "ended"
  return remaining < WARNING_BELOW_SECONDS ? "warning" : "normal"
}

/**
 * Milliseconds to wait before the next status read: every 3 seconds for the first two minutes, then every 5, or every 15 while
 * the WebSocket is connected (UNI-83).
 * Each read is answered from our database; the server asks ZaloPay itself at most once per 10 seconds per order, so a
 * crowd of riders watching a QR costs the gateway little. `elapsedMs` counts from when the screen opened.
 */
export function nextPollDelayMs(elapsedMs: number, socketConnected = false): number {
  // While the WebSocket watches the order the push does the work; this read is only a safety net (UNI-83 W3).
  if (socketConnected) return 15_000
  return elapsedMs < 120_000 ? 3_000 : 5_000
}

/** mm:ss. */
export function formatClock(totalSeconds: number): string {
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60
  return `${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}`
}

/** Open requests with no repeated order code, no expired one, newest first (UNI-83 Q5, G3). */
export function mergePending(
  current: readonly TopUpRequestDto[],
  incoming: readonly TopUpRequestDto[],
  nowMs: number,
): TopUpRequestDto[] {
  const byOrder = new Map<string, TopUpRequestDto>()
  for (const request of [...current, ...incoming]) {
    if (!request.appTransId) continue
    byOrder.set(request.appTransId, request)
  }
  return [...byOrder.values()]
    .filter((request) => remainingSeconds(request.expiresAt, nowMs) > 0)
    .sort((a, b) => Date.parse(b.createdAt) - Date.parse(a.createdAt))
}

/**
 * A short code the rider can read out: the day and the last six characters of the order code, for example
 * `261112-9B2A11`. The full code (`app_trans_id`) stays behind the copy button for support (UNI-83).
 */
export function shortOrderCode(appTransId: string): string {
  const [day, rest] = appTransId.split("_")
  if (!rest) return appTransId.length > 12 ? `…${appTransId.slice(-8).toUpperCase()}` : appTransId
  return `${day}-${rest.slice(-6).toUpperCase()}`
}
