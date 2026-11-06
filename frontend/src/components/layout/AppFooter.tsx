"use client"

import { SafetyCertificateOutlined } from "@ant-design/icons"
import { useTranslation } from "../../lib/i18n/i18nContext"

/**
 * Shared footer, styled after the security/copyright bar in `assets/` (UNI-75): a security line, copyright, and
 * static text for terms/privacy/contact. No real pages exist for those three yet, so they stay plain text, not
 * dead links.
 */
export function AppFooter() {
  const { t } = useTranslation()
  const year = new Date().getFullYear()

  return (
    <footer
      className="w-full border-t px-4 py-3 sm:px-6"
      style={{ borderColor: "var(--color-border)", backgroundColor: "var(--color-surface)" }}
    >
      <div className="mx-auto flex max-w-6xl flex-col items-center gap-2 text-center text-xs sm:flex-row sm:justify-between sm:text-left" style={{ color: "var(--color-text-muted)" }}>
        <span className="flex items-center gap-1.5">
          <SafetyCertificateOutlined style={{ color: "var(--color-primary)" }} aria-hidden />
          {t("layout.footerSecurity", { fallback: "Bảo mật theo tiêu chuẩn của Chính phủ Việt Nam" })}
        </span>
        <span>{t("layout.footerCopyright", { year, fallback: "© {{year}} UniPass. Tất cả quyền được bảo lưu." })}</span>
        <span className="flex flex-wrap items-center justify-center gap-x-2 gap-y-1">
          <span>{t("layout.footerTerms", { fallback: "Điều khoản sử dụng" })}</span>
          <span aria-hidden>·</span>
          <span>{t("layout.footerPrivacy", { fallback: "Chính sách bảo mật" })}</span>
          <span aria-hidden>·</span>
          <span>{t("layout.footerContact", { fallback: "Liên hệ" })}</span>
        </span>
      </div>
    </footer>
  )
}
