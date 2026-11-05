"use client"

import React, { useState } from "react"
import { Modal, Input, Button, Alert, App, message as staticMessage } from "antd"
import { CheckCircleOutlined, SafetyCertificateOutlined } from "@ant-design/icons"
import { approveSettlementRun } from "../../../services/clearingService"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import { formatMoneyVnd, formatPeriodMonth } from "../../clearing/lib/clearingFormat"
import type { SettlementRunDetail } from "../../../types/clearing"

interface ApproveRunModalProps {
  visible: boolean
  run: SettlementRunDetail
  approvalStepName: string
  onClose: () => void
  onSuccess: () => void
}

export function ApproveRunModal({
  visible,
  run,
  approvalStepName,
  onClose,
  onSuccess,
}: ApproveRunModalProps) {
  const { message: appMessage } = App.useApp()
  const message = appMessage || staticMessage
  const [comment, setComment] = useState("")
  const [loading, setLoading] = useState(false)

  const handleApprove = async () => {
    try {
      setLoading(true)
      await approveSettlementRun(run.settlementRunId, comment.trim() || undefined)
      message.success(`Đã phê duyệt thành công kỳ đối soát ${run.runNo}`)
      setComment("")
      onSuccess()
    } catch (err) {
      message.error(extractErrorMessage(err, "Phê duyệt kỳ đối soát thất bại"))
    } finally {
      setLoading(false)
    }
  }

  const totalRevenue = run.totalNetPayableVnd ?? run.totalGrossRevenueVnd ?? 0

  return (
    <Modal
      open={visible}
      onCancel={onClose}
      title={
        <div className="flex items-center gap-2 text-emerald-700">
          <CheckCircleOutlined />
          <span>Xác nhận phê duyệt kỳ đối soát ({approvalStepName})</span>
        </div>
      }
      footer={[
        <Button key="cancel" onClick={onClose} disabled={loading}>
          Hủy
        </Button>,
        <Button
          key="submit"
          type="primary"
          loading={loading}
          onClick={handleApprove}
          className="!bg-primary hover:!bg-primary-dark font-semibold"
        >
          Xác nhận phê duyệt
        </Button>,
      ]}
      destroyOnHidden
    >
      <div className="space-y-4 py-2">
        <Alert
          title={`Thẩm định phê duyệt ${run.runNo} (Tháng ${formatPeriodMonth(run.periodStart)})`}
          description={
            <div className="space-y-1 text-xs">
              <p className="m-0">
                Tổng giá trị thanh toán bù trừ: <strong>{formatMoneyVnd(totalRevenue)}</strong>.
              </p>
              <p className="m-0">
                Cấp thẩm định: <strong>{approvalStepName}</strong>. Hệ thống sẽ tự động xác minh tính toàn vẹn của mã băm dữ liệu (SHA-256 Input Hash) khi lưu quyết định.
              </p>
            </div>
          }
          type="success"
          showIcon
          icon={<SafetyCertificateOutlined className="text-emerald-600" />}
        />

        <div>
          <label className="text-xs font-semibold text-text block mb-1.5">
            Ý kiến thẩm định &amp; phê duyệt (Tùy chọn)
          </label>
          <Input.TextArea
            rows={3}
            value={comment}
            onChange={(e) => setComment(e.target.value)}
            placeholder="Nhập ý kiến thẩm định, số hiệu văn bản tờ trình hoặc lưu ý..."
            maxLength={500}
            showCount
          />
        </div>
      </div>
    </Modal>
  )
}

