"use client"

import { useEffect, useRef, useState } from "react"
import { generateUUID } from "../../../lib/util/uuid"
import { ScheduleOutlined } from "@ant-design/icons"
import { Alert, Button, Empty, Popconfirm, Skeleton, Tag } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { cancelTicket, listMyTickets } from "../../../services/ticketOrderService"
import { TicketDetailModal } from "./TicketDetailModal"
import { productLabel, ticketStatusLabel } from "../lib/productLabel"
import { formatLiveCountdown, groupTickets } from "../lib/ticketGrouping"
import { formatDateTime } from "../../clearing/lib/clearingFormat"
import type { PassengerTicket, PassengerTicketStatus } from "../../../types/ticket"

/** The API caps a page at 100 tickets (UNI-72 Q1); one page is enough to group a rider's tickets. */
const PAGE_SIZE = 100
const ENDED_PREVIEW = 5
const CLOCK_TICK_MS = 1_000

const STATUS_COLOR: Record<PassengerTicketStatus, string> = {
  ISSUED: "default",
  ACTIVE: "success",
  EXHAUSTED: "warning",
  EXPIRED: "default",
  CANCELLED: "error",
  REFUNDED: "error",
}

/**
 * The rider's own tickets in two groups: "Đang dùng" with a countdown, then "Đã hết hạn" (UNI-72 Q1, UNI-80 Q11).
 * The clock only decides how a ticket is shown; the server decides whether a tap is accepted.
 */
export function MyTicketsList() {
  const { t } = useTranslation()
  const [nowMs, setNowMs] = useState(() => Date.now())
  const [showAllEnded, setShowAllEnded] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [items, setItems] = useState<PassengerTicket[]>([])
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
        const result = await listMyTickets(0, PAGE_SIZE)
        if (cancelled) return
        setItems(result.items)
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
  }, [t])

  useEffect(() => {
    const ticker = window.setInterval(() => setNowMs(Date.now()), CLOCK_TICK_MS)
    return () => window.clearInterval(ticker)
  }, [])

  const { current, ended } = groupTickets(items, nowMs)
  const shownEnded = showAllEnded ? ended : ended.slice(0, ENDED_PREVIEW)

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
            <TicketGroupSection
              title={t("ticket.groupCurrent", { fallback: "Đang dùng" })}
              empty={t("ticket.groupCurrentEmpty", { fallback: "Chưa có vé đang dùng. Mua vé ở tab Mua vé." })}
              tickets={current}
              nowMs={nowMs}
              cancellingId={cancellingId}
              onOpen={setDetail}
              onCancel={(id) => void onCancel(id)}
            />
            {ended.length > 0 ? (
              <>
                <TicketGroupSection
                  title={t("ticket.groupEnded", { fallback: "Đã hết hạn" })}
                  tickets={shownEnded}
                  nowMs={nowMs}
                  cancellingId={cancellingId}
                  onOpen={setDetail}
                  onCancel={(id) => void onCancel(id)}
                />
                {ended.length > ENDED_PREVIEW ? (
                  <div className="mt-2 flex justify-center">
                    <Button type="link" onClick={() => setShowAllEnded((v) => !v)}>
                      {showAllEnded
                        ? t("ticket.endedShowLess", { fallback: "Thu gọn" })
                        : t("ticket.endedShowAll", { count: ended.length, fallback: "Xem tất cả {{count}} vé" })}
                    </Button>
                  </div>
                ) : null}
              </>
            ) : null}
          </>
        )}
      </div>

      <TicketDetailModal ticket={detail} onClose={() => setDetail(null)} />
    </div>
  )
}

interface TicketGroupSectionProps {
  title: string
  empty?: string
  tickets: PassengerTicket[]
  nowMs: number
  cancellingId: string | null
  onOpen: (ticket: PassengerTicket) => void
  onCancel: (passengerTicketId: string) => void
}

function TicketGroupSection({ title, empty, tickets, nowMs, cancellingId, onOpen, onCancel }: TicketGroupSectionProps) {
  const { t } = useTranslation()
  return (
    <section className="mb-4 last:mb-0">
      <h2 className="m-0 mb-1 text-sm font-bold uppercase tracking-wide text-text-muted">
        {title} <span className="tabular-nums">({tickets.length})</span>
      </h2>
      {tickets.length === 0 ? (
        empty ? <p className="m-0 py-2 text-sm text-text-muted">{empty}</p> : null
      ) : (
        <ul className="m-0 flex list-none flex-col p-0">
          {tickets.map((ticket, index) => {
            const countdown = ticket.status === "ACTIVE" ? formatLiveCountdown(t, ticket.validTo, nowMs) : ""
            return (
              <li
                key={ticket.passengerTicketId}
                className={`flex items-center justify-between gap-3 py-3 ${index === tickets.length - 1 ? "" : "border-b border-border"}`}
              >
                <button
                  type="button"
                  className="flex min-w-0 flex-1 cursor-pointer items-center gap-3 border-0 bg-transparent p-0 text-left"
                  onClick={() => onOpen(ticket)}
                >
                  <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-primary-soft text-lg text-primary">
                    <ScheduleOutlined aria-hidden />
                  </span>
                  <span className="min-w-0">
                    <span className="block font-semibold text-text">{productLabel(t, ticket.productCode)}</span>
                    <span className="block truncate font-mono text-xs text-text-muted">{ticket.ticketNo}</span>
                    {countdown ? (
                      <span className="block text-xs font-medium text-primary">
                        {t("ticket.countdownLabel", { fallback: "Còn lại" })}: {countdown}
                      </span>
                    ) : (
                      <span className="block text-xs text-text-muted">
                        {t("ticket.purchasedAtLabel", { fallback: "Ngày mua" })}:{" "}
                        {formatDateTime(ticket.purchasedAt)}
                      </span>
                    )}
                  </span>
                </button>
                <div className="shrink-0 text-right">
                  <Tag color={STATUS_COLOR[ticket.status]} className="m-0">
                    {ticketStatusLabel(t, ticket.status)}
                  </Tag>
                  <div className="mt-1 font-semibold tabular-nums text-primary">
                    {ticket.pricePaidVnd.toLocaleString("vi-VN")}đ
                  </div>
                  {ticket.status === "ISSUED" ? (
                    <div className="mt-2 flex justify-end">
                      <Popconfirm
                        title={t("ticket.cancelConfirmTitle", { fallback: "Hủy vé này?" })}
                        description={t("ticket.cancelConfirmDescription", {
                          amount: ticket.pricePaidVnd.toLocaleString("vi-VN"),
                          fallback: "Vé sẽ bị hủy và {{amount}}đ được hoàn lại ngay vào ví của bạn.",
                        })}
                        okText={t("ticket.cancelConfirmOk", { fallback: "Hủy vé" })}
                        cancelText={t("common.cancel", { fallback: "Đóng" })}
                        onConfirm={() => onCancel(ticket.passengerTicketId)}
                      >
                        <Button danger size="small" loading={cancellingId === ticket.passengerTicketId}>
                          {t("ticket.cancelAction", { fallback: "Hủy vé" })}
                        </Button>
                      </Popconfirm>
                    </div>
                  ) : null}
                </div>
              </li>
            )
          })}
        </ul>
      )}
    </section>
  )
}
