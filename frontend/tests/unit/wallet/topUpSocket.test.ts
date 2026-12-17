import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { topUpSocketUrl, watchTopUp } from "../../../src/features/wallet/lib/topUpSocket"

// A WebSocket that records what the screen sends and lets the test play the server.
class FakeSocket {
  static instances: FakeSocket[] = []
  static OPEN = 1
  readyState = 0
  sent: string[] = []
  closed = false
  onopen: (() => void) | null = null
  onmessage: ((event: { data: string }) => void) | null = null
  onclose: (() => void) | null = null
  onerror: (() => void) | null = null
  constructor(public url: string) {
    FakeSocket.instances.push(this)
  }
  send(text: string) {
    this.sent.push(text)
  }
  close() {
    this.closed = true
    this.onclose?.()
  }
  open() {
    this.readyState = 1
    this.onopen?.()
  }
  serverSays(message: unknown) {
    this.onmessage?.({ data: typeof message === "string" ? message : JSON.stringify(message) })
  }
}

const ORDER = "261112_abc"

describe("watchTopUp (UNI-83 W1–W5)", () => {
  beforeEach(() => {
    FakeSocket.instances = []
    vi.useFakeTimers()
    vi.stubGlobal("WebSocket", FakeSocket)
    vi.stubEnv("NEXT_PUBLIC_WS_URL", "ws://localhost:8080/")
    vi.stubEnv("NEXT_PUBLIC_API_BASE_PATH", "/api/v1")
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.unstubAllGlobals()
    vi.unstubAllEnvs()
  })

  it("builds the address from the WebSocket base and the API base path, and has none without the base", () => {
    expect(topUpSocketUrl()).toBe("ws://localhost:8080/api/v1/ws/top-ups")
    vi.stubEnv("NEXT_PUBLIC_WS_URL", "")
    expect(topUpSocketUrl()).toBeNull()
  })

  it("without a base it opens nothing and reports not connected", () => {
    vi.stubEnv("NEXT_PUBLIC_WS_URL", "")
    const onState = vi.fn()

    watchTopUp(ORDER, { onNudge: vi.fn(), onState })

    expect(FakeSocket.instances).toHaveLength(0)
    expect(onState).toHaveBeenCalledWith(false)
  })

  it("on open it subscribes to the order; 'subscribed' marks it connected and reads the status once", () => {
    const watch = { onNudge: vi.fn(), onState: vi.fn() }
    watchTopUp(ORDER, watch)
    const socket = FakeSocket.instances[0]

    socket.open()
    expect(JSON.parse(socket.sent[0])).toEqual({ type: "subscribe", appTransId: ORDER })
    socket.serverSays({ type: "subscribed", appTransId: ORDER })

    expect(watch.onState).toHaveBeenLastCalledWith(true)
    expect(watch.onNudge).toHaveBeenCalledTimes(1)
  })

  it("a top-up push for this order reads the status; a push for another order, bad text and a pong do not", () => {
    const watch = { onNudge: vi.fn(), onState: vi.fn() }
    watchTopUp(ORDER, watch)
    const socket = FakeSocket.instances[0]
    socket.open()

    socket.serverSays({ type: "top-up", appTransId: "other", status: "SUCCEEDED" })
    socket.serverSays("not json")
    socket.serverSays({ type: "pong" })
    expect(watch.onNudge).not.toHaveBeenCalled()
    socket.serverSays({ type: "top-up", appTransId: ORDER, status: "SUCCEEDED" })

    expect(watch.onNudge).toHaveBeenCalledTimes(1)
  })

  it("a server error reports not connected, so the slow read keeps its short pause", () => {
    const watch = { onNudge: vi.fn(), onState: vi.fn() }
    watchTopUp(ORDER, watch)
    const socket = FakeSocket.instances[0]
    socket.open()

    socket.serverSays({ type: "error", code: "NOT_FOUND" })

    expect(watch.onState).toHaveBeenLastCalledWith(false)
  })

  it("a dropped socket reconnects after one second and subscribes again", () => {
    const watch = { onNudge: vi.fn(), onState: vi.fn() }
    watchTopUp(ORDER, watch)
    FakeSocket.instances[0].open()

    FakeSocket.instances[0].onclose?.()
    expect(FakeSocket.instances).toHaveLength(1)
    vi.advanceTimersByTime(1_000)

    expect(FakeSocket.instances).toHaveLength(2)
    FakeSocket.instances[1].open()
    expect(JSON.parse(FakeSocket.instances[1].sent[0])).toEqual({ type: "subscribe", appTransId: ORDER })
  })

  it("the stop function closes the socket and no reconnect follows", () => {
    const stop = watchTopUp(ORDER, { onNudge: vi.fn(), onState: vi.fn() })
    FakeSocket.instances[0].open()

    stop()
    vi.advanceTimersByTime(60_000)

    expect(FakeSocket.instances[0].closed).toBe(true)
    expect(FakeSocket.instances).toHaveLength(1)
  })
})
