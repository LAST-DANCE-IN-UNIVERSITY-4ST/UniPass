"use client"

import { useState } from "react"
import { DownloadOutlined, UploadOutlined } from "@ant-design/icons"
import { Button, Radio } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { TableExportFormat } from "../lib/tableExport"
import { DashboardModal } from "../lib/dashboardOverlayModal"

type Props = {
  disabled?: boolean
  loading?: boolean
  size?: "small" | "middle" | "large"
  /** Overrides the default table-export hint when the file is not a single table. */
  hint?: string
  onExport: (format: TableExportFormat) => Promise<void>
}

/** Opens a modal to pick CSV, Excel or PDF, then runs the caller’s export (same filters and sort as the table). */
export function TableExportModal({ disabled, loading, size = "middle", hint, onExport }: Props) {
  const { t } = useTranslation()
  const [open, setOpen] = useState(false)
  const [format, setFormat] = useState<TableExportFormat>("csv")
  const [running, setRunning] = useState(false)

  const close = () => {
    if (!running) setOpen(false)
  }

  const confirm = async () => {
    setRunning(true)
    try {
      await onExport(format)
      setOpen(false)
    } finally {
      setRunning(false)
    }
  }

  return (
    <>
      <Button
        type="primary"
        size={size}
        className="border-none shadow-none transition-opacity hover:!opacity-90 disabled:hover:!opacity-100"
        icon={<UploadOutlined aria-hidden />}
        disabled={disabled}
        loading={loading && !open}
        onClick={() => setOpen(true)}
      >
        {t("dashboard.stats.export", { fallback: "Xuất" })}
      </Button>
      <DashboardModal
        open={open}
        title={t("dashboard.stats.exportModalTitle", { fallback: "Xuất dữ liệu" })}
        onCancel={close}
        footer={[
          <Button key="cancel" onClick={close} disabled={running}>
            {t("common.cancel", { fallback: "Hủy" })}
          </Button>,
          <Button key="ok" type="primary" loading={running} disabled={disabled} icon={<DownloadOutlined aria-hidden />} onClick={() => void confirm()}>
            {t("dashboard.stats.exportDownload", { fallback: "Tải xuống" })}
          </Button>,
        ]}
      >
        <p className="m-0 mb-3 text-sm text-text-muted">
          {hint ?? t("dashboard.stats.exportModalHint", { fallback: "File gồm toàn bộ dòng khớp bộ lọc và sắp xếp hiện tại trên bảng." })}
        </p>
        <Radio.Group className="flex flex-col gap-2" value={format} onChange={(event) => setFormat(event.target.value as TableExportFormat)}>
          <Radio value="csv">{t("dashboard.stats.exportFormat.csv", { fallback: "CSV (mở bằng Excel, Sheets)" })}</Radio>
          <Radio value="excel">{t("dashboard.stats.exportFormat.excel", { fallback: "Excel (.xls)" })}</Radio>
          <Radio value="pdf">{t("dashboard.stats.exportFormat.pdf", { fallback: "PDF" })}</Radio>
        </Radio.Group>
      </DashboardModal>
    </>
  )
}