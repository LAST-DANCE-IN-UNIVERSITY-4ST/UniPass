"use client"

import { Tag } from "antd"
import { useTranslation } from "../../lib/i18n/i18nContext"

type ReviewStatusTagProps = {
  status: string | null | undefined
}

/** Colored tag for PENDING / APPROVED / REJECTED; label follows active locale (vi/en). */
export function ReviewStatusTag({ status }: ReviewStatusTagProps) {
  const { t } = useTranslation()
  const value = (status ?? "").toUpperCase()
  const color =
    value === "PENDING" ? "processing" : value === "APPROVED" ? "success" : value === "REJECTED" ? "error" : "default"
  const label =
    value === "APPROVED"
      ? t("profile.benefits.approved", { fallback: "Đã duyệt" })
      : value === "PENDING"
        ? t("profile.benefits.pending", { fallback: "Chờ duyệt" })
        : value === "REJECTED"
          ? t("profile.benefits.rejected", { fallback: "Bị từ chối" })
          : status?.trim() || "—"
  return (
    <Tag color={color} className="!m-0 font-semibold">
      {label}
    </Tag>
  )
}