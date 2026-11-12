"use client"

import React, { useState, useRef } from "react"
import { Button, App, message as staticMessage } from "antd"
import {
  UploadOutlined,
  PaperClipOutlined,
} from "@ant-design/icons"
import type { StatementEvidence } from "../../../types/clearing"
import { apiBasePath } from "../../../lib/api/apiClient"
import { uploadDecisionEvidence, deleteDecisionEvidence } from "../../../services/clearingService"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import { FilePreviewModal, type PreviewableFile } from "../../clearing/components/FilePreviewModal"
import { FileItemRow } from "../../clearing/components/FileItemRow"
import { useEvidenceList } from "../../clearing/lib/useEvidenceList"
import { useEvidenceUploads } from "../../clearing/lib/useEvidenceUploads"
import { EVIDENCE_MAX_BYTES, EVIDENCE_MAX_FILES, EVIDENCE_MAX_MB } from "../../clearing/lib/evidenceLimits"
import { EvidenceUploadProgress } from "../../clearing/components/EvidenceUploadProgress"

interface DecisionEvidenceUploadProps {
  runId: string
  files: StatementEvidence[]
  canUpload: boolean
  onFilesChanged: () => void
}

export function DecisionEvidenceUpload({
  runId,
  files,
  canUpload,
  onFilesChanged,
}: DecisionEvidenceUploadProps) {
  const { message: appMessage } = App.useApp()
  const message = appMessage || staticMessage
  const [previewFile, setPreviewFile] = useState<PreviewableFile | null>(null)
  const fileInputRef = useRef<HTMLInputElement>(null)
  // A new or deleted file shows at once; the page refreshes only the approvals in the background (UNI-86).
  const { files: shownFiles, addFile, removeFile } = useEvidenceList(files)

  // Several files go up at the same time, each with its own progress bar. The server keeps the total limit of waiting files
  // (srs-08 UP-CLR-29, 5), so only the batch in flight is capped here (UNI-86).
  const { items: uploads, start: startUploads, dismiss: dismissUpload } = useEvidenceUploads({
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
      addFile(evidence)
      message.success(`Đã tải lên tệp: ${file.name}`)
    },
    onFailed: (err) => {
      const text = extractErrorMessage(err, "Không thể tải lên tệp đính kèm")
      message.error(text)
      return text
    },
    onBatchFinished: onFilesChanged,
  })

  const handleFilesSelected = (e: React.ChangeEvent<HTMLInputElement>) => {
    const selected = Array.from(e.target.files ?? [])
    e.target.value = ""
    if (selected.length > 0) startUploads(selected)
  }

  const handleDelete = async (evidenceId: number) => {
    try {
      await deleteDecisionEvidence(runId, evidenceId)
      removeFile(evidenceId)
      message.success("Đã xóa tệp")
      onFilesChanged()
    } catch (err) {
      message.error(extractErrorMessage(err, "Xóa tệp thất bại"))
    }
  }

  return (
    <div className="bg-surface rounded-xl border border-border p-4 shadow-sm space-y-3">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-2">
        <div>
          <h4 className="text-sm font-bold text-text m-0 flex items-center gap-1.5">
            <PaperClipOutlined />
            <span>Văn bản phê duyệt / Tờ trình đính kèm</span>
            <span className="text-xs text-text-muted font-normal">({shownFiles.length} tệp)</span>
          </h4>
          <p className="text-[11px] text-text-muted mt-0.5 m-0">
            Hỗ trợ định dạng PDF, Word, Excel (≤ 5 MB). Tùy chọn khi phê duyệt, khuyến nghị đính kèm khi từ chối.
          </p>
        </div>

        {canUpload && (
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
              icon={<UploadOutlined />}
              onClick={() => fileInputRef.current?.click()}
              className="!border-primary !text-primary hover:!bg-emerald-50 text-xs font-semibold"
            >
              Đính kèm văn bản
            </Button>
          </div>
        )}
      </div>

      <EvidenceUploadProgress items={uploads} onDismiss={dismissUpload} />

      {shownFiles.length === 0 ? (
        <div className="p-3 bg-surface-muted/40 rounded-lg text-center text-xs text-text-muted border border-dashed border-border">
          Chưa có tệp văn bản nào được đính kèm cho quyết định này.
        </div>
      ) : (
        <div className="flex flex-col gap-2 w-full">
          {shownFiles.map((f, idx) => {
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
                onDelete={() => handleDelete(Number(fId))}
                canDelete={canUpload}
                compact={false}
              />
            )
          })}
        </div>
      )}

      {/* File Preview Modal */}
      <FilePreviewModal
        open={Boolean(previewFile)}
        file={previewFile}
        onClose={() => setPreviewFile(null)}
      />
    </div>
  )
}

