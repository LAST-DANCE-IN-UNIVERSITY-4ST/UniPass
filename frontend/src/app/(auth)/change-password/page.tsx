import type { Metadata } from "next"
import { ChangePasswordForm } from "../../../features/auth/components/ChangePasswordForm"
import { LoginBanner } from "../../../features/auth/components/LoginBanner"
import { SessionGate } from "../../../features/auth/components/SessionGate"

export const metadata: Metadata = {
  title: "Đổi mật khẩu — UniPass",
  description: "Đổi mật khẩu tài khoản UniPass",
}

/** Change password for a logged-in user; a guest goes to /login (UNI-14 SPECS §1.7, Q19). */
export default function ChangePasswordPage() {
  return (
    <main className="h-dvh w-full flex flex-col lg:flex-row bg-surface overflow-y-auto lg:overflow-hidden">
      <LoginBanner />
      <section className="lg:w-1/2 lg:h-full flex flex-col justify-between p-4 sm:p-6 lg:p-8 pb-[max(1rem,env(safe-area-inset-bottom))] bg-surface lg:overflow-y-auto">
        <SessionGate mode="signedIn">
          <ChangePasswordForm />
        </SessionGate>
      </section>
    </main>
  )
}
