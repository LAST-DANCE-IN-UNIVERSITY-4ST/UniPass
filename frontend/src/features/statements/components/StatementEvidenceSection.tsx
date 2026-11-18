"use client"

import React, { useState, useRef } from "react"
import { Button, App, message as staticMessage } from "antd"
import {
  PaperClipOutlined,
  UploadOutlined,
} from "@ant-design/icons"
import type { StatementEvidence } from "../../../types/clearing"
import { apiBasePath } from "../../../lib/api/apiClient"
import { uploadStatementEvidence, deleteStatementEvidence } from "../../../services/clearingService"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import { FilePreviewModal, type PreviewableFile } from "../../clearing/components/FilePreviewModal"
import { FileItemRow } from "../../clearing/components/FileItemRow"
import { useEvidenceList } from "../../clearing/lib/useEvidenceList"
import { useEvidenceUploads } from "../../clearing/lib/useEvidenceUploads"
import { EVIDENCE_MAX_BYTES, EVIDENCE_MAX_FILES, EVIDENCE_MAX_MB } from "../../clearing/lib/evidenceLimits"
import { EvidenceUploadProgress } from "../../clearing/components/EvidenceUploadProgress"

interface StatementEvidenceSectionProps {
  statementId: string
  evidenceFiles: StatementEvidence[]
  isDraft: boolean
  onFilesChanged: () => void
}

export function StatementEvidenceSection({
  statementId,
  evidenceFiles,
  isDraft,
  onFilesChanged,
}: StatementEvidenceSectionProps) {
  const { message: appMessage } = App.useApp()
  const message = appMessage || staticMessage
  const [previewFile, setPreviewFile] = useState<PreviewableFile | null>(null)
  const fileInputRef = useRef<HTMLInputElement>(null)
  // A new or deleted file shows at once; the page refreshes only the statement in the background (UNI-86).
  const { files: shownFiles, addFile, removeFile } = useEvidenceList(evidenceFiles)

  // Several files go up at the same time, each with its own progress bar; another batch may start while one is running (UNI-86).
  const { items: uploads, start: startUploads, dismiss: dismissUpload } = useEvidenceUploads({
    upload: (file, onProgress) => uploadStatementEvidence(statementId, file, onProgress),
    countAttached: () => shownFiles.length,
    maxFiles: EVIDENCE_MAX_FILES,
    maxBytes: EVIDENCE_MAX_BYTES,
    onRejected: (reason, rejected) =>
      message.error(
        reason === "count"
          ? `Mỗi bảng kê chỉ được đính kèm tối đa ${EVIDENCE_MAX_FILES} tệp bằng chứng. Đã bỏ qua ${rejected.length} tệp.`
          : `${rejected.length} tệp vượt quá ${EVIDENCE_MAX_MB} MB nên không được tải lên: ${rejected.map((f) => f.name).join(", ")}`
      ),
    onUploaded: (evidence, file) => {
      addFile(evidence)
      message.success(`Đã tải lên tệp: ${file.name}`)
    },
    onFailed: (err) => {
      const text = extractErrorMessage(err, "Không thể tải lên tệp bằng chứng")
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
      await deleteStatementEvidence(statementId, evidenceId)
      removeFile(evidenceId)
      message.success("Đã xóa tệp bằng chứng")
      onFilesChanged()
    } catch (err) {
      message.error(extractErrorMessage(err, "Xóa tệp thất bại"))
    }
  }

  return (
    <div className="bg-surface rounded-xl border border-border p-4 shadow-sm space-y-3">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-2">
        <div>
          <h3 className="text-sm font-bold text-text m-0 flex items-center gap-1.5">
            <PaperClipOutlined />
            <span>Tài liệu &amp; Bằng chứng đối soát</span>
            <span className="text-xs text-text-muted font-normal">
              ({shownFiles.length}/{EVIDENCE_MAX_FILES} tệp)
            </span>
          </h3>
          <p className="text-[11px] text-text-muted mt-0.5 m-0">
            Hỗ trợ định dạng PDF, DOCX, XLSX, CSV, PNG, JPG (Tối đa 5 MB/tệp).
            {isDraft && " Bắt buộc có ít nhất 1 tệp nếu đơn vị gửi từ chối/khiếu nại."}
          </p>
        </div>

        {isDraft && shownFiles.length < EVIDENCE_MAX_FILES && (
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
              Tải lên tệp
            </Button>
          </div>
        )}
      </div>

      <EvidenceUploadProgress items={uploads} onDismiss={dismissUpload} />

      {shownFiles.length === 0 ? (
        <div className="p-4 bg-surface-muted/40 rounded-lg text-center text-xs text-text-muted border border-dashed border-border">
          Chưa có tệp bằng chứng nào được đính kèm.
        </div>
      ) : (
        <div className="flex flex-col gap-2 w-full">
          {shownFiles.map((f, idx) => {
            const fId = f.statementEvidenceId ?? f.evidenceId ?? `ev-${idx}`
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
                onDelete={() => handleDelete(Number(fId))}
                canDelete={isDraft}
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

