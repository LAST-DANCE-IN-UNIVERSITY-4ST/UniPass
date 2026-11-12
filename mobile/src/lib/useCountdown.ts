import { useCallback, useEffect, useState } from "react"

/** A whole-second countdown that stops at 0 (the OTP resend wait). `restart` begins again from a new value. */
export function useCountdown(initialSeconds: number): { secondsLeft: number; restart: (seconds?: number) => void } {
  const [secondsLeft, setSecondsLeft] = useState(initialSeconds)

  useEffect(() => {
    if (secondsLeft <= 0) return
    const timer = setTimeout(() => setSecondsLeft((seconds) => Math.max(0, seconds - 1)), 1_000)
    return () => clearTimeout(timer)
  }, [secondsLeft])

  const restart = useCallback((seconds?: number) => setSecondsLeft(seconds ?? initialSeconds), [initialSeconds])
  return { secondsLeft, restart }
}

/** A sign-up or reset code lives 3 minutes; "resend" is locked for 60 seconds after each send (UNI-14 SPECS §1.3 mục 13, Q18). */
export const OTP_VALID_MINUTES = 3
export const RESEND_WAIT_SECONDS = 60
