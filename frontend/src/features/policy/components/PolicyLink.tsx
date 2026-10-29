"use client"

import React from "react"
import Link from "next/link"
import { FileTextOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"

/** Link from the login and sign-up forms to the public /policy page (UNI-49 SPECS Q11). */
export function PolicyLink() {
  const { t } = useTranslation()
  return (
    <p className="text-sm text-center m-0">
      <Link href="/policy" className="inline-flex items-center gap-1.5 min-h-12 font-medium text-text-muted hover:text-primary">
        <FileTextOutlined aria-hidden />
        {t("policy.link", { fallback: "Chính sách và quy định" })}
      </Link>
    </p>
  )
}
