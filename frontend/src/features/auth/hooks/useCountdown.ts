"use client"

import { useCallback, useEffect, useState } from "react"

/** Shown on every code screen: a code lives 3 minutes (srs-01 UP-IAM-13; UNI-14 Q18). */
export const OTP_VALID_MINUTES = 3

/** The app waits this long before offering «Gửi lại mã» (srs-01 UP-IAM-22; UNI-14 Q18). */
export const RESEND_WAIT_SECONDS = 60

/**
 * Whole seconds left until a moment `seconds` after the start or the last `restart(n)`. It reads the clock each
 * second, so a late timer never stretches the wait (UNI-14 SPECS §1.3 mục 13).
 */
export function useCountdown(initialSeconds = 0): { secondsLeft: number; restart: (seconds: number) => void } {
  const [endsAt, setEndsAt] = useState<number>(() => Date.now() + initialSeconds * 1000)
  const [now, setNow] = useState<number>(() => Date.now())
  const secondsLeft = Math.max(0, Math.ceil((endsAt - now) / 1000))
  const running = secondsLeft > 0

  useEffect(() => {
    if (!running) return
    const timer = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(timer)
  }, [running])

  const restart = useCallback((seconds: number) => {
    const start = Date.now()
    setNow(start)
    setEndsAt(start + Math.max(0, seconds) * 1000)
  }, [])

  return { secondsLeft, restart }
}
