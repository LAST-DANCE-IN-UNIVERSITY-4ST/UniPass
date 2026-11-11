import { renderHook } from "@testing-library/react"
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { POLL_INTERVAL_MS, useNotificationStream } from "../../../src/features/notifications/hooks/useNotificationStream"
import { useNotificationStore } from "../../../src/stores/notificationStore"
import { installFakeApi, ok, type RecordedCall } from "../../support/fakeApi"

class FakeEventSource {
  static instances: FakeEventSource[] = []
  url: string
  withCredentials: boolean
  onopen: (() => void) | null = null
  closed = false
  private listeners = new Map<string, Array<() => void>>()

  constructor(url: string, init?: { withCredentials?: boolean }) {
    this.url = url
    this.withCredentials = init?.withCredentials ?? false
    FakeEventSource.instances.push(this)
  }

  addEventListener(type: string, listener: () => void): void {
    this.listeners.set(type, [...(this.listeners.get(type) ?? []), listener])
  }

  emit(type: string): void {
    for (const listener of this.listeners.get(type) ?? []) listener()
  }

  close(): void {
    this.closed = true
  }
}

const COUNT_URL = "/api/v1/notifications/unread-count"

function countCalls(calls: RecordedCall[]): number {
  return calls.filter((call) => call.url === COUNT_URL).length
}

function installBellApi(): RecordedCall[] {
  return installFakeApi({
    [`GET ${COUNT_URL}`]: ok({ unread: 1 }),
    "GET /api/v1/notifications?page=0&size=10": ok({ page: 0, size: 10, totalElements: 0, totalPages: 0, items: [] }),
  })
}

describe("useNotificationStream", () => {
  beforeEach(() => {
    FakeEventSource.instances = []
    useNotificationStore.getState().reset()
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it("T39 T23 opens the stream with the session cookie, loads once, and reloads at once when the server sends a 'notification' event (UNI-81 Q14)", async () => {
    // Given
    vi.stubGlobal("EventSource", FakeEventSource)
    const calls = installBellApi()

    // When
    renderHook(() => useNotificationStream(true))
    await vi.advanceTimersByTimeAsync(0)
    const afterLoad = countCalls(calls)
    FakeEventSource.instances[0].emit("notification")
    await vi.advanceTimersByTimeAsync(0)

    // Then
    expect(FakeEventSource.instances).toHaveLength(1)
    expect(FakeEventSource.instances[0].url).toBe("/api/v1/notifications/stream")
    expect(FakeEventSource.instances[0].withCredentials).toBe(true)
    expect(afterLoad).toBe(1)
    expect(countCalls(calls)).toBe(2)
  })

  it("T39 T23 reloads every 30 seconds even while the stream is open, so a proxy that holds events back costs seconds, not a notification (Q13 (2))", async () => {
    // Given
    vi.stubGlobal("EventSource", FakeEventSource)
    const calls = installBellApi()
    renderHook(() => useNotificationStream(true))
    await vi.advanceTimersByTimeAsync(0)
    FakeEventSource.instances[0].onopen?.()
    await vi.advanceTimersByTimeAsync(0)
    const beforePoll = countCalls(calls)

    // When
    await vi.advanceTimersByTimeAsync(POLL_INTERVAL_MS)

    // Then
    expect(POLL_INTERVAL_MS).toBe(30_000)
    expect(countCalls(calls)).toBe(beforePoll + 1)
  })

  it("T39 T23 without EventSource (an old browser or a test DOM) it does not fail and the polling still works", async () => {
    // Given
    const calls = installBellApi()

    // When
    renderHook(() => useNotificationStream(true))
    await vi.advanceTimersByTimeAsync(0)
    await vi.advanceTimersByTimeAsync(POLL_INTERVAL_MS)

    // Then
    expect(FakeEventSource.instances).toHaveLength(0)
    expect(countCalls(calls)).toBe(2)
  })

  it("T39 T23 does nothing while the person is not logged in, and closes the stream and stops polling when the page goes away", async () => {
    // Given
    vi.stubGlobal("EventSource", FakeEventSource)
    const calls = installBellApi()
    const anonymous = renderHook(() => useNotificationStream(false))
    await vi.advanceTimersByTimeAsync(POLL_INTERVAL_MS)
    expect(FakeEventSource.instances).toHaveLength(0)
    expect(calls).toHaveLength(0)
    anonymous.unmount()
    const loggedIn = renderHook(() => useNotificationStream(true))
    await vi.advanceTimersByTimeAsync(0)
    const beforeUnmount = countCalls(calls)

    // When
    loggedIn.unmount()
    await vi.advanceTimersByTimeAsync(POLL_INTERVAL_MS * 2)

    // Then
    expect(FakeEventSource.instances[0].closed).toBe(true)
    expect(countCalls(calls)).toBe(beforeUnmount)
  })
})
