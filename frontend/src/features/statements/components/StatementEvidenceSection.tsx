"use client"

import React, { useState, useRef } from "react"
import { Button, App, Spin, message as staticMessage } from "antd"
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
  const [uploading, setUploading] = useState(false)
  const [previewFile, setPreviewFile] = useState<PreviewableFile | null>(null)
  const fileInputRef = useRef<HTMLInputElement>(null)

  const handleFileSelected = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    if (!file) return

    if (evidenceFiles.length >= 5) {
      message.error("Mỗi bảng kê chỉ được đính kèm tối đa 5 tệp bằng chứng")
      return
    }

    if (file.size > 5 * 1024 * 1024) {
      message.error("Dung lượng tệp vượt quá giới hạn 5 MB")
      return
    }

    try {
      setUploading(true)
      await uploadStatementEvidence(statementId, file)
      message.success(`Đã tải lên tệp: ${file.name}`)
      onFilesChanged()
    } catch (err) {
      message.error(extractErrorMessage(err, "Không thể tải lên tệp bằng chứng"))
    } finally {
      setUploading(false)
      if (fileInputRef.current) fileInputRef.current.value = ""
    }
  }

  const handleDelete = async (evidenceId: number) => {
    try {
      await deleteStatementEvidence(statementId, evidenceId)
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
              ({evidenceFiles.length}/5 tệp)
            </span>
          </h3>
          <p className="text-[11px] text-text-muted mt-0.5 m-0">
            Hỗ trợ định dạng PDF, DOCX, XLSX, CSV, PNG, JPG (Tối đa 5 MB/tệp).
            {isDraft && " Bắt buộc có ít nhất 1 tệp nếu đơn vị gửi từ chối/khiếu nại."}
          </p>
        </div>

        {isDraft && evidenceFiles.length < 5 && (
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
              Tải lên tệp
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

      {evidenceFiles.length === 0 ? (
        <div className="p-4 bg-surface-muted/40 rounded-lg text-center text-xs text-text-muted border border-dashed border-border">
          Chưa có tệp bằng chứng nào được đính kèm.
        </div>
      ) : (
        <div className="flex flex-col gap-2 w-full">
          {evidenceFiles.map((f, idx) => {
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

