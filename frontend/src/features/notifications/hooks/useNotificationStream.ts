"use client"

import { useEffect } from "react"
import { apiBasePath } from "../../../lib/api/apiClient"
import { useNotificationStore } from "../../../stores/notificationStore"

/** Safety-net polling period (UNI-81 Q13 (2), Q14). */
export const POLL_INTERVAL_MS = 30_000

/**
 * Keeps the bell current while `enabled`: it loads once, listens to the SSE stream and reloads on each "notification"
 * event (instant), and also reloads every 30 seconds and when the tab becomes visible again. The polling does not depend
 * on the stream state: a proxy that buffers the stream, or a Redis outage, only costs seconds and never a notification
 * (UNI-81 B7, Q13 (2), Q14).
 */
export function useNotificationStream(enabled: boolean): void {
  const refresh = useNotificationStore((s) => s.refresh)
  const bumpLiveTick = useNotificationStore((s) => s.bumpLiveTick)
  const reset = useNotificationStore((s) => s.reset)

  useEffect(() => {
    if (!enabled) {
      reset()
      return
    }
    void refresh()

    // No EventSource (an old browser, server rendering, a test DOM): the polling below keeps the bell current.
    const source = typeof EventSource === "undefined" ? null : new EventSource(`${apiBasePath()}/notifications/stream`, { withCredentials: true })
    if (source) {
      source.onopen = () => {
        void refresh()
      }
      // Redis → SSE push when FMC (or anyone) creates a notification; bump liveTick so profile verify refreshes without reload.
      source.addEventListener("notification", () => {
        bumpLiveTick()
        void refresh()
      })
    }

    const timer = window.setInterval(() => {
      void refresh()
    }, POLL_INTERVAL_MS)
    const onVisible = () => {
      if (document.visibilityState === "visible") {
        bumpLiveTick()
        void refresh()
      }
    }
    document.addEventListener("visibilitychange", onVisible)

    return () => {
      window.clearInterval(timer)
      document.removeEventListener("visibilitychange", onVisible)
      source?.close()
    }
  }, [enabled, refresh, bumpLiveTick, reset])
}
