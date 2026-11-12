"use client"

import React, { useState, useRef, useEffect } from "react"
import { Modal, Input, Button, Alert, App, message as staticMessage } from "antd"
import {
  CloseCircleOutlined,
  ExclamationCircleOutlined,
  PaperClipOutlined,
  UploadOutlined,
} from "@ant-design/icons"
import {
  rejectSettlementRun,
  uploadDecisionEvidence,
  deleteDecisionEvidence,
} from "../../../services/clearingService"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import { apiBasePath } from "../../../lib/api/apiClient"
import { FilePreviewModal, type PreviewableFile } from "../../clearing/components/FilePreviewModal"
import { FileItemRow } from "../../clearing/components/FileItemRow"
import { useEvidenceUploads } from "../../clearing/lib/useEvidenceUploads"
import { EVIDENCE_MAX_BYTES, EVIDENCE_MAX_FILES, EVIDENCE_MAX_MB } from "../../clearing/lib/evidenceLimits"
import { EvidenceUploadProgress } from "../../clearing/components/EvidenceUploadProgress"
import type { SettlementRunDetail, StatementEvidence } from "../../../types/clearing"

interface RejectRunModalProps {
  visible: boolean
  run: SettlementRunDetail
  approvalStepName: string
  initialFiles?: StatementEvidence[]
  onClose: () => void
  onSuccess: () => void
  onFilesChanged?: () => void
}

const EMPTY_FILES: StatementEvidence[] = []

export function RejectRunModal({
  visible,
  run,
  approvalStepName,
  initialFiles = EMPTY_FILES,
  onClose,
  onSuccess,
  onFilesChanged,
}: RejectRunModalProps) {
  const { message: appMessage } = App.useApp()
  const message = appMessage || staticMessage
  const [comment, setComment] = useState("")
  const [loading, setLoading] = useState(false)
  const [files, setFiles] = useState<StatementEvidence[]>(initialFiles)
  const [previewFile, setPreviewFile] = useState<PreviewableFile | null>(null)
  const fileInputRef = useRef<HTMLInputElement>(null)

  // Several files go up at the same time, each with its own progress bar. The server keeps the total limit of waiting files
  // (srs-08 UP-CLR-29, 5), so only the batch in flight is capped here (UNI-86).
  const {
    items: uploads,
    start: startUploads,
    dismiss: dismissUpload,
    busy: uploading,
  } = useEvidenceUploads({
    upload: (file, onProgress) => uploadDecisionEvidence(run.settlementRunId, file, onProgress),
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
      setFiles((prev) => [...prev, evidence])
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
    if (visible) {
      setFiles(initialFiles || EMPTY_FILES)
      setComment("")
    }
  }, [visible])

  const hasFiles = files.length > 0
  const isValid = comment.trim().length > 0 && hasFiles

  const handleFilesSelected = (e: React.ChangeEvent<HTMLInputElement>) => {
    const selected = Array.from(e.target.files ?? [])
    e.target.value = ""
    if (selected.length > 0) startUploads(selected)
  }

  const handleDeleteFile = async (evidenceId: number) => {
    try {
      await deleteDecisionEvidence(run.settlementRunId, evidenceId)
      setFiles((prev) =>
        prev.filter((f) => (f.statementEvidenceId ?? f.evidenceId) !== evidenceId)
      )
      onFilesChanged?.()
      message.success("Đã xóa tệp")
    } catch (err) {
      message.error(extractErrorMessage(err, "Xóa tệp thất bại"))
    }
  }

  const handleReject = async () => {
    if (!comment.trim()) {
      message.error("Bắt buộc phải nhập lý do từ chối phê duyệt (srs-08 UP-CLR-22)")
      return
    }
    if (!hasFiles) {
      message.error("Bắt buộc tải lên ít nhất 1 tệp văn bản/tờ trình từ chối phê duyệt (srs-08 UP-CLR-22)")
      return
    }

    try {
      setLoading(true)
      await rejectSettlementRun(run.settlementRunId, comment.trim())
      message.success(`Đã từ chối kỳ đối soát ${run.runNo}. Kỳ đã chuyển sang trạng thái REJECTED.`)
      setComment("")
      onSuccess()
    } catch (err) {
      message.error(extractErrorMessage(err, "Từ chối kỳ đối soát thất bại"))
    } finally {
      setLoading(false)
    }
  }

  return (
    <Modal
      open={visible}
      onCancel={onClose}
      title={
        <div className="flex items-center gap-2 text-red-600">
          <CloseCircleOutlined />
          <span>Từ chối phê duyệt kỳ đối soát ({approvalStepName})</span>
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
          onClick={handleReject}
          className="font-semibold"
        >
          Xác nhận từ chối kỳ
        </Button>,
      ]}
      destroyOnHidden
    >
      <div className="space-y-4 py-2">
        <Alert
          title="Lưu ý khi từ chối phê duyệt"
          description={
            <div className="space-y-1 text-xs">
              <p className="m-0">
                Khi từ chối kỳ đối soát <strong>{run.runNo}</strong>, kỳ sẽ chuyển về trạng thái <strong>REJECTED</strong>. Người lập kỳ (Clearing Operator) sẽ phải tính toán lại phiên bản mới (V{run.runVersion + 1}) và trình duyệt lại từ đầu.
              </p>
              <p className="m-0 text-red-800 font-semibold">
                Lý do từ chối là thông tin bắt buộc và sẽ được lưu trữ trong nhật ký thẩm định chính thức.
              </p>
            </div>
          }
          type="warning"
          showIcon
          icon={<ExclamationCircleOutlined className="text-amber-600" />}
        />

        {/* Reason text area */}
        <div>
          <label className="text-xs font-semibold text-text block mb-1.5">
            Lý do từ chối phê duyệt <span className="text-red-500">*</span>
          </label>
          <Input.TextArea
            rows={4}
            value={comment}
            onChange={(e) => setComment(e.target.value)}
            placeholder="Nêu chi tiết sai lệch số liệu, cơ sở pháp lý hoặc yêu cầu đơn vị chỉnh sửa lại..."
            maxLength={500}
            showCount
          />
        </div>

        {/* File Upload Section inside Modal */}
        <div className="space-y-2">
          <div className="flex items-center justify-between">
            <label className="text-xs font-semibold text-text flex items-center gap-1.5">
              <PaperClipOutlined />
              <span>Văn bản / Tờ trình từ chối đính kèm</span>
              <span className="text-text-muted font-normal text-[11px]">
                ({files.length} tệp)
              </span>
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
              className="p-3 bg-red-50/50 border border-dashed border-red-200 rounded-lg text-center cursor-pointer hover:bg-red-50 transition-colors"
            >
              <div className="text-xs text-red-600 font-medium">
                Chưa có tệp văn bản từ chối nào. Bấm vào đây để tải tệp đính kèm (Bắt buộc).
              </div>
              <div className="text-[11px] text-text-muted mt-0.5">
                Hỗ trợ PDF, Word, Excel, CSV, Ảnh ≤ 5 MB
              </div>
            </div>
          )}

          <EvidenceUploadProgress items={uploads} onDismiss={dismissUpload} />

          {files.length > 0 && (
            <div className="space-y-1.5 max-h-36 overflow-y-auto pr-1">
              {files.map((f, idx) => {
                const fId = f.statementEvidenceId ?? f.evidenceId ?? `rej-${idx}`
                const fSize = f.sizeBytes ?? f.fileSizeBytes
                const fileUrl = `${apiBasePath()}/settlement-runs/${run.settlementRunId}/decision-evidence/${fId}/download`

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


