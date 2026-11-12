import { describe, expect, it } from "vitest"
import {
  countdownTone,
  formatClock,
  mergePending,
  nextPollDelayMs,
  panelState,
  remainingSeconds,
  shortOrderCode,
} from "../../../src/features/wallet/lib/topUpFlow"
import type { TopUpRequestDto } from "../../../src/types/wallet"

const NOW = Date.parse("2026-11-12T03:00:00Z")
const LATER = "2026-11-12T03:10:00Z"
const EARLIER = "2026-11-12T02:59:00Z"

function request(appTransId: string, expiresAt: string, createdAt: string): TopUpRequestDto {
  return {
    paymentId: `p-${appTransId}`,
    transitAccountId: "acc",
    amountVnd: 100000,
    status: "PENDING",
    appTransId,
    expiresAt,
    createdAt,
    sandbox: true,
  }
}

describe("panelState (UNI-83 U1)", () => {
  it.each([
    { id: "PENDING with time left", status: "PENDING", expiresAt: LATER, state: "waiting" },
    { id: "PENDING past its time", status: "PENDING", expiresAt: EARLIER, state: "expired" },
    { id: "SUCCEEDED", status: "SUCCEEDED", expiresAt: EARLIER, state: "paid" },
    { id: "FAILED", status: "FAILED", expiresAt: LATER, state: "failed" },
    { id: "CANCELLED", status: "CANCELLED", expiresAt: LATER, state: "failed" },
  ] as const)("U1 $id is $state", ({ status, expiresAt, state }) => {
    expect(panelState(status, expiresAt, NOW)).toBe(state)
  })
})

describe("countdown (UNI-83 U2)", () => {
  it.each([
    { id: "3 minutes", seconds: 180, tone: "normal" },
    { id: "exactly 2 minutes", seconds: 120, tone: "normal" },
    { id: "119 seconds", seconds: 119, tone: "warning" },
    { id: "1 second", seconds: 1, tone: "warning" },
    { id: "0 seconds", seconds: 0, tone: "ended" },
  ] as const)("U2 $id is $tone", ({ seconds, tone }) => {
    expect(countdownTone(seconds)).toBe(tone)
  })

  it("U2 remainingSeconds never goes below 0 and reads 0 for a bad time; formatClock pads to mm:ss", () => {
    expect(remainingSeconds(EARLIER, NOW)).toBe(0)
    expect(remainingSeconds("not a time", NOW)).toBe(0)
    expect(remainingSeconds(LATER, NOW)).toBe(600)
    expect(formatClock(605)).toBe("10:05")
    expect(formatClock(9)).toBe("00:09")
  })
})

describe("mergePending (UNI-83 U3)", () => {
  it("U3 drops a repeated order code and an expired one, newest first", () => {
    const older = request("a", LATER, "2026-11-12T02:58:00Z")
    const newer = request("b", LATER, "2026-11-12T02:59:00Z")
    const dead = request("c", EARLIER, "2026-11-12T02:50:00Z")

    const merged = mergePending([older], [newer, older, dead], NOW)

    expect(merged.map((item) => item.appTransId)).toEqual(["b", "a"])
  })

  it("U3 ignores a request that has no order code", () => {
    const noCode = { ...request("x", LATER, "2026-11-12T02:59:00Z"), appTransId: null }
    expect(mergePending([], [noCode], NOW)).toEqual([])
  })
})

describe("nextPollDelayMs (UNI-83 U11)", () => {
  it.each([
    { id: "at the start", elapsed: 0, delay: 3000 },
    { id: "just under two minutes", elapsed: 119_999, delay: 3000 },
    { id: "at two minutes", elapsed: 120_000, delay: 5000 },
    { id: "after ten minutes", elapsed: 600_000, delay: 5000 },
  ])("U11 $id waits $delay ms", ({ elapsed, delay }) => {
    expect(nextPollDelayMs(elapsed)).toBe(delay)
  })
})

describe("nextPollDelayMs with the WebSocket (UNI-83 W3)", () => {
  it("waits 15 seconds, whatever the elapsed time, while the socket is connected", () => {
    expect(nextPollDelayMs(0, true)).toBe(15000)
    expect(nextPollDelayMs(600_000, true)).toBe(15000)
  })
})

describe("shortOrderCode (UNI-83)", () => {
  it("keeps the day and the last six characters, upper case", () => {
    expect(shortOrderCode("261112_0b1d1a522b864e0e9a380f4f6d9b2a11")).toBe("261112-9B2A11")
  })

  it("leaves a code without the day part short, and never returns an empty string", () => {
    expect(shortOrderCode("abc")).toBe("abc")
    expect(shortOrderCode("abcdefghijklmnop")).toBe("…IJKLMNOP")
  })
})
