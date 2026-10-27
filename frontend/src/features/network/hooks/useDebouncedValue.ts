"use client"

import { useEffect, useState } from "react"

/** Returns `value` after `delayMs` of stability — for search typing only (UNI-51 Q4). */
export function useDebouncedValue<T>(value: T, delayMs: number): T {
  const [debounced, setDebounced] = useState(value)
  useEffect(() => {
    const handle = window.setTimeout(() => setDebounced(value), delayMs)
    return () => window.clearTimeout(handle)
  }, [value, delayMs])
  return debounced
}
