"use client"

import React, { useState, useEffect } from "react"
import { Modal, Input, Button, Alert, App, message as staticMessage } from "antd"
import { CloseCircleOutlined, ExclamationCircleOutlined } from "@ant-design/icons"
import { rejectSettlementRun } from "../../../services/clearingService"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import { DecisionEvidencePicker } from "./DecisionEvidencePicker"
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
  const [uploading, setUploading] = useState(false)

  useEffect(() => {
    if (visible) {
      setFiles(initialFiles || EMPTY_FILES)
      setComment("")
    }
  }, [visible])

  const hasFiles = files.length > 0
  const isValid = comment.trim().length > 0 && hasFiles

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

        <DecisionEvidencePicker
          runId={run.settlementRunId}
          files={files}
          onFilesChange={setFiles}
          required
          label="Văn bản / Tờ trình từ chối đính kèm"
          onBusyChange={setUploading}
          onFilesChanged={onFilesChanged}
        />
      </div>

    </Modal>
  )
}


