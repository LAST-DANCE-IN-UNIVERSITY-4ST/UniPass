"use client"

import React, { useState, useEffect } from "react"
import { Modal, Input, Button, Alert, App, message as staticMessage } from "antd"
import { ExclamationCircleOutlined } from "@ant-design/icons"
import { disputeOperatorStatement } from "../../../services/clearingService"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import { StatementEvidencePicker } from "./StatementEvidencePicker"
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
  const [files, setFiles] = useState<StatementEvidence[]>(initialEvidenceFiles)
  const [uploading, setUploading] = useState(false)

  useEffect(() => {
    if (visible) {
      setFiles(initialEvidenceFiles || EMPTY_EVIDENCE_FILES)
      setComment("")
    }
  }, [visible])

  const hasFiles = files.length > 0
  const isValid = comment.trim().length > 0 && hasFiles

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

        <StatementEvidencePicker
          statementId={statementId}
          files={files}
          onFilesChange={setFiles}
          required
          onBusyChange={setUploading}
          onFilesChanged={onFilesChanged}
        />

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

    </Modal>
  )
}


