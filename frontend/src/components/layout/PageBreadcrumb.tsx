"use client"

import { type ReactNode } from "react"
import Link from "next/link"
import { Breadcrumb } from "antd"
import { HomeOutlined } from "@ant-design/icons"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { useAuthStore } from "../../stores/authStore"
import { destinationFor } from "../../features/auth/lib/destination"

export interface PageBreadcrumbProps {
  title: string
  /** Extra content on the right of the breadcrumb row, e.g. a status tag. */
  actions?: ReactNode
}

/**
 * The "Trang chủ > Tên trang" row alone, without PageHero's solid title band — for a screen whose own hero card
 * (e.g. HeroBanner) already shows the title, so the two do not stack as two redundant headers (bug found after
 * UNI-75: Mua vé and Ví điện tử each showed PageHero's band and HeroBanner right below it).
 */
export function PageBreadcrumb({ title, actions }: PageBreadcrumbProps) {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const homeHref = user ? destinationFor(user) : "/"

  return (
    <div className="flex items-center justify-between gap-3">
      <Breadcrumb
        items={[
          {
            title: (
              <Link href={homeHref} className="flex items-center gap-1.5 text-text-muted hover:text-primary">
                <HomeOutlined aria-hidden />
                <span>{t("layout.breadcrumbHome", { fallback: "Trang chủ" })}</span>
              </Link>
            ),
          },
          { title: <span className="font-medium text-text">{title}</span> },
        ]}
      />
      {actions}
    </div>
  )
}
