"use client"

import React, { useEffect, useRef, useState } from "react"
import { App, Button, Modal } from "antd"
import { DownloadOutlined, FilePdfOutlined, PrinterOutlined } from "@ant-design/icons"
import type { PdfDocDefinition } from "pdfmake/build/pdfmake"
import { createPdfReportBlob, loadReportBranding, savePdfBlob } from "../lib/pdfReport"
import { formatDateTime } from "../lib/clearingFormat"
import type { ReportMeta } from "../lib/reportDocs"
import { useAuthStore } from "../../../stores/authStore"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { Translate } from "../../../lib/i18n/i18nContext"

interface PrintReportButtonProps {
  fileName: string
  label?: string
  buildDefinition: (meta: ReportMeta, t: Translate) => PdfDocDefinition | Promise<PdfDocDefinition>
}

// Button that opens a PDF preview of a clearing report with download and print; pdfmake loads on the first click (UNI-78 Q15, Q17).
export function PrintReportButton({ fileName, label, buildDefinition }: PrintReportButtonProps) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const user = useAuthStore((s) => s.user)
  const [busy, setBusy] = useState(false)
  const [blob, setBlob] = useState<Blob | null>(null)
  const [previewUrl, setPreviewUrl] = useState<string | null>(null)
  const frameRef = useRef<HTMLIFrameElement>(null)

  useEffect(() => {
    if (!blob) return
    const url = URL.createObjectURL(blob)
    setPreviewUrl(url)
    return () => URL.revokeObjectURL(url)
  }, [blob])

  const openPreview = async () => {
    setBusy(true)
    try {
      const now = new Date()
      const meta: ReportMeta = {
        printedBy: user?.fullName ?? user?.email,
        printedAt: formatDateTime(now.toISOString()),
        printedAtIso: now.toISOString(),
        branding: await loadReportBranding(),
      }
      setBlob(await createPdfReportBlob(await buildDefinition(meta, t)))
    } catch {
      message.error(t("report.printFailed", { fallback: "Không tạo được tệp PDF. Vui lòng thử lại." }))
    } finally {
      setBusy(false)
    }
  }

  const closePreview = () => {
    setBlob(null)
    setPreviewUrl(null)
  }

  const printPreview = () => {
    const frame = frameRef.current?.contentWindow
    if (!frame) return
    frame.focus()
    frame.print()
  }

  return (
    <>
      <Button
        icon={<FilePdfOutlined />}
        loading={busy}
        onClick={openPreview}
        className="!border-border hover:!border-primary !font-semibold text-xs"
      >
        {label ?? t("report.printPdf", { fallback: "In báo cáo PDF" })}
      </Button>
      <Modal
        open={blob !== null}
        onCancel={closePreview}
        width="min(1100px, 94vw)"
        centered
        destroyOnHidden
        title={t("report.previewTitle", { fallback: "Xem trước báo cáo" })}
        footer={[
          <Button key="close" onClick={closePreview}>
            {t("report.close", { fallback: "Đóng" })}
          </Button>,
          <Button key="download" icon={<DownloadOutlined />} onClick={() => blob && savePdfBlob(blob, fileName)}>
            {t("report.download", { fallback: "Tải xuống" })}
          </Button>,
          <Button key="print" type="primary" icon={<PrinterOutlined />} onClick={printPreview}>
            {t("report.print", { fallback: "In" })}
          </Button>,
        ]}
      >
        {previewUrl && (
          <iframe
            ref={frameRef}
            src={previewUrl}
            title={t("report.previewTitle", { fallback: "Xem trước báo cáo" })}
            className="w-full h-[75dvh] border border-border rounded-lg"
          />
        )}
      </Modal>
    </>
  )
}
