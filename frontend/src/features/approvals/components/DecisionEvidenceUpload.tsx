"use client"

import React, { useState, useRef } from "react"
import { Button, App, Spin, message as staticMessage } from "antd"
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
  const [uploading, setUploading] = useState(false)
  const [previewFile, setPreviewFile] = useState<PreviewableFile | null>(null)
  const fileInputRef = useRef<HTMLInputElement>(null)

  const handleFileSelected = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    if (!file) return

    if (file.size > 5 * 1024 * 1024) {
      message.error("Dung lượng tệp vượt quá 5 MB")
      return
    }

    try {
      setUploading(true)
      await uploadDecisionEvidence(runId, file)
      message.success(`Đã tải lên tệp: ${file.name}`)
      onFilesChanged()
    } catch (err) {
      message.error(extractErrorMessage(err, "Không thể tải lên tệp đính kèm"))
    } finally {
      setUploading(false)
      if (fileInputRef.current) fileInputRef.current.value = ""
    }
  }

  const handleDelete = async (evidenceId: number) => {
    try {
      await deleteDecisionEvidence(runId, evidenceId)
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
            <span className="text-xs text-text-muted font-normal">({files.length} tệp)</span>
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
              onChange={handleFileSelected}
              accept=".pdf,.docx,.doc,.xlsx,.xls,.csv,.png,.jpg,.jpeg"
              className="hidden"
            />
            <Button
              icon={<UploadOutlined />}
              onClick={() => fileInputRef.current?.click()}
              loading={uploading}
              className="!border-primary !text-primary hover:!bg-emerald-50 text-xs font-semibold"
            >
              Đính kèm văn bản
            </Button>
          </div>
        )}
      </div>

      {uploading && (
        <div className="py-2 flex items-center gap-2 text-xs text-primary font-medium">
          <Spin size="small" />
          <span>Đang tải tệp lên hệ thống...</span>
        </div>
      )}

      {files.length === 0 ? (
        <div className="p-3 bg-surface-muted/40 rounded-lg text-center text-xs text-text-muted border border-dashed border-border">
          Chưa có tệp văn bản nào được đính kèm cho quyết định này.
        </div>
      ) : (
        <div className="flex flex-col gap-2 w-full">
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

