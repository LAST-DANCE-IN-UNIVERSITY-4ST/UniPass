"use client"

import React, { type ComponentType } from "react"
import Link from "next/link"
import { Breadcrumb, Tag } from "antd"
import { HomeOutlined, AppstoreOutlined } from "@ant-design/icons"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { useAuthStore } from "../../stores/authStore"
import { destinationFor } from "../../features/auth/lib/destination"

export interface PagePlaceholderProps {
  title: string
  description?: string
  icon?: ComponentType<{ className?: string }>
}

/**
 * Standard page card placeholder for routes that do not have feature content yet (UNI-44 SPECS §1.4).
 * Uses strictly design tokens without raw hex or Tailwind default palette classes.
 */
export function PagePlaceholder({ title, description, icon: IconComponent }: PagePlaceholderProps) {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const homeHref = user ? destinationFor(user) : "/"
  const DisplayIcon = IconComponent ?? AppstoreOutlined

  return (
    <div className="flex flex-col gap-6 w-full">
      <div className="flex items-center justify-between">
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
            {
              title: <span className="font-medium text-text">{title}</span>,
            },
          ]}
        />
        <Tag color="success" className="m-0 font-medium">
          {t("layout.pagePlaceholderTag", { fallback: "Đang phát triển" })}
        </Tag>
      </div>

      <div className="bg-surface rounded-xl border border-border shadow-card p-6 sm:p-10 flex flex-col items-center justify-center text-center">
        <div className="w-16 h-16 rounded-2xl bg-primary-soft flex items-center justify-center mb-4 text-primary text-2xl">
          <DisplayIcon aria-hidden />
        </div>
        <h1 className="text-xl sm:text-2xl font-bold text-text mb-2">{title}</h1>
        <p className="text-sm sm:text-base text-text-muted max-w-md mx-auto">
          {description ?? t("layout.pagePlaceholderDesc", {
            fallback: "Tính năng đang được tích hợp và sẽ hoàn thiện ở các tác vụ tiếp theo.",
          })}
        </p>
      </div>
    </div>
  )
}
