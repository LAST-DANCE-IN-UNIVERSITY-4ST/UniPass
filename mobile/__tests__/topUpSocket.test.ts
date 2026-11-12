import { afterEach, beforeEach, describe, expect, it, jest } from "@jest/globals"
import { watchTopUp } from "../src/features/wallet/lib/topUpSocket"

type Closer = { onclose: ((event: { code: number }) => void) | null; onopen: (() => void) | null; close: () => void; send: () => void; readyState: number }

describe("topUpSocket (UNI-83 M18)", () => {
  const made: Closer[] = []
  const original = globalThis.WebSocket
  beforeEach(() => {
    jest.useFakeTimers()
    process.env.EXPO_PUBLIC_API_BASE_URL = "https://api.example.vn"
    process.env.EXPO_PUBLIC_API_BASE_PATH = "/api/v1"
    made.length = 0
    class Fake {
      static OPEN = 1
      onclose: Closer["onclose"] = null
      onopen: Closer["onopen"] = null
      readyState = 1
      constructor() {
        made.push(this as unknown as Closer)
      }
      close() {}
      send() {}
    }
    globalThis.WebSocket = Fake as unknown as typeof WebSocket
  })
  afterEach(() => {
    jest.useRealTimers()
    globalThis.WebSocket = original
  })

  it("M18 a close with code 1008 (too many connections) is not reconnected; a normal drop is", () => {
    const stop = watchTopUp("order", { onNudge: () => {}, onState: () => {} })
    made[0].onclose?.({ code: 1008 })
    jest.advanceTimersByTime(60_000)
    expect(made.length).toBe(1)

    const stop2 = watchTopUp("order2", { onNudge: () => {}, onState: () => {} })
    made[1].onclose?.({ code: 1006 })
    jest.advanceTimersByTime(1_500)
    expect(made.length).toBe(3)
    stop()
    stop2()
  })
})
