import { useEffect, useState } from "react"

/** The current time, refreshed every `everyMs`. Screens read it so a countdown never calls `Date.now()` while rendering. */
export function useNow(everyMs: number): number {
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), everyMs)
    return () => clearInterval(timer)
  }, [everyMs])
  return now
}
