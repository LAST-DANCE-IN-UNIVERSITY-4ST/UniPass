"use client"

import React, { useEffect, useRef, useState } from "react"
import { App, Button, message as staticMessage } from "antd"
import { PaperClipOutlined, UploadOutlined } from "@ant-design/icons"
import type { StatementEvidence } from "../../../types/clearing"
import { apiBasePath } from "../../../lib/api/apiClient"
import { deleteStatementEvidence, uploadStatementEvidence } from "../../../services/clearingService"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import { FilePreviewModal, type PreviewableFile } from "../../clearing/components/FilePreviewModal"
import { FileItemRow } from "../../clearing/components/FileItemRow"
import { EvidenceUploadProgress } from "../../clearing/components/EvidenceUploadProgress"
import { useEvidenceUploads } from "../../clearing/lib/useEvidenceUploads"
import { EVIDENCE_MAX_BYTES, EVIDENCE_MAX_FILES, EVIDENCE_MAX_MB } from "../../clearing/lib/evidenceLimits"

interface StatementEvidencePickerProps {
  statementId: string
  /** The files attached to the statement now; the owner keeps the list so it can check it before it sends. */
  files: StatementEvidence[]
  onFilesChange: (update: (previous: StatementEvidence[]) => StatementEvidence[]) => void
  /** True when the action cannot go without a file (a dispute); the label then carries a red star. */
  required?: boolean
  /** Tells the owner that a file is on its way, so it can keep its own button off until the file is stored. */
  onBusyChange?: (busy: boolean) => void
  /** Called once when a batch of uploads or a delete has finished, so the page behind can refresh. */
  onFilesChanged?: () => void
}

/**
 * The evidence files of an operator statement inside the confirm and the dispute pop-ups: choose several files at once, see
 * each progress bar, preview or delete a file. A file is stored on the statement at once, as before (UNI-86); the files stay
 * attached if the pop-up is closed. Limits come from evidenceLimits.ts (5 files, 5 MB each).
 * Source: UNI-73 SPECS B11, B13 (confirm: files optional), B12 (dispute: files required); UNI-98 Q21 (upload lives in the pop-up).
 */
