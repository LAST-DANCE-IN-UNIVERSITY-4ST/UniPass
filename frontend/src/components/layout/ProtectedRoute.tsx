"use client"

import React, { useEffect, type ReactNode } from "react"
import { usePathname, useRouter } from "next/navigation"
import { Spin } from "antd"
import { useAuthStore } from "../../stores/authStore"
import { destinationFor } from "../../features/auth/lib/destination"
import { loginHrefFor } from "../../features/auth/lib/nextPath"
import { canAccessRoute } from "./navConfig"

export interface ProtectedRouteProps {
  children: ReactNode
}

/**
 * Ensures user is authenticated, has satisfied password change requirements,
 * and is accessing routes allowed for their UserType (STAFF vs PASSENGER) and roles/permissions.
 */
export function ProtectedRoute({ children }: ProtectedRouteProps) {
  const router = useRouter()
  const pathname = usePathname()
  const status = useAuthStore((s) => s.status)
  const user = useAuthStore((s) => s.user)
  const loggedOut = useAuthStore((s) => s.loggedOut)

  useEffect(() => {
    if (status === "anonymous") {
      // Remember the page, so a link from an email opens it after login (UNI-98 Q5 B).
      // After a chosen logout the next person must not land on the page this one left (an account of another operator gets 403).
      router.replace(loggedOut ? "/login" : loginHrefFor(pathname, window.location.search))
      return
    }
    if (status === "passwordChangeRequired") {
      if (pathname !== "/change-password") {
        router.replace("/change-password")
      }
      return
    }
    if (status === "authenticated" && user) {
      if (!canAccessRoute(pathname, user)) {
        router.replace(destinationFor(user))
      }
    }
  }, [status, user, loggedOut, pathname, router])

  if (
    status === "unknown" ||
    status === "anonymous" ||
    (status === "passwordChangeRequired" && pathname !== "/change-password")
  ) {
    return (
      <div className="flex flex-1 items-center justify-center min-h-dvh bg-page">
        <Spin size="large" />
      </div>
    )
  }

  if (user && !canAccessRoute(pathname, user)) {
    return (
      <div className="flex flex-1 items-center justify-center min-h-dvh bg-page">
        <Spin size="large" />
      </div>
    )
  }

  return <>{children}</>
}
