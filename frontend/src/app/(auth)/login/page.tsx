import type { Metadata } from "next"
import { LoginBanner } from "../../../features/auth/components/LoginBanner"
import { LoginForm } from "../../../features/auth/components/LoginForm"
import { SessionGate } from "../../../features/auth/components/SessionGate"

export const metadata: Metadata = {
  title: "Đăng nhập — UniPass Hà Nội",
  description: "Đăng nhập hệ thống vé liên thông Bus & Metro Hà Nội cho nhân viên và hành khách",
}

/** Login for staff and passengers in one form; a logged-in visitor goes to their landing page (UNI-14 SPECS §1.2, §1.4 mục 17). */
export default function LoginPage() {
  return (
    <main className="h-dvh w-full flex flex-col lg:flex-row bg-surface overflow-y-auto lg:overflow-hidden">
      <LoginBanner />
      <section className="lg:w-1/2 lg:h-full flex flex-col justify-between p-4 sm:p-6 lg:p-8 pb-[max(1rem,env(safe-area-inset-bottom))] bg-surface lg:overflow-y-auto">
        <SessionGate mode="guest">
          <LoginForm />
        </SessionGate>
      </section>
    </main>
  )
}
