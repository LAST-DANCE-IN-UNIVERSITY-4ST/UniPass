import type { CurrentUser } from "../../../types/auth"

/**
 * Where a logged-in user lands: the password change first when it is required, otherwise staff go to
 * /dashboard and passengers to /tickets (UNI-14 SPECS §1.4 mục 16; Q12 (d), Q19; srs-01 UP-IAM-23).
 */
export function destinationFor(user: Pick<CurrentUser, "userType" | "mustChangePassword">): string {
  if (user.mustChangePassword) return "/change-password"
  return user.userType === "STAFF" ? "/dashboard" : "/tickets"
}
