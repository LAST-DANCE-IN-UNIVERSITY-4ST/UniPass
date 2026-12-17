/** Query name that carries the page to return to after login (UNI-98 Q5 B). */
export const NEXT_PARAM = "next"

const MAX_NEXT_LENGTH = 2000
const AUTH_PAGES = ["/login", "/register"]

/** True when the path is a login or register page, which never counts as a place to return to. */
function isAuthPage(path: string): boolean {
  const pathOnly = path.split(/[?#]/, 1)[0]
  return AUTH_PAGES.some((page) => pathOnly === page || pathOnly.startsWith(`${page}/`))
}

/**
 * The in-site path to open after login, or null. Only a path that starts with exactly one slash is accepted, so the value
 * cannot send the person to another site (`//host`, `/\host`, `https://host`, `javascript:`). Source: UNI-98 SPECS Q5 B.
 */
export function safeNextPath(raw: string | null | undefined): string | null {
  if (typeof raw !== "string" || raw.length === 0 || raw.length > MAX_NEXT_LENGTH) return null
  if (!raw.startsWith("/") || raw.startsWith("//")) return null
  if (raw.includes("\\") || /[\u0000-\u001f\u007f]/.test(raw)) return null
  if (isAuthPage(raw)) return null
  return raw
}

/** The login address that remembers the page the person wanted; a login or register page is not remembered. */
export function loginHrefFor(pathname: string, search: string): string {
  const target = `${pathname}${search}`
  return safeNextPath(target) === null ? "/login" : `/login?${NEXT_PARAM}=${encodeURIComponent(target)}`
}

/** The safe `next` of the current browser address, or null (also null on the server). */
export function nextFromLocation(): string | null {
  if (typeof window === "undefined") return null
  return safeNextPath(new URLSearchParams(window.location.search).get(NEXT_PARAM))
}
