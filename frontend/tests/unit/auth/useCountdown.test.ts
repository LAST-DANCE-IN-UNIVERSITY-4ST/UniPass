import { act, renderHook } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { RESEND_WAIT_SECONDS, useCountdown } from "../../../src/features/auth/hooks/useCountdown"

describe("useCountdown", () => {
  it("U9 after restart(60) one second is left at 59 s and none at 60 s", () => {
    // Given
    vi.useFakeTimers()
    const { result } = renderHook(() => useCountdown())
    act(() => result.current.restart(RESEND_WAIT_SECONDS))

    // When
    act(() => {
      vi.advanceTimersByTime(59_000)
    })
    const afterFiftyNine = result.current.secondsLeft
    act(() => {
      vi.advanceTimersByTime(1_000)
    })

    // Then — Q18: «Gửi lại mã» waits 60 seconds
    expect(RESEND_WAIT_SECONDS).toBe(60)
    expect(afterFiftyNine).toBe(1)
    expect(result.current.secondsLeft).toBe(0)
  })
})
