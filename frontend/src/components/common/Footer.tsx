"use client"

import React from "react"
import Image from "next/image"
import Link from "next/link"
import { FloatButton } from "antd"
import { MailOutlined, PhoneOutlined } from "@ant-design/icons"
import { useTranslation } from "../../lib/i18n/i18nContext"

/** Contact details given by the product owner (UNI-49 SPECS Q13); not translated. */
const CONTACT_PHONE = "0123456789"
const CONTACT_EMAIL = "fmc@unipass.vn"

interface FooterLink {
  key: string
  href: string
  external?: boolean
}

/** Column "Liên kết": app pages and the two official sites cited in can-cu-qd-3316.md §1, §5.3 (UNI-49 SPECS Q14). */
const SITE_LINKS: readonly FooterLink[] = [
  { key: "policy", href: "/policy" },
  { key: "login", href: "/login" },
  { key: "register", href: "/register" },
  { key: "department", href: "https://soxaydung.hanoi.gov.vn", external: true },
  { key: "eticket", href: "https://vedientuonline.com.vn", external: true },
]

/** Column "Văn bản áp dụng": each line opens the Rules tab of /policy (UNI-49 SPECS Q15 B). */
const LEGAL_DOCUMENT_KEYS: readonly string[] = ["qd3316", "qd3553", "nq07", "qd5290", "qd3680"]

const LINK_CLASS = "text-text-inverse/85 hover:text-text-inverse hover:underline"

/** Column heading shared by the three text columns. */
function ColumnTitle({ children }: { children: React.ReactNode }) {
  return <h2 className="text-sm font-bold uppercase tracking-wide text-text-inverse mt-0 mb-3">{children}</h2>
}

/**
 * Site footer for public pages: logo, contact, links, applicable documents, copyright and a back-to-top button
 * (UNI-49 SPECS Q13–Q18). Same green as the header; reusable on any page that needs it.
 */
export function Footer() {
  const { t } = useTranslation()

  return (
    <footer className="w-full text-text-inverse pb-[env(safe-area-inset-bottom)]" style={{ background: "var(--gradient-hero)" }}>
      <div className="max-w-6xl mx-auto px-4 sm:px-6 py-8 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-8 text-sm">
        <div className="flex flex-col items-start gap-3">
          <div className="flex items-center gap-3">
            <Image
              src="/images/fmc-logo.svg"
              alt={t("auth.banner.logoAlt", { fallback: "Biểu trưng Trung tâm Quản lý và Điều hành giao thông Thành phố" })}
              width={56}
              height={56}
              className="w-14 h-14 shrink-0"
            />
            <span className="text-xl font-extrabold tracking-wide">UniPass</span>
          </div>
          <p className="m-0 text-text-inverse/80 leading-relaxed">
            {t("footer.tagline", { fallback: "Hệ thống vé liên thông xe buýt – metro Hà Nội" })}
          </p>
        </div>

        <div>
          <ColumnTitle>{t("footer.contact.title", { fallback: "Thông tin liên hệ" })}</ColumnTitle>
          <ul className="list-none m-0 p-0 space-y-2 text-text-inverse/85 leading-relaxed">
            <li>{t("footer.contact.department", { fallback: "Sở Giao thông Vận tải Hà Nội" })}</li>
            <li>{t("footer.contact.center", { fallback: "Trung tâm Quản lý và Điều hành giao thông Thành phố" })}</li>
            <li className="flex items-center gap-2">
              <PhoneOutlined aria-hidden />
              <span>
                {t("footer.contact.phoneLabel", { fallback: "Số điện thoại:" })}{" "}
                <a href={`tel:${CONTACT_PHONE}`} className={LINK_CLASS}>
                  {CONTACT_PHONE}
                </a>
              </span>
            </li>
            <li className="flex items-center gap-2">
              <MailOutlined aria-hidden />
              <span>
                {t("footer.contact.emailLabel", { fallback: "Email:" })}{" "}
                <a href={`mailto:${CONTACT_EMAIL}`} className={LINK_CLASS}>
                  {CONTACT_EMAIL}
                </a>
              </span>
            </li>
          </ul>
        </div>

        <nav aria-label={t("footer.links.title", { fallback: "Liên kết" })}>
          <ColumnTitle>{t("footer.links.title", { fallback: "Liên kết" })}</ColumnTitle>
          <ul className="list-none m-0 p-0 space-y-2">
            {SITE_LINKS.map((link) => (
              <li key={link.key}>
                {link.external ? (
                  <a href={link.href} target="_blank" rel="noopener noreferrer" className={LINK_CLASS}>
                    {t(`footer.links.${link.key}`)}
                  </a>
                ) : (
                  <Link href={link.href} className={LINK_CLASS}>
                    {t(`footer.links.${link.key}`)}
                  </Link>
                )}
              </li>
            ))}
          </ul>
        </nav>

        <div>
          <ColumnTitle>{t("footer.legal.title", { fallback: "Văn bản áp dụng" })}</ColumnTitle>
          <ul className="list-none m-0 p-0 space-y-2">
            {LEGAL_DOCUMENT_KEYS.map((key) => (
              <li key={key}>
                {/* A plain anchor: on /policy itself the browser fires `hashchange`, which opens the Rules tab. */}
                <a href="/policy#rules" className={LINK_CLASS}>
                  {t(`footer.legal.${key}`)}
                </a>
              </li>
            ))}
          </ul>
        </div>
      </div>

      <div className="border-t border-text-inverse/20">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 py-3 text-center text-xs text-text-inverse/80">
          <p className="m-0 font-medium">
            {t("footer.copyright", {
              fallback: "© 2026 - Sở Giao thông Vận tải Hà Nội • Trung tâm Quản lý và Điều hành giao thông thành phố Hà Nội",
            })}
          </p>
          <p className="mt-0.5 mb-0">{t("footer.version", { fallback: "Phiên bản 1.0.0" })}</p>
        </div>
      </div>

      <FloatButton.BackTop type="primary" tooltip={t("footer.backToTop", { fallback: "Lên đầu trang" })} />
    </footer>
  )
}
