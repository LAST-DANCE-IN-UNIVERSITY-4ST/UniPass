"use client"

import React, { useState, useEffect, useRef } from "react"
import { Modal, Input, Button, Alert, App, Spin, message as staticMessage } from "antd"
import {
  ExclamationCircleOutlined,
  PaperClipOutlined,
  UploadOutlined,
} from "@ant-design/icons"
import {
  disputeOperatorStatement,
  uploadStatementEvidence,
  deleteStatementEvidence,
} from "../../../services/clearingService"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import { apiBasePath } from "../../../lib/api/apiClient"
import { FilePreviewModal, type PreviewableFile } from "../../clearing/components/FilePreviewModal"
import { FileItemRow } from "../../clearing/components/FileItemRow"
import type { StatementEvidence } from "../../../types/clearing"

interface DisputeStatementModalProps {
  visible: boolean
  statementId: string
  statementNo: string
  evidenceFiles: StatementEvidence[]
  onClose: () => void
  onSuccess: () => void
  onFilesChanged?: () => void
}

const EMPTY_EVIDENCE_FILES: StatementEvidence[] = []

export function DisputeStatementModal({
  visible,
  statementId,
  statementNo,
  evidenceFiles: initialEvidenceFiles = EMPTY_EVIDENCE_FILES,
  onClose,
  onSuccess,
  onFilesChanged,
}: DisputeStatementModalProps) {
  const { message: appMessage } = App.useApp()
  const message = appMessage || staticMessage
  const [comment, setComment] = useState("")
  const [loading, setLoading] = useState(false)
  const [uploading, setUploading] = useState(false)
  const [files, setFiles] = useState<StatementEvidence[]>(initialEvidenceFiles)
  const [previewFile, setPreviewFile] = useState<PreviewableFile | null>(null)
  const fileInputRef = useRef<HTMLInputElement>(null)

  useEffect(() => {
    if (visible) {
      setFiles(initialEvidenceFiles || EMPTY_EVIDENCE_FILES)
      setComment("")
    }
  }, [visible])

  const hasFiles = files.length > 0
  const isValid = comment.trim().length > 0 && hasFiles

  const handleUploadFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    if (!file) return

    if (files.length >= 5) {
      message.error("Mỗi bảng kê chỉ được đính kèm tối đa 5 tệp")
      return
    }

    if (file.size > 5 * 1024 * 1024) {
      message.error("Dung lượng tệp vượt quá giới hạn cho phép (5 MB)")
      return
    }

    try {
      setUploading(true)
      const uploaded = await uploadStatementEvidence(statementId, file)
      setFiles((prev) => [...prev, uploaded])
      onFilesChanged?.()
      message.success(`Đã tải lên tệp: ${file.name}`)
    } catch (err) {
      message.error(extractErrorMessage(err, "Tải tệp lên thất bại"))
    } finally {
      setUploading(false)
      if (fileInputRef.current) fileInputRef.current.value = ""
    }
  }

  const handleDeleteFile = async (evidenceId: number) => {
    try {
      await deleteStatementEvidence(statementId, evidenceId)
      setFiles((prev) =>
        prev.filter((f) => (f.statementEvidenceId ?? f.evidenceId) !== evidenceId)
      )
      onFilesChanged?.()
      message.success("Đã xóa tệp đính kèm")
    } catch (err) {
      message.error(extractErrorMessage(err, "Xóa tệp thất bại"))
    }
  }

  const handleDispute = async () => {
    if (!comment.trim()) {
      message.error("Vui lòng nhập lý do từ chối / khiếu nại")
      return
    }
    if (!hasFiles) {
      message.error("Bắt buộc tải lên ít nhất 1 tệp bằng chứng đối soát trước khi gửi khiếu nại (srs-08 UP-CLR-29)")
      return
    }

    try {
      setLoading(true)
      await disputeOperatorStatement(statementId, comment.trim())
      message.success(`Đã gửi khiếu nại bảng kê sao kê ${statementNo}`)
      setComment("")
      onSuccess()
    } catch (err) {
      message.error(extractErrorMessage(err, "Gửi khiếu nại thất bại"))
    } finally {
      setLoading(false)
    }
  }

  return (
    <Modal
      open={visible}
      onCancel={onClose}
      title={
        <div className="flex items-center gap-2 text-amber-700">
          <ExclamationCircleOutlined />
          <span>Từ chối &amp; Khiếu nại số liệu sao kê</span>
        </div>
      }
      footer={[
        <Button key="cancel" onClick={onClose} disabled={loading || uploading}>
          Hủy
        </Button>,
        <Button
          key="submit"
          type="primary"
          danger
          loading={loading}
          disabled={!isValid || uploading}
          onClick={handleDispute}
          className="font-semibold"
        >
          Gửi từ chối đối soát
        </Button>,
      ]}
      destroyOnHidden
    >
      <div className="space-y-4 py-2">
        <Alert
          title="Yêu cầu đối soát &amp; hồ sơ bằng chứng"
          description={
            <div className="space-y-1 text-xs">
              <p className="m-0">
                Khi từ chối bảng kê <strong>{statementNo}</strong>, đơn vị cần nêu rõ lý do chênh lệch
                và đính kèm ít nhất 1 tệp bằng chứng đối soát độc lập (PDF, DOCX, XLSX, CSV, PNG, JPG ≤ 5 MB).
              </p>
              <p className="m-0 text-amber-800 font-semibold">
                Sau khi gửi từ chối, các tệp bằng chứng sẽ được khóa chính thức và không thể xóa.
              </p>
            </div>
          }
          type="warning"
          showIcon
        />

        {/* File Upload Section inside Modal */}
        <div className="space-y-2">
          <div className="flex items-center justify-between">
            <label className="text-xs font-semibold text-text flex items-center gap-1.5">
              <PaperClipOutlined />
              <span>Tệp bằng chứng đối soát</span>
              <span className="text-red-500 font-bold">*</span>
              <span className="text-text-muted font-normal text-[11px]">
                ({files.length}/5 tệp)
              </span>
            </label>

            {files.length < 5 && (
              <div>
                <input
                  type="file"
                  ref={fileInputRef}
                  onChange={handleUploadFile}
                  accept=".pdf,.docx,.doc,.xlsx,.xls,.csv,.png,.jpg,.jpeg"
                  className="hidden"
                />
                <Button
                  size="small"
                  htmlType="button"
                  icon={<UploadOutlined />}
                  loading={uploading}
                  onClick={() => fileInputRef.current?.click()}
                  className="!border-primary !text-primary text-xs font-semibold"
                >
                  Chọn tệp đính kèm
                </Button>
              </div>
            )}
          </div>

          {uploading && (
            <div className="flex items-center gap-2 text-xs text-primary py-1">
              <Spin size="small" />
              <span>Đang tải tệp lên hệ thống...</span>
            </div>
          )}

          {files.length === 0 ? (
            <div
              onClick={() => fileInputRef.current?.click()}
              className="p-3 bg-red-50/50 border border-dashed border-red-200 rounded-lg text-center cursor-pointer hover:bg-red-50 transition-colors"
            >
              <div className="text-xs text-red-600 font-medium">
                Chưa có tệp bằng chứng nào. Bấm vào đây để tải tệp đính kèm (Bắt buộc).
              </div>
              <div className="text-[11px] text-text-muted mt-0.5">
                Hỗ trợ PDF, Word, Excel, CSV, Ảnh ≤ 5 MB
              </div>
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
        </div>

        {/* Reason text area */}
        <div>
          <label className="text-xs font-semibold text-text block mb-1.5">
            Lý do khiếu nại / sai lệch số liệu <span className="text-red-500">*</span>
          </label>
          <Input.TextArea
            rows={4}
            value={comment}
            onChange={(e) => setComment(e.target.value)}
            placeholder="Nêu chi tiết lý do sai lệch giữa số liệu hệ thống và số liệu nội bộ của đơn vị (số lượt, chặng tuyến, cự ly)..."
            maxLength={500}
            showCount
          />
        </div>
      </div>

      {/* File Preview Modal */}
      <FilePreviewModal
        open={Boolean(previewFile)}
        file={previewFile}
        onClose={() => setPreviewFile(null)}
      />
    </Modal>
  )
}


