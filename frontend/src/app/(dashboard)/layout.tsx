import type { ReactNode } from "react"
import { ProtectedRoute } from "../../components/layout/ProtectedRoute"
import { AppShell } from "../../components/layout/AppShell"

/**
 * The session gate does not render the page until the login state is known, so Next cannot prove instant navigation.
 * Disable that check for the whole dashboard tree (Next 16). `instant = false` on a page does not turn the check off.
 */
export const instant = {
  unstable_disableValidation: true,
  unstable_disableDevValidation: true,
} as const

export default function DashboardLayout({ children }: { children: ReactNode }) {
  return (
    <ProtectedRoute>
      <AppShell>{children}</AppShell>
    </ProtectedRoute>
  )
}
