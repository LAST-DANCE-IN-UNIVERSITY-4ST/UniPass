import { redirect } from "next/navigation"

/**
 * The citizen ID is read and approved by the server at once (eKYC), so support agents no longer review identities. An old link or
 * bookmark lands on the fare concession review instead (UNI-90).
 */
export const instant = false

export default function Page() {
  redirect("/entitlements/review")
}
