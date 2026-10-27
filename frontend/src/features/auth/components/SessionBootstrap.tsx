"use client"

import { useEffect } from "react"
import { usePathname, useRouter } from "next/navigation"
import { useAuthStore } from "../../../stores/authStore"
import { restoreSession } from "../lib/restoreSession"

/**
 * Asks `GET /auth/me` once when the app opens, and sends the user to /login when the server ended the
 * session, where the notice is shown (UNI-14 SPECS §1.4 mục 15, 18; Q15 (2), (4)).
 */
export function SessionBootstrap() {
  const router = useRouter()
  const pathname = usePathname()
  const notice = useAuthStore((s) => s.notice)

  useEffect(() => {
    if (useAuthStore.getState().status === "unknown") void restoreSession()
  }, [])

  useEffect(() => {
    if (notice === "SESSION_ENDED" && pathname !== "/login") router.replace("/login")
  }, [notice, pathname, router])

  return null
}
