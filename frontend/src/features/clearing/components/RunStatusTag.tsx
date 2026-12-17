"use client"

import React from "react"
import { Tag } from "antd"
import {
  CheckCircleOutlined,
  ClockCircleOutlined,
  ExclamationCircleOutlined,
  SyncOutlined,
  CloseCircleOutlined,
  FileTextOutlined,
  StopOutlined,
} from "@ant-design/icons"
import type { SettlementRunStatus } from "../../../types/clearing"
import { useTranslation } from "../../../lib/i18n/i18nContext"

interface RunStatusTagProps {
  status: SettlementRunStatus
  disputedCount?: number
}

export function RunStatusTag({ status, disputedCount = 0 }: RunStatusTagProps) {
  const { t } = useTranslation()

  if (status === "VOID") {
    // A voided run keeps its figures but is read-only; shown before the dispute tag so it is never hidden (UNI-88 Q11).
    return (
      <Tag
        icon={<StopOutlined />}
        className="!inline-flex !items-center !gap-1.5 !px-2.5 !py-0.5 !rounded-full !text-xs !font-medium"
      >
        {t("clearing.statusVoid", { fallback: "Đã hủy" })}
      </Tag>
    )
  }

  if (disputedCount > 0 && status !== "APPROVED") {
    return (
      <Tag
        icon={<ExclamationCircleOutlined />}
        className="!inline-flex !items-center !gap-1.5 !px-2.5 !py-0.5 !rounded-full !text-xs !font-medium !border-amber-200 !bg-amber-50 !text-amber-700"
      >
        Có tranh chấp
      </Tag>
    )
  }

  switch (status) {
    case "APPROVED":
      return (
        <Tag
          icon={<CheckCircleOutlined />}
          className="!inline-flex !items-center !gap-1.5 !px-2.5 !py-0.5 !rounded-full !text-xs !font-medium !border-emerald-200 !bg-emerald-50 !text-emerald-700"
        >
          Đã phê duyệt
        </Tag>
      )
    case "LEVEL_1_APPROVED":
      return (
        <Tag
          icon={<CheckCircleOutlined />}
          className="!inline-flex !items-center !gap-1.5 !px-2.5 !py-0.5 !rounded-full !text-xs !font-medium !border-purple-200 !bg-purple-50 !text-purple-700"
        >
          Đã duyệt cấp 1
        </Tag>
      )
    case "PENDING_APPROVAL":
      return (
        <Tag
          icon={<ClockCircleOutlined />}
          className="!inline-flex !items-center !gap-1.5 !px-2.5 !py-0.5 !rounded-full !text-xs !font-medium !border-blue-200 !bg-blue-50 !text-blue-700"
        >
          Chờ duyệt
        </Tag>
      )
    case "CALCULATED":
      return (
        <Tag
          icon={<CheckCircleOutlined />}
          className="!inline-flex !items-center !gap-1.5 !px-2.5 !py-0.5 !rounded-full !text-xs !font-medium !border-teal-200 !bg-teal-50 !text-teal-700"
        >
          Đã tính toán
        </Tag>
      )
    case "CALCULATING":
      return (
        <Tag
          icon={<SyncOutlined spin />}
          className="!inline-flex !items-center !gap-1.5 !px-2.5 !py-0.5 !rounded-full !text-xs !font-medium !border-sky-200 !bg-sky-50 !text-sky-700"
        >
          Đang tính toán
        </Tag>
      )
    case "REJECTED":
      return (
        <Tag
          icon={<CloseCircleOutlined />}
          className="!inline-flex !items-center !gap-1.5 !px-2.5 !py-0.5 !rounded-full !text-xs !font-medium !border-red-200 !bg-red-50 !text-red-700"
        >
          Bị từ chối
        </Tag>
      )
    case "DRAFT":
    default:
      return (
        <Tag
          icon={<FileTextOutlined />}
          className="!inline-flex !items-center !gap-1.5 !px-2.5 !py-0.5 !rounded-full !text-xs !font-medium !border-gray-200 !bg-gray-50 !text-gray-700"
        >
          Bản nháp
        </Tag>
      )
  }
}

