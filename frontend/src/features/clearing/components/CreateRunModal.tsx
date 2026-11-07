"use client"

import React, { useState } from "react"
import { Modal, DatePicker, App } from "antd"
import { PlusCircleOutlined } from "@ant-design/icons"
import dayjs, { type Dayjs } from "dayjs"
import {
  createSettlementRun,
  prepareAndCalculateSettlementRun,
} from "../../../services/clearingService"
import { extractErrorMessage } from "../lib/clearingErrorMessage"
import { useTranslation } from "../../../lib/i18n/i18nContext"

interface CreateRunModalProps {
  open: boolean
  onClose: () => void
  onSuccess: (runId: string) => void
}

export function CreateRunModal({ open, onClose, onSuccess }: CreateRunModalProps) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [selectedMonth, setSelectedMonth] = useState<Dayjs | null>(dayjs().subtract(1, "month"))
  const [submitting, setSubmitting] = useState(false)

  const handleSubmit = async () => {
    if (!selectedMonth) {
      message.warning(t("clearing.selectPeriodMonth", { fallback: "Vui lòng chọn tháng đối soát" }))
      return
    }

    const periodMonth = selectedMonth.format("YYYY-MM")

    try {
      setSubmitting(true)
      const res = await createSettlementRun({ periodMonth, runType: "REGULAR" })
      try {
        await prepareAndCalculateSettlementRun(res.settlementRunId)
        message.success(
          t("clearing.createAndCalculateSuccess", {
            periodMonth,
            fallback: `Đã mở kỳ ${periodMonth}, chạy job phân bổ và tính kỳ thành công`,
          })
        )
      } catch (calcErr) {
        message.warning(
          extractErrorMessage(
            calcErr,
            t("clearing.createButCalculateFailed", {
              fallback: "Đã mở kỳ nhưng job phân bổ / tính kỳ chưa xong. Mở chi tiết kỳ rồi bấm Tính kỳ.",
            })
          )
        )
      }
      onSuccess(res.settlementRunId)
      onClose()
    } catch (err) {
      message.error(extractErrorMessage(err, t("clearing.createRunFailed", { fallback: "Không thể mở kỳ đối soát" })))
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
          {t("clearing.createRunHint", {
            fallback:
              "* Tạo kỳ sẽ chạy job phân bổ DTi (vé tháng hết cửa sổ) rồi tính kỳ: dòng vé lượt và phần vé thời gian vào sao kê.",
          })}
        </p>
      </div>
    </Modal>
  )
}

