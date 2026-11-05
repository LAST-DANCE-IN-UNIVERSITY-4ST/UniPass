"use client"

import { useEffect, useState } from "react"
import { Alert, Empty, Pagination, Skeleton, Tag } from "antd"
import { FormPanel } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { listMyTickets } from "../../../services/ticketOrderService"
import { productLabel } from "../lib/productLabel"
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
    <FormPanel>
      <div className="p-4 sm:p-5">
        {loading ? (
          <Skeleton active paragraph={{ rows: 4 }} />
        ) : error ? (
          <Alert type="error" showIcon title={error} />
        ) : items.length === 0 ? (
          <Empty description={t("ticket.myTicketsEmpty", { fallback: "Bạn chưa mua vé nào" })} />
        ) : (
          <>
            <ul className="m-0 flex list-none flex-col p-0">
              {items.map((ticket, index) => (
                <li
                  key={ticket.passengerTicketId}
                  className="flex items-center justify-between gap-3 py-3"
                  style={index === items.length - 1 ? undefined : { borderBottom: "1px solid var(--color-border)" }}
                >
                  <div className="min-w-0">
                    <div className="font-semibold" style={{ color: "var(--color-text)" }}>
                      {productLabel(t, ticket.productCode)}
                    </div>
                    <div className="font-mono text-xs" style={{ color: "var(--color-text-muted)" }}>
                      {ticket.ticketNo}
                    </div>
                    <div className="text-xs" style={{ color: "var(--color-text-muted)" }}>
                      {t("ticket.purchasedAtLabel", { fallback: "Ngày mua" })}: {new Date(ticket.purchasedAt).toLocaleString("vi-VN")}
                    </div>
                  </div>
                  <div className="shrink-0 text-right">
                    <Tag color={STATUS_COLOR[ticket.status]} className="m-0">
                      {ticket.status}
                    </Tag>
                    <div className="mt-1 font-semibold" style={{ color: "var(--color-primary)" }}>
                      {ticket.pricePaidVnd.toLocaleString("vi-VN")}đ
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
    </FormPanel>
  )
}
