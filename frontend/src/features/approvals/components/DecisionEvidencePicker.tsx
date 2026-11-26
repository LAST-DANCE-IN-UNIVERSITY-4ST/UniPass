"use client"

import React, { useEffect, useRef, useState } from "react"
import { App, Button, message as staticMessage } from "antd"
import { PaperClipOutlined, UploadOutlined } from "@ant-design/icons"
import type { StatementEvidence } from "../../../types/clearing"
import { apiBasePath } from "../../../lib/api/apiClient"
import { deleteDecisionEvidence, uploadDecisionEvidence } from "../../../services/clearingService"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import { FilePreviewModal, type PreviewableFile } from "../../clearing/components/FilePreviewModal"
import { FileItemRow } from "../../clearing/components/FileItemRow"
import { EvidenceUploadProgress } from "../../clearing/components/EvidenceUploadProgress"
import { useEvidenceUploads } from "../../clearing/lib/useEvidenceUploads"
import { EVIDENCE_MAX_BYTES, EVIDENCE_MAX_FILES, EVIDENCE_MAX_MB } from "../../clearing/lib/evidenceLimits"

interface DecisionEvidencePickerProps {
  runId: string
  /** The files waiting for this decision; the owner keeps the list so it can check it before it sends. */
  files: StatementEvidence[]
  onFilesChange: (update: (previous: StatementEvidence[]) => StatementEvidence[]) => void
  /** True when the decision cannot go without a file (a rejection); the label then carries a red star. */
  required?: boolean
  /** Label of the block, for example "Văn bản / Tờ trình từ chối đính kèm". */
  label: string
  /** Tells the owner that a file is on its way, so it can keep its own button off until the file is stored. */
  onBusyChange?: (busy: boolean) => void
  /** Called once when a batch of uploads or a delete has finished, so the page behind can refresh. */
  onFilesChanged?: () => void
}

/**
 * The files an approver attaches to a decision (level 1 or level 2), inside the approve and the reject pop-ups: choose several
 * files, see each progress bar, preview or delete a file. The files wait on the server and are tied to the decision when it is
 * saved; the server keeps the limit of waiting files (srs-08 UP-CLR-29).
 * Source: UNI-73 SPECS B14–B17 (approve: files optional, reject: files required); UNI-98 Q23.
 */
export function DecisionEvidencePicker({
  runId,
  files,
  onFilesChange,
  required = false,
  label,
  onBusyChange,
  onFilesChanged,
}: DecisionEvidencePickerProps) {
  const { message: appMessage } = App.useApp()
  const message = appMessage || staticMessage
  const [previewFile, setPreviewFile] = useState<PreviewableFile | null>(null)
  const fileInputRef = useRef<HTMLInputElement>(null)

  // Several files go up at the same time, each with its own progress bar; only the batch in flight is capped here (UNI-86).
  const {
    items: uploads,
    start: startUploads,
    dismiss: dismissUpload,
    busy: uploading,
  } = useEvidenceUploads({
    upload: (file, onProgress) => uploadDecisionEvidence(runId, file, onProgress),
    countAttached: () => 0,
    maxFiles: EVIDENCE_MAX_FILES,
    maxBytes: EVIDENCE_MAX_BYTES,
    onRejected: (reason, rejected) =>
      message.error(
        reason === "count"
          ? `Mỗi lần chỉ tải lên tối đa ${EVIDENCE_MAX_FILES} tệp. Đã bỏ qua ${rejected.length} tệp.`
          : `${rejected.length} tệp vượt quá ${EVIDENCE_MAX_MB} MB nên không được tải lên: ${rejected.map((f) => f.name).join(", ")}`
      ),
    onUploaded: (evidence, file) => {
      onFilesChange((previous) => [...previous, evidence])
      message.success(`Đã tải lên tệp: ${file.name}`)
    },
    onFailed: (err) => {
      const text = extractErrorMessage(err, "Tải tệp thất bại")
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
      await deleteDecisionEvidence(runId, evidenceId)
      onFilesChange((previous) => previous.filter((f) => (f.statementEvidenceId ?? f.evidenceId) !== evidenceId))
      onFilesChanged?.()
      message.success("Đã xóa tệp")
    } catch (err) {
      message.error(extractErrorMessage(err, "Xóa tệp thất bại"))
    }
  }

  return (
    <div className="space-y-2">
      <div className="flex items-center justify-between gap-2">
        <label className="text-xs font-semibold text-text flex items-center gap-1.5 flex-wrap">
          <PaperClipOutlined />
          <span>{label}</span>
          {required ? (
            <span className="text-danger font-bold">*</span>
          ) : (
            <span className="text-text-muted font-normal text-[11px]">(Tùy chọn)</span>
          )}
          <span className="text-text-muted font-normal text-[11px]">({files.length} tệp)</span>
        </label>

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
            className="!border-border text-xs font-semibold"
          >
            Tải lên văn bản
          </Button>
        </div>
      </div>

      {files.length === 0 && (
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
              ? "Chưa có tệp văn bản nào. Bấm vào đây để tải tệp đính kèm (Bắt buộc)."
              : "Chưa có tệp nào. Bấm vào đây để đính kèm văn bản, tờ trình nếu có."}
          </div>
          <div className="text-[11px] text-text-muted mt-0.5">Hỗ trợ PDF, Word, Excel, CSV, Ảnh ≤ {EVIDENCE_MAX_MB} MB</div>
        </div>
      )}

      <EvidenceUploadProgress items={uploads} onDismiss={dismissUpload} />

      {files.length > 0 && (
        <div className="space-y-1.5 max-h-36 overflow-y-auto pr-1">
          {files.map((f, idx) => {
            const fId = f.statementEvidenceId ?? f.evidenceId ?? `dec-${idx}`
            const fSize = f.sizeBytes ?? f.fileSizeBytes
            const fileUrl = `${apiBasePath()}/settlement-runs/${runId}/decision-evidence/${fId}/download`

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
