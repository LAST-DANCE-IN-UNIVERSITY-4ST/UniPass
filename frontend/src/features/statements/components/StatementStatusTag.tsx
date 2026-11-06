"use client"

import React from "react"
import { Tag } from "antd"
import {
  CheckCircleOutlined,
  ClockCircleOutlined,
  ExclamationCircleOutlined,
  FileDoneOutlined,
  StopOutlined,
} from "@ant-design/icons"
import type { StatementStatus } from "../../../types/clearing"

interface StatementStatusTagProps {
  status: StatementStatus
  autoConfirmed?: boolean
}

export function StatementStatusTag({ status, autoConfirmed }: StatementStatusTagProps) {
  const s = String(status || "").toUpperCase().trim()

  if (autoConfirmed || s === "AUTO_CONFIRMED") {
    return (
      <Tag
        icon={<FileDoneOutlined />}
        className="!inline-flex !items-center !gap-1 !px-2.5 !py-0.5 !rounded-full !text-xs !font-semibold !bg-teal-50 !text-teal-700 !border-teal-200"
      >
        Hệ thống tự xác nhận
      </Tag>
    )
  }

  if (
    s === "CONFIRMED" ||
    s === "FINAL" ||
    s === "PAYOUT_SCHEDULED" ||
    s === "PAID" ||
    s === "PARTIALLY_PAID"
  ) {
    return (
      <Tag
        icon={<CheckCircleOutlined />}
        className="!inline-flex !items-center !gap-1 !px-2.5 !py-0.5 !rounded-full !text-xs !font-semibold !bg-emerald-50 !text-emerald-700 !border-emerald-200"
      >
        Đã xác nhận
      </Tag>
    )
  }

  if (s === "DISPUTED") {
    return (
      <Tag
        icon={<ExclamationCircleOutlined />}
        className="!inline-flex !items-center !gap-1 !px-2.5 !py-0.5 !rounded-full !text-xs !font-semibold !bg-amber-50 !text-amber-800 !border-amber-300"
      >
        Khiếu nại / Tranh chấp
      </Tag>
    )
  }

  if (s === "SUPERSEDED") {
    return (
      <Tag
        icon={<StopOutlined />}
        className="!inline-flex !items-center !gap-1 !px-2.5 !py-0.5 !rounded-full !text-xs !font-semibold !bg-gray-100 !text-gray-600 !border-gray-200"
      >
        Đã thay thế (bản cũ)
      </Tag>
    )
  }

  return (
    <Tag
      icon={<ClockCircleOutlined />}
      className="!inline-flex !items-center !gap-1 !px-2.5 !py-0.5 !rounded-full !text-xs !font-semibold !bg-blue-50 !text-blue-700 !border-blue-200"
    >
      Chờ đơn vị xác nhận
    </Tag>
  )
}

