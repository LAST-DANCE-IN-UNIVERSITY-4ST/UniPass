"use client"

import { Progress, Typography } from "antd"
import { CloseOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { UploadItem } from "../lib/useEvidenceUploads"

type EvidenceUploadProgressProps = {
  items: UploadItem[]
  onDismiss: (id: number) => void
}

/** One progress bar for each file on its way: the bytes sent, then "saving" while the server stores the file, or its error (UNI-86). */
export function EvidenceUploadProgress({ items, onDismiss }: EvidenceUploadProgressProps) {
  const { t } = useTranslation()
  if (items.length === 0) return null

  return (
    <div className="space-y-2" aria-live="polite">
      {items.map((item) => (
        <div key={item.id} className="rounded-lg border border-border bg-surface px-3 py-2">
          <div className="flex items-center justify-between gap-2">
            <span className="min-w-0 truncate text-xs font-medium text-text" title={item.name}>
              {item.name}
            </span>
            {item.phase === "error" ? (
              <button
                type="button"
                aria-label={t("common.close", { fallback: "Đóng" })}
                onClick={() => onDismiss(item.id)}
                className="shrink-0 text-text-muted"
              >
                <CloseOutlined />
              </button>
            ) : (
              <span className="shrink-0 text-[11px] text-text-muted">
                {item.phase === "saving"
                  ? t("common.uploadSaving", { fallback: "Đang lưu vào kho..." })
                  : `${t("common.uploadSending", { fallback: "Đang tải lên" })} ${item.percent}%`}
              </span>
            )}
          </div>
          <Progress
            percent={item.percent}
            size="small"
            showInfo={false}
            status={item.phase === "error" ? "exception" : "active"}
          />
          {item.phase === "error" ? (
            <Typography.Text type="danger" className="mt-0.5 block text-[11px]">
              {item.error ?? t("common.uploadFailed", { fallback: "Tải lên thất bại" })}
            </Typography.Text>
          ) : null}
        </div>
      ))}
    </div>
  )
}
