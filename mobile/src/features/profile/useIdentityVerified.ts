import { useEffect, useState } from "react"
import { getMyIdentityStatus } from "../../services/identityService"

/** True when the rider's citizen ID is verified, false when not, null while it loads. The QR card needs it (UNI-90, answer of 16/11/2026). */
export function useIdentityVerified(version = 0): boolean | null {
  const [verified, setVerified] = useState<boolean | null>(null)
  useEffect(() => {
    let cancelled = false
    void getMyIdentityStatus()
      .then((status) => {
        if (!cancelled) setVerified(status.reviewStatus === "APPROVED" || status.verifiedEnoughForEntitlement)
      })
      .catch(() => {
        if (!cancelled) setVerified(false)
      })
    return () => {
      cancelled = true
    }
  }, [version])
  return verified
}
