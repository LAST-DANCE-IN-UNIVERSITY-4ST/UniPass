"use client"

import { useEffect, useState } from "react"
import { getMyIdentityStatus } from "../../../services/identityService"

/** How far the citizen ID has got. A filed card that is still waiting for staff is not "missing". */
export type IdentityGate = "loading" | "verified" | "pending" | "missing"

/** The QR card needs a filed citizen ID. Pending means the photos are already in and staff have not finished (UNI-90). */
export function useIdentityGate(): IdentityGate {
  const [gate, setGate] = useState<IdentityGate>("loading")
  useEffect(() => {
    let cancelled = false
    void getMyIdentityStatus()
      .then((status) => {
        if (cancelled) return
        if (status.reviewStatus === "APPROVED" || status.verifiedEnoughForEntitlement) {
          setGate("verified")
          return
        }
        if (status.reviewStatus === "PENDING") {
          setGate("pending")
          return
        }
        setGate("missing")
      })
      .catch(() => {
        if (!cancelled) setGate("missing")
      })
    return () => {
      cancelled = true
    }
  }, [])
  return gate
}

/** True when the rider's citizen ID is verified, false when not, null while it loads. */
export function useIdentityVerified(): boolean | null {
  const gate = useIdentityGate()
  if (gate === "loading") return null
  return gate === "verified"
}
