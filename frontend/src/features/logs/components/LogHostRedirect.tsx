"use client"

import { useEffect } from "react"
import { usePathname, useRouter } from "next/navigation"

const AUTH_PREFIXES = ["/login", "/register", "/policy", "/change-password"]

function isAuthPath(pathname: string): boolean {
  return AUTH_PREFIXES.some((prefix) => pathname === prefix || pathname.startsWith(`${prefix}/`))
}

/**
 * The log host (NEXT_PUBLIC_APP_MODE=logview) only serves /logs plus the sign-in pages.
 * The passenger app hides /logs.
 */
export function LogHostRedirect() {
  const pathname = usePathname()
  const router = useRouter()

  useEffect(() => {
    const logHost = process.env.NEXT_PUBLIC_APP_MODE === "logview"
    if (!logHost) {
      if (pathname === "/logs" || pathname.startsWith("/logs/")) router.replace("/")
      return
    }
    if (isAuthPath(pathname) || pathname === "/logs") return
    router.replace("/logs")
  }, [pathname, router])

  return null
}
