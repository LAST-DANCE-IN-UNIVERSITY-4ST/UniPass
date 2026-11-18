import type { CurrentUser } from "../../../types/auth"

/**
 * Where a logged-in user lands. Password change comes first. On the log viewer host
 * (NEXT_PUBLIC_APP_MODE=logview) everyone lands on /logs. Otherwise staff go to /dashboard
 * and passengers to /home (UNI-14 SPECS §1.4 mục 16; Q12 (d), Q19; srs-01 UP-IAM-23; UNI-80 Q2).
 */
export function destinationFor(user: Pick<CurrentUser, "userType" | "mustChangePassword">): string {
  if (user.mustChangePassword) return "/change-password"
  if (process.env.NEXT_PUBLIC_APP_MODE === "logview") return "/logs"
  return user.userType === "STAFF" ? "/dashboard" : "/home"
}
