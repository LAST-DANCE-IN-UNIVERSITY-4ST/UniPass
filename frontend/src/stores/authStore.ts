import { create } from "zustand"
import type { CurrentUser } from "../types/auth"

/**
 * `unknown` until `GET /auth/me` has answered; `passwordChangeRequired` when the session may only change
 * the password or log out (srs-01 UP-IAM-23, UP-IAM-27).
 */
export type SessionStatus = "unknown" | "anonymous" | "authenticated" | "passwordChangeRequired"

/** Why the login page shows a notice: the server refused the session with 401 (UNI-14 Q15 (4)). */
export type SessionNotice = "SESSION_ENDED"

export interface AuthState {
  status: SessionStatus
  user: CurrentUser | null
  notice: SessionNotice | null
  /** True after the person chose to log out: the login page then must not remember the page they left (`?next=`). */
  loggedOut: boolean
  signedIn: (user: CurrentUser) => void
  passwordChangeRequired: () => void
  anonymous: (loggedOut?: boolean) => void
  sessionEnded: () => void
  consumeNotice: () => SessionNotice | null
}

/**
 * Who is logged in, kept in memory only: the session itself is the HttpOnly SESSION cookie, so a reload
 * asks `GET /auth/me` again (UNI-14 SPECS §1.4 mục 14–15, Q15 (1)).
 */
export const useAuthStore = create<AuthState>()((set, get) => ({
  status: "unknown",
  user: null,
  notice: null,
  loggedOut: false,
  signedIn: (user) =>
    set({ status: user.mustChangePassword ? "passwordChangeRequired" : "authenticated", user, notice: null, loggedOut: false }),
  passwordChangeRequired: () => set((state) => ({ status: "passwordChangeRequired", user: state.user })),
  anonymous: (loggedOut = false) => set({ status: "anonymous", user: null, loggedOut }),
  sessionEnded: () => set({ status: "anonymous", user: null, notice: "SESSION_ENDED" }),
  consumeNotice: () => {
    const notice = get().notice
    set({ notice: null })
    return notice
  },
}))

/** True while the browser holds a session the server accepted (authenticated or waiting for a password change). */
export function hasSession(status: SessionStatus): boolean {
  return status === "authenticated" || status === "passwordChangeRequired"
}
