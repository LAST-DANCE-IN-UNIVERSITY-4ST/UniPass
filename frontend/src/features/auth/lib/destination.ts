import type { CurrentUser } from "../../../types/auth"
import { nextFromLocation } from "./nextPath"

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

/**
 * Where a user goes right after login: the page the link wanted (`?next=`) when the address carries a safe one, otherwise the
 * landing page. A user who must change the password goes there first, whatever `next` says. Source: UNI-98 SPECS Q5 B.
 */
export function landingFor(user: Pick<CurrentUser, "userType" | "mustChangePassword">): string {
  return (user.mustChangePassword ? null : nextFromLocation()) ?? destinationFor(user)
}
