"use client"

import React from "react"
import { Dropdown } from "antd"
import type { MenuProps } from "antd"
import { DownOutlined, GlobalOutlined } from "@ant-design/icons"
import { useTranslation, type Locale } from "../lib/i18n/i18nContext"

const LOCALES: readonly Locale[] = ["vi", "en"]

function isLocale(value: string): value is Locale {
  return LOCALES.some((locale) => locale === value)
}

/** VI / EN switch shown at the top of the auth pages (`unipass-frontend-i18n`). */
export function LanguageSwitcher() {
  const { t, locale, setLocale } = useTranslation()

  const items: MenuProps["items"] = [
    { key: "vi", label: <span className="text-sm">Tiếng Việt (VI)</span> },
    { key: "en", label: <span className="text-sm">English (EN)</span> },
  ]

  return (
    <Dropdown
      menu={{
        items,
        selectable: true,
        selectedKeys: [locale],
        onClick: ({ key }) => {
          if (isLocale(key)) setLocale(key)
        },
      }}
      trigger={["click"]}
      placement="bottomRight"
    >
      <button
        type="button"
        aria-label={t("common.chooseLanguage", { fallback: "Choose language" })}
        className="flex items-center gap-1.5 min-h-12 px-3 rounded-md border border-border bg-surface hover:bg-surface-muted text-text text-sm cursor-pointer transition-colors"
      >
        <GlobalOutlined className="text-primary" aria-hidden />
        <span className="font-semibold">{locale.toUpperCase()}</span>
        <DownOutlined className="text-xs text-text-muted" aria-hidden />
      </button>
    </Dropdown>
  )
}