export function StatementEvidencePicker({
  statementId,
  files,
  onFilesChange,
  required = false,
  onBusyChange,
  onFilesChanged,
}: StatementEvidencePickerProps) {
  const { message: appMessage } = App.useApp()
  const message = appMessage || staticMessage
  const [previewFile, setPreviewFile] = useState<PreviewableFile | null>(null)
  const fileInputRef = useRef<HTMLInputElement>(null)

  // Several files go up at the same time, each with its own progress bar; the limit counts the files still on their way (UNI-86).
  const {
    items: uploads,
    start: startUploads,
    dismiss: dismissUpload,
    busy: uploading,
  } = useEvidenceUploads({
    upload: (file, onProgress) => uploadStatementEvidence(statementId, file, onProgress),
    countAttached: () => files.length,
    maxFiles: EVIDENCE_MAX_FILES,
    maxBytes: EVIDENCE_MAX_BYTES,
    onRejected: (reason, rejected) =>
      message.error(
        reason === "count"
          ? `Mỗi bảng kê chỉ được đính kèm tối đa ${EVIDENCE_MAX_FILES} tệp. Đã bỏ qua ${rejected.length} tệp.`
          : `${rejected.length} tệp vượt quá ${EVIDENCE_MAX_MB} MB nên không được tải lên: ${rejected.map((f) => f.name).join(", ")}`
      ),
    onUploaded: (evidence, file) => {
      onFilesChange((previous) => [...previous, evidence])
      message.success(`Đã tải lên tệp: ${file.name}`)
    },
    onFailed: (err) => {
      const text = extractErrorMessage(err, "Tải tệp lên thất bại")
      message.error(text)
      return text
    },
    onBatchFinished: () => onFilesChanged?.(),
  })

  useEffect(() => {
    onBusyChange?.(uploading)
  }, [uploading, onBusyChange])

  const handleFilesSelected = (e: React.ChangeEvent<HTMLInputElement>) => {
    const selected = Array.from(e.target.files ?? [])
    e.target.value = ""
    if (selected.length > 0) startUploads(selected)
  }

  const handleDeleteFile = async (evidenceId: number) => {
    try {
      await deleteStatementEvidence(statementId, evidenceId)
      onFilesChange((previous) => previous.filter((f) => (f.statementEvidenceId ?? f.evidenceId) !== evidenceId))
      onFilesChanged?.()
      message.success("Đã xóa tệp đính kèm")
    } catch (err) {
      message.error(extractErrorMessage(err, "Xóa tệp thất bại"))
    }
  }

  return (
    <div className="space-y-2">
      <div className="flex items-center justify-between gap-2">
        <label className="text-xs font-semibold text-text flex items-center gap-1.5 flex-wrap">
          <PaperClipOutlined />
          <span>Tệp bằng chứng đối soát</span>
          {required ? (
            <span className="text-danger font-bold">*</span>
          ) : (
            <span className="text-text-muted font-normal text-[11px]">(Tùy chọn)</span>
          )}
          <span className="text-text-muted font-normal text-[11px]">
            ({files.length}/{EVIDENCE_MAX_FILES} tệp)
          </span>
        </label>

        {files.length < EVIDENCE_MAX_FILES && (
          <div>
            <input
              type="file"
              ref={fileInputRef}
              onChange={handleFilesSelected}
              accept=".pdf,.docx,.doc,.xlsx,.xls,.csv,.png,.jpg,.jpeg"
              multiple
              className="hidden"
            />
            <Button
              size="small"
              htmlType="button"
              icon={<UploadOutlined />}
              onClick={() => fileInputRef.current?.click()}
              className="!border-primary !text-primary text-xs font-semibold"
            >
              Chọn tệp đính kèm
            </Button>
          </div>
        )}
      </div>

      <EvidenceUploadProgress items={uploads} onDismiss={dismissUpload} />

      {files.length === 0 ? (
        <div
          onClick={() => fileInputRef.current?.click()}
          className={
            required
              ? "p-3 bg-danger-soft/50 border border-dashed border-danger/30 rounded-lg text-center cursor-pointer hover:bg-danger-soft transition-colors"
              : "p-3 bg-surface-muted/40 border border-dashed border-border rounded-lg text-center cursor-pointer hover:bg-surface-muted transition-colors"
          }
        >
          <div className={required ? "text-xs text-danger font-medium" : "text-xs text-text-muted font-medium"}>
            {required
              ? "Chưa có tệp bằng chứng nào. Bấm vào đây để tải tệp đính kèm (Bắt buộc)."
              : "Chưa có tệp nào. Bấm vào đây để đính kèm tài liệu đối soát nếu có."}
          </div>
          <div className="text-[11px] text-text-muted mt-0.5">Hỗ trợ PDF, Word, Excel, CSV, Ảnh ≤ {EVIDENCE_MAX_MB} MB</div>
        </div>
      ) : (
        <div className="space-y-1.5 max-h-40 overflow-y-auto pr-1">
          {files.map((f, idx) => {
            const fId = f.statementEvidenceId ?? f.evidenceId ?? `f-${idx}`
            const fSize = f.sizeBytes ?? f.fileSizeBytes
            const fileUrl = `${apiBasePath()}/operator-statements/${statementId}/evidence/${fId}/download`

            return (
              <FileItemRow
                key={fId}
                fileName={f.fileName}
                fileUrl={fileUrl}
                sizeBytes={fSize}
                mimeType={f.mimeType ?? f.contentType}
                uploadedAt={f.uploadedAt}
                onPreview={(file) => setPreviewFile(file)}
                onDelete={() => handleDeleteFile(Number(fId))}
                canDelete={true}
                compact={true}
              />
            )
          })}
        </div>
      )}

      <FilePreviewModal open={Boolean(previewFile)} file={previewFile} onClose={() => setPreviewFile(null)} />
    </div>
  )
}
