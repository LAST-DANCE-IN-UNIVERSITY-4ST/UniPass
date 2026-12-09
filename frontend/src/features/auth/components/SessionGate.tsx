"use client"

import React, { useEffect, type ReactNode } from "react"
import { useRouter } from "next/navigation"
import { Spin } from "antd"
import { useAuthStore, type AuthState } from "../../../stores/authStore"
import { destinationFor, landingFor } from "../lib/destination"

export interface SessionGateProps {
  /** `guest`: pages for people not logged in; `signedIn`: pages that need a session. */
  mode: "guest" | "signedIn"
  children: ReactNode
}

/** Where this page must send the visitor, or null to stay (UNI-14 SPECS §1.4 mục 16–17, §1.7 mục 28). */
function redirectFor(mode: SessionGateProps["mode"], state: Pick<AuthState, "status" | "user">): string | null {
  if (mode === "signedIn") return state.status === "anonymous" ? "/login" : null
  if (state.status === "passwordChangeRequired") return "/change-password"
  // A logged-in visitor of /login goes where the link wanted (`next`), unless the password must change first (UNI-98 Q5 B).
  if (state.status === "authenticated" && state.user) {
    return landingFor(state.user)
  }
  return null
}

/** Shows the page only to the right visitors: logged-in users leave /login and /register; guests leave signed-in pages. */
export function SessionGate({ mode, children }: SessionGateProps) {
  const router = useRouter()
  const status = useAuthStore((s) => s.status)
  const user = useAuthStore((s) => s.user)
  const target = redirectFor(mode, { status, user })

  useEffect(() => {
    if (target) router.replace(target)
  }, [target, router])

  if (status === "unknown" || target) {
    return (
      <div className="flex flex-1 items-center justify-center min-h-48">
        <Spin size="large" />
      </div>
    )
  }
  return <>{children}</>
}
