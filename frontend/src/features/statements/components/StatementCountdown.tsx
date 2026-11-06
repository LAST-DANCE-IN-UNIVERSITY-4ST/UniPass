"use client"

import React, { useEffect, useState } from "react"
import { ClockCircleOutlined, ExclamationCircleOutlined, CheckCircleOutlined } from "@ant-design/icons"
import { formatDateTime } from "../../clearing/lib/clearingFormat"
import type { StatementStatus } from "../../../types/clearing"

interface StatementCountdownProps {
  deadline?: string | null
  status: StatementStatus
  autoConfirmed?: boolean
  confirmedAt?: string | null
}

export function StatementCountdown({
  deadline,
  status,
  autoConfirmed,
  confirmedAt,
}: StatementCountdownProps) {
  const [timeLeft, setTimeLeft] = useState<{
    days: number
    hours: number
    minutes: number
    seconds: number
    expired: boolean
  } | null>(null)

  useEffect(() => {
    if (!deadline || status !== "DRAFT") {
      setTimeLeft(null)
      return
    }

    const calcTime = () => {
      const target = new Date(deadline).getTime()
      const now = Date.now()
      const diff = target - now

      if (diff <= 0) {
        setTimeLeft({ days: 0, hours: 0, minutes: 0, seconds: 0, expired: true })
        return
      }

      const days = Math.floor(diff / (1000 * 60 * 60 * 24))
      const hours = Math.floor((diff / (1000 * 60 * 60)) % 24)
      const minutes = Math.floor((diff / (1000 * 60)) % 60)
      const seconds = Math.floor((diff / 1000) % 60)

      setTimeLeft({ days, hours, minutes, seconds, expired: false })
    }

    calcTime()
    const timer = setInterval(calcTime, 1000)
    return () => clearInterval(timer)
  }, [deadline, status])

  if (autoConfirmed || status === "AUTO_CONFIRMED") {
    return (
      <div className="bg-teal-50 border border-teal-200 rounded-xl p-3.5 flex items-center gap-3">
        <CheckCircleOutlined className="text-teal-600 text-lg flex-shrink-0" />
        <div className="text-xs text-teal-900 leading-snug">
          <span className="font-bold">Hệ thống đã tự động xác nhận số liệu:</span> Do quá thời hạn
          phản hồi quy định ({formatDateTime(deadline)}), bảng kê đã được tự động xác nhận theo quy
          trình thanh toán bù trừ.
        </div>
      </div>
    )
  }

  if (status === "CONFIRMED") {
    return (
      <div className="bg-emerald-50 border border-emerald-200 rounded-xl p-3.5 flex items-center gap-3">
        <CheckCircleOutlined className="text-emerald-600 text-lg flex-shrink-0" />
        <div className="text-xs text-emerald-900 leading-snug">
          <span className="font-bold">Đã xác nhận đối soát:</span> Bảng kê đã được kế toán đơn vị
          xác nhận thành công vào lúc {formatDateTime(confirmedAt)}.
        </div>
      </div>
    )
  }

  if (status === "DISPUTED") {
    return (
      <div className="bg-amber-50 border border-amber-300 rounded-xl p-3.5 flex items-center gap-3">
        <ExclamationCircleOutlined className="text-amber-600 text-lg flex-shrink-0" />
        <div className="text-xs text-amber-900 leading-snug">
          <span className="font-bold">Đang trong trạng thái khiếu nại:</span> Đơn vị đã gửi từ chối
          và yêu cầu rà soát đối soát lại số liệu.
        </div>
      </div>
    )
  }

  if (status === "DRAFT" && deadline) {
    if (timeLeft?.expired) {
      return (
        <div className="bg-amber-50 border border-amber-300 rounded-xl p-3.5 flex items-center gap-3">
          <ClockCircleOutlined className="text-amber-600 text-lg flex-shrink-0" />
          <div className="text-xs text-amber-900 leading-snug">
            <span className="font-bold">Đã hết hạn xác nhận đối soát:</span> Hệ thống đang tiến hành
            tự động xác nhận bảng kê theo quy chế đối soát liên thông.
          </div>
        </div>
      )
    }

    if (timeLeft) {
      const isUrgent = timeLeft.days === 0 && timeLeft.hours < 12
      return (
        <div
          className={`rounded-xl p-3.5 flex items-center justify-between gap-4 border ${
            isUrgent
              ? "bg-red-50 border-red-200 text-red-900"
              : "bg-blue-50 border-blue-200 text-blue-900"
          }`}
        >
          <div className="flex items-center gap-2.5">
            <ClockCircleOutlined
              className={`text-lg flex-shrink-0 ${isUrgent ? "text-red-600 animate-pulse" : "text-blue-600"}`}
            />
            <div className="text-xs leading-snug">
              <div className="font-bold">Thời hạn xác nhận đối soát:</div>
              <div className="text-[11px] opacity-80">
                Hạn chót: {formatDateTime(deadline)} (Quá thời hạn hệ thống sẽ tự động xác nhận)
              </div>
            </div>
          </div>

          <div className="flex items-center gap-1 font-mono text-sm font-black flex-shrink-0">
            {timeLeft.days > 0 && (
              <span className="bg-surface px-2 py-1 rounded shadow-xs border border-border/60">
                {timeLeft.days}d
              </span>
            )}
            <span className="bg-surface px-2 py-1 rounded shadow-xs border border-border/60">
              {String(timeLeft.hours).padStart(2, "0")}h
            </span>
            <span>:</span>
            <span className="bg-surface px-2 py-1 rounded shadow-xs border border-border/60">
              {String(timeLeft.minutes).padStart(2, "0")}m
            </span>
            <span>:</span>
            <span className="bg-surface px-2 py-1 rounded shadow-xs border border-border/60">
              {String(timeLeft.seconds).padStart(2, "0")}s
            </span>
          </div>
        </div>
      )
    }
  }

  return null
}

