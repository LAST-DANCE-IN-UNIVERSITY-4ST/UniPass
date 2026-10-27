"use client"

import React, { useEffect, type ReactNode } from "react"
import { usePathname, useRouter } from "next/navigation"
import { Spin } from "antd"
import { useAuthStore } from "../../stores/authStore"
import { destinationFor } from "../../features/auth/lib/destination"
import { isAllowedRoute } from "./navConfig"

export interface ProtectedRouteProps {
  children: ReactNode
}

/**
 * Ensures user is authenticated, has satisfied password change requirements,
 * and is accessing routes allowed for their UserType (STAFF vs PASSENGER) (UNI-44 SPECS §1.5).
 */
export function ProtectedRoute({ children }: ProtectedRouteProps) {
  const router = useRouter()
  const pathname = usePathname()
  const status = useAuthStore((s) => s.status)
  const user = useAuthStore((s) => s.user)

  useEffect(() => {
    if (status === "anonymous") {
      router.replace("/login")
      return
    }
    if (status === "passwordChangeRequired") {
      if (pathname !== "/change-password") {
        router.replace("/change-password")
      }
      return
    }
    if (status === "authenticated" && user) {
      if (!isAllowedRoute(pathname, user.userType)) {
        router.replace(destinationFor(user))
      }
    }
  }, [status, user, pathname, router])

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

  if (user && !isAllowedRoute(pathname, user.userType)) {
    return (
      <div className="flex flex-1 items-center justify-center min-h-dvh bg-page">
        <Spin size="large" />
      </div>
    )
  }

  return <>{children}</>
}
