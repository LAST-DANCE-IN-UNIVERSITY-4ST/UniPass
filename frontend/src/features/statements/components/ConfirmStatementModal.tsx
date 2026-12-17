"use client"

import React, { useEffect, useState } from "react"
import { Modal, Input, Button, Alert, App, message as staticMessage } from "antd"
import { CheckCircleOutlined } from "@ant-design/icons"
import { confirmOperatorStatement } from "../../../services/clearingService"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import { formatMoneyVnd } from "../../clearing/lib/clearingFormat"
import type { StatementEvidence } from "../../../types/clearing"
import { StatementEvidencePicker } from "./StatementEvidencePicker"

interface ConfirmStatementModalProps {
  visible: boolean
  statementId: string
  statementNo: string
  amountVnd: number
  evidenceFiles?: StatementEvidence[]
  onClose: () => void
  onSuccess: () => void
  onFilesChanged?: () => void
}

const EMPTY_EVIDENCE_FILES: StatementEvidence[] = []

export function ConfirmStatementModal({
  visible,
  statementId,
  statementNo,
  amountVnd,
  evidenceFiles = EMPTY_EVIDENCE_FILES,
  onClose,
  onSuccess,
  onFilesChanged,
}: ConfirmStatementModalProps) {
  const { message: appMessage } = App.useApp()
  const message = appMessage || staticMessage
  const [comment, setComment] = useState("")
  const [loading, setLoading] = useState(false)
  const [files, setFiles] = useState<StatementEvidence[]>(evidenceFiles)
  const [uploading, setUploading] = useState(false)

  // Each time the pop-up opens it starts from the files the statement has now (UNI-98 Q21).
  useEffect(() => {
    if (visible) {
      setFiles(evidenceFiles)
      setComment("")
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [visible])

  const handleConfirm = async () => {
    try {
      setLoading(true)
      await confirmOperatorStatement(statementId, comment.trim() || undefined)
      message.success(`Đã xác nhận bảng kê sao kê ${statementNo}`)
      setComment("")
      onSuccess()
    } catch (err) {
      message.error(extractErrorMessage(err, "Xác nhận sao kê thất bại"))
    } finally {
      setLoading(false)
    }
  }

  return (
    <Modal
      open={visible}
      onCancel={onClose}
      title={
        <div className="flex items-center gap-2 text-emerald-700">
          <CheckCircleOutlined />
          <span>Xác nhận bảng kê sao kê doanh thu</span>
        </div>
      }
      footer={[
        <Button key="cancel" onClick={onClose} disabled={loading || uploading}>
          Hủy
        </Button>,
        <Button
          key="submit"
          type="primary"
          loading={loading}
          disabled={uploading}
          onClick={handleConfirm}
          className="!bg-primary hover:!bg-primary-dark"
        >
          Xác nhận đối soát
        </Button>,
      ]}
      destroyOnHidden
    >
      <div className="space-y-4 py-2">
        <Alert
          title={`Xác nhận số liệu sao kê ${statementNo}`}
          description={`Tổng doanh thu phân bổ kỳ này: ${formatMoneyVnd(amountVnd)}. Sau khi xác nhận, bảng kê sẽ chuyển sang trạng thái ĐÃ XÁC NHẬN để Trung tâm QL&ĐH tiến hành trình duyệt thanh toán.`}
          type="info"
          showIcon
        />

        <StatementEvidencePicker
          statementId={statementId}
          files={files}
          onFilesChange={setFiles}
          onBusyChange={setUploading}
          onFilesChanged={onFilesChanged}
        />

        <div>
          <label className="text-xs font-semibold text-text block mb-1.5">
            Ghi chú xác nhận (Tùy chọn)
          </label>
          <Input.TextArea
            rows={3}
            value={comment}
            onChange={(e) => setComment(e.target.value)}
            placeholder="Nhập ghi chú hoặc ý kiến đối soát nếu có..."
            maxLength={500}
            showCount
          />
        </div>
      </div>
    </Modal>
  )
}

