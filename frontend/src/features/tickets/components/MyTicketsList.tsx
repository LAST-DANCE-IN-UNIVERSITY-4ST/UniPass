"use client"

import { useEffect, useRef, useState } from "react"
import { generateUUID } from "../../../lib/util/uuid"
import { IdcardOutlined } from "@ant-design/icons"
import { Alert, Button, Empty, Pagination, Popconfirm, Skeleton, Tag } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { cancelTicket, listMyTickets } from "../../../services/ticketOrderService"
import { TicketDetailModal } from "./TicketDetailModal"
import { productLabel, ticketStatusLabel } from "../lib/productLabel"
import type { PassengerTicket, PassengerTicketStatus } from "../../../types/ticket"

const PAGE_SIZE = 10

const STATUS_COLOR: Record<PassengerTicketStatus, string> = {
  ISSUED: "default",
  ACTIVE: "success",
  EXHAUSTED: "warning",
  EXPIRED: "default",
  CANCELLED: "error",
  REFUNDED: "error",
}

/** Mobile passenger pattern "card list": the rider's own purchased tickets, newest first (UNI-72 Q1). */
export function MyTicketsList() {
  const { t } = useTranslation()
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [items, setItems] = useState<PassengerTicket[]>([])
  const [total, setTotal] = useState(0)
  const [cancellingId, setCancellingId] = useState<string | null>(null)
  const [cancelError, setCancelError] = useState<string | null>(null)
  const [detail, setDetail] = useState<PassengerTicket | null>(null)
  // One idempotency key per ticket, reused on a retry of the same cancel attempt (same contract as WalletTopUpForm).
  const cancelKeysRef = useRef<Map<string, string>>(new Map())

  const onCancel = async (passengerTicketId: string) => {
    let key = cancelKeysRef.current.get(passengerTicketId)
    if (!key) {
      key = generateUUID()
      cancelKeysRef.current.set(passengerTicketId, key)
    }
    setCancellingId(passengerTicketId)
    setCancelError(null)
    try {
      const cancelled = await cancelTicket(passengerTicketId, key)
      cancelKeysRef.current.delete(passengerTicketId)
      setItems((current) => current.map((item) => (item.passengerTicketId === passengerTicketId ? cancelled : item)))
    } catch (err) {
      setCancelError(err instanceof ApiError && err.message ? err.message : t("ticket.cancelError", { fallback: "Hủy vé thất bại" }))
    } finally {
      setCancellingId(null)
    }
  }

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const result = await listMyTickets(page, PAGE_SIZE)
        if (cancelled) return
        setItems(result.items)
        setTotal(result.totalElements)
      } catch (err) {
        if (cancelled) return
        setError(err instanceof ApiError && err.message ? err.message : t("ticket.loadError", { fallback: "Không tải được danh sách vé" }))
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [page, t])

  return (
    <div className="overflow-hidden rounded-2xl border border-border bg-surface shadow-card">
      <div className="p-4 sm:p-5">
        {loading ? (
          <Skeleton active paragraph={{ rows: 4 }} />
        ) : error ? (
          <Alert type="error" showIcon title={error} />
        ) : items.length === 0 ? (
          <Empty description={t("ticket.myTicketsEmpty", { fallback: "Bạn chưa mua vé nào" })} />
        ) : (
          <>
            {cancelError ? <Alert type="error" showIcon title={cancelError} closable onClose={() => setCancelError(null)} className="mb-3" /> : null}
            <ul className="m-0 flex list-none flex-col p-0">
              {items.map((ticket, index) => (
                <li
                  key={ticket.passengerTicketId}
                  className={`flex items-center justify-between gap-3 py-3 ${index === items.length - 1 ? "" : "border-b border-border"}`}
                >
                  <button
                    type="button"
                    className="flex min-w-0 flex-1 cursor-pointer items-center gap-3 border-0 bg-transparent p-0 text-left"
                    onClick={() => setDetail(ticket)}
                  >
                    <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-primary-soft text-lg text-primary">
                      <IdcardOutlined aria-hidden />
                    </span>
                    <span className="min-w-0">
                      <span className="block font-semibold text-text">{productLabel(t, ticket.productCode)}</span>
                      <span className="block truncate font-mono text-xs text-text-muted">{ticket.ticketNo}</span>
                      <span className="block text-xs text-text-muted">
                        {t("ticket.purchasedAtLabel", { fallback: "Ngày mua" })}:{" "}
                        {new Date(ticket.purchasedAt).toLocaleString("vi-VN")}
                      </span>
                    </span>
                  </button>
                  <div className="shrink-0 text-right">
                    <Tag color={STATUS_COLOR[ticket.status]} className="m-0">
                      {ticketStatusLabel(t, ticket.status)}
                    </Tag>
                    <div className="mt-1 font-semibold tabular-nums text-primary">
                      {ticket.pricePaidVnd.toLocaleString("vi-VN")}đ
                    </div>
                    <div className="mt-2 flex flex-col items-end gap-1">
                      <Button size="small" onClick={() => setDetail(ticket)}>
                        {t("ticket.viewDetail", { fallback: "Xem chi tiết" })}
                      </Button>
                      {ticket.status === "ISSUED" ? (
                        <Popconfirm
                          title={t("ticket.cancelConfirmTitle", { fallback: "Hủy vé này?" })}
                          description={t("ticket.cancelConfirmDescription", {
                            amount: ticket.pricePaidVnd.toLocaleString("vi-VN"),
                            fallback: "Vé sẽ bị hủy và {{amount}}đ được hoàn lại ngay vào ví của bạn.",
                          })}
                          okText={t("ticket.cancelConfirmOk", { fallback: "Hủy vé" })}
                          cancelText={t("common.cancel", { fallback: "Đóng" })}
                          onConfirm={() => void onCancel(ticket.passengerTicketId)}
                        >
                          <Button danger size="small" loading={cancellingId === ticket.passengerTicketId}>
                            {t("ticket.cancelAction", { fallback: "Hủy vé" })}
                          </Button>
                        </Popconfirm>
                      ) : null}
                    </div>
                  </div>
                </li>
              ))}
            </ul>
            <div className="mt-3 flex justify-end">
              <Pagination
                current={page + 1}
                pageSize={PAGE_SIZE}
                total={total}
                showSizeChanger={false}
                onChange={(nextPage) => setPage(nextPage - 1)}
              />
            </div>
          </>
        )}
      </div>

      <TicketDetailModal ticket={detail} onClose={() => setDetail(null)} />
    </div>
  )
}
