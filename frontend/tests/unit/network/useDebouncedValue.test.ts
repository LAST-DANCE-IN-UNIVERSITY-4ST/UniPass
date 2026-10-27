import { act, renderHook } from "@testing-library/react"
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { useDebouncedValue } from "../../../src/features/network/hooks/useDebouncedValue"

describe("useDebouncedValue", () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })
  afterEach(() => {
    vi.useRealTimers()
  })

  it("U7 does not update before 300ms then updates after", () => {
    // Given — UNI-51 Q4
    const { result, rerender } = renderHook(
      ({ value }) => useDebouncedValue(value, 300),
      { initialProps: { value: "" } },
    )

    // When — type before debounce elapses
    rerender({ value: "ME" })
    act(() => {
      vi.advanceTimersByTime(299)
    })

    // Then — still old
    expect(result.current).toBe("")

    // When — past 300ms
    act(() => {
      vi.advanceTimersByTime(1)
    })

    // Then
    expect(result.current).toBe("ME")
  })
})
