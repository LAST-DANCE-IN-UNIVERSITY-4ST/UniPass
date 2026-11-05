"use client"

import React, { useState } from "react"
import { Modal, DatePicker, App } from "antd"
import { PlusCircleOutlined } from "@ant-design/icons"
import dayjs, { type Dayjs } from "dayjs"
import { createSettlementRun } from "../../../services/clearingService"
import { extractErrorMessage } from "../lib/clearingErrorMessage"

interface CreateRunModalProps {
  open: boolean
  onClose: () => void
  onSuccess: (runId: string) => void
}

export function CreateRunModal({ open, onClose, onSuccess }: CreateRunModalProps) {
  const { message } = App.useApp()
  const [selectedMonth, setSelectedMonth] = useState<Dayjs | null>(dayjs().subtract(1, "month"))
  const [submitting, setSubmitting] = useState(false)

  const handleSubmit = async () => {
    if (!selectedMonth) {
      message.warning("Vui lòng chọn tháng đối soát")
      return
    }

    const periodMonth = selectedMonth.format("YYYY-MM")

    try {
      setSubmitting(true)
      const res = await createSettlementRun({ periodMonth, runType: "REGULAR" })
      message.success(`Mở kỳ đối soát ${periodMonth} thành công`)
      onSuccess(res.settlementRunId)
      onClose()
    } catch (err) {
      message.error(extractErrorMessage(err, "Không thể mở kỳ đối soát"))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Modal
      title={
        <div className="flex items-center gap-2">
          <PlusCircleOutlined className="text-primary text-lg" />
          <span className="font-bold">Mở kỳ đối soát bù trừ mới</span>
        </div>
      }
      open={open}
      onCancel={onClose}
      onOk={handleSubmit}
      confirmLoading={submitting}
      okText="Tạo kỳ mới"
      cancelText="Hủy"
      okButtonProps={{ className: "!bg-primary hover:!bg-primary-dark" }}
      destroyOnHidden
    >
      <div className="py-3">
        <label className="block text-xs font-semibold text-text mb-2">
          Tháng đối soát (YYYY-MM) <span className="text-red-500">*</span>
        </label>
        <DatePicker
          picker="month"
          format="MM/YYYY"
          placeholder="Chọn tháng đối soát"
          value={selectedMonth}
          onChange={(d) => setSelectedMonth(d)}
          className="w-full"
          disabledDate={(current) => current && current > dayjs().endOf("month")}
        />
        <p className="text-xs text-text-muted mt-2 mb-0">
          * Kỳ mới tạo sẽ ở trạng thái Bản nháp (DRAFT, Phiên bản 1). Sau khi tạo, người lập kỳ có thể bấm
          &quot;Tính kỳ&quot; để tổng hợp số liệu bù trừ từ hệ thống.
        </p>
      </div>
    </Modal>
  )
}

