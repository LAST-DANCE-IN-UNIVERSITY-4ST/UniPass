"use client"

import React, { type ComponentType } from "react"
import { Tag } from "antd"
import { AppstoreOutlined } from "@ant-design/icons"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { PageHero } from "./PageHero"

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
  const DisplayIcon = IconComponent ?? AppstoreOutlined

  return (
    <div className="flex flex-col gap-6 w-full">
      <PageHero
        icon={DisplayIcon}
        title={title}
        badge={
          <Tag className="!m-0 !border-none !bg-surface/20 !text-text-inverse">
            {t("layout.pagePlaceholderTag", { fallback: "Đang phát triển" })}
          </Tag>
        }
      />

      <div className="bg-surface rounded-xl border border-border shadow-card p-6 sm:p-10 flex flex-col items-center justify-center text-center">
        <div className="w-16 h-16 rounded-2xl bg-primary-soft flex items-center justify-center mb-4 text-primary text-2xl">
          <DisplayIcon aria-hidden />
        </div>
        <p className="text-sm sm:text-base text-text-muted max-w-md mx-auto">
          {description ?? t("layout.pagePlaceholderDesc", {
            fallback: "Tính năng đang được tích hợp và sẽ hoàn thiện ở các tác vụ tiếp theo.",
          })}
        </p>
      </div>
    </div>
  )
}
