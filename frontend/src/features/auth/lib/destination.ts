import type { CurrentUser } from "../../../types/auth"
import { canAccessRoute, getNavItemsForUser, type NavUser } from "../../../components/layout/navConfig"
import { nextFromLocation } from "./nextPath"

type LandingUser = NavUser & Pick<CurrentUser, "mustChangePassword">

/**
 * The first available staff menu item doubles as the home link. This takes gate staff to /gate,
 * AI accounts to /ai-models and managers to /dashboard without redirecting to a restricted page.
 */
export function destinationFor(user: LandingUser): string {
  if (user.mustChangePassword) return "/change-password"
  if (process.env.NEXT_PUBLIC_APP_MODE === "logview") return "/logs"
  if (user.userType === "PASSENGER") return "/home"
  return getNavItemsForUser(user)[0]?.href ?? "/dashboard"
}

/**
 * Where a user goes right after login: the page the link wanted (`?next=`) when the address carries a safe one, otherwise the
 * landing page. A user who must change the password goes there first, whatever `next` says. Source: UNI-98 SPECS Q5 B.
 */
export function landingFor(user: LandingUser): string {
  const next = user.mustChangePassword ? null : nextFromLocation()
  if (next && (!user.roles || canAccessRoute(next.split(/[?#]/, 1)[0], user))) return next
  return destinationFor(user)
}
