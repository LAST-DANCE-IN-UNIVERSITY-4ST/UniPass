"use client"

import Link from "next/link"
import { useTranslation } from "../lib/i18n/i18nContext"
import { hasSession, useAuthStore } from "../stores/authStore"

/**
 * 404. /dashboard and /tickets land here until their tasks build them (UNI-14 SPECS §1.4 mục 16), so a
 * logged-in user is offered /change-password, the only page with the logout button for now (§1.7 mục 29).
 */
export default function NotFound() {
  const { t } = useTranslation()
  const signedIn = useAuthStore((s) => hasSession(s.status))
  return (
    <div className="flex flex-col flex-1 items-center justify-center min-h-dvh bg-page p-6 text-center">
      <div className="max-w-md w-full bg-surface border border-border rounded-lg shadow-card p-8">
        <h2 className="text-3xl font-bold text-text mb-2">404</h2>
        <p className="text-base text-text-muted mb-6">
          {t("common.notFound", { fallback: "Không tìm thấy trang yêu cầu." })}
        </p>
        <Link
          href={signedIn ? "/change-password" : "/login"}
          className="inline-flex items-center justify-center min-h-12 px-6 py-3 rounded-md bg-primary hover:bg-primary-hover text-text-inverse font-semibold text-base shadow-card transition-colors no-underline"
        >
          {signedIn
            ? t("common.accountPage", { fallback: "Đổi mật khẩu hoặc đăng xuất" })
            : t("common.backToLogin", { fallback: "Quay lại đăng nhập" })}
        </Link>
      </div>
    </div>
  )
}
