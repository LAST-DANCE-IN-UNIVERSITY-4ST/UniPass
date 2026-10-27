import type { Metadata } from "next"
import { LoginBanner } from "../../../features/auth/components/LoginBanner"
import { RegisterForm } from "../../../features/auth/components/RegisterForm"
import { SessionGate } from "../../../features/auth/components/SessionGate"

export const metadata: Metadata = {
  title: "Đăng ký tài khoản hành khách — UniPass",
  description: "Hành khách tự đăng ký tài khoản UniPass bằng email",
}

/** Passenger sign-up, in the same two-column frame as /login (UNI-14 SPECS §1.6, Q16). */
export default function RegisterPage() {
  return (
    <main className="h-dvh w-full flex flex-col lg:flex-row bg-surface overflow-y-auto lg:overflow-hidden">
      <LoginBanner />
      <section className="lg:w-1/2 lg:h-full flex flex-col justify-between p-4 sm:p-6 lg:p-8 pb-[max(1rem,env(safe-area-inset-bottom))] bg-surface lg:overflow-y-auto">
        <SessionGate mode="guest">
          <RegisterForm />
        </SessionGate>
      </section>
    </main>
  )
}
