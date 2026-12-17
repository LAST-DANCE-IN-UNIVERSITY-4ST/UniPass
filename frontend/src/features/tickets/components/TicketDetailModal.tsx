"use client"

import { ScheduleOutlined } from "@ant-design/icons"
import { Button, Modal, Tag } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { PassengerTicket, PassengerTicketStatus } from "../../../types/ticket"
import { productHint, productLabel, ticketStatusLabel, ticketStatusNote } from "../lib/productLabel"
import { formatDateTime } from "../../clearing/lib/clearingFormat"

const STATUS_COLOR: Record<PassengerTicketStatus, string> = {
  ISSUED: "processing",
  ACTIVE: "success",
  EXHAUSTED: "warning",
  EXPIRED: "default",
  CANCELLED: "error",
  REFUNDED: "error",
}

export interface TicketDetailModalProps {
  ticket: PassengerTicket | null
  onClose: () => void
}

/** Official ticket slip: identity, amount the API returned, and the status in plain language. */
export function TicketDetailModal({ ticket, onClose }: TicketDetailModalProps) {
  const { t } = useTranslation()

  return (
    <Modal
      title={t("ticket.detailTitle", { fallback: "Chi tiết vé" })}
      open={ticket != null}
      onCancel={onClose}
      footer={
        <Button type="primary" onClick={onClose}>
          {t("ticket.detailClose", { fallback: "Đóng" })}
        </Button>
      }
      centered
      destroyOnHidden
      width={440}
    >
      {ticket ? (
        <article className="overflow-hidden rounded-xl border border-border bg-surface shadow-card">
          <header className="px-5 py-4 text-text-inverse" style={{ background: "var(--gradient-hero)" }}>
            <p className="m-0 text-[11px] font-semibold uppercase tracking-wide text-text-inverse/80">
              {t("ticket.detailKind", { fallback: "Vé liên thông" })}
            </p>
            <div className="mt-1 flex items-start justify-between gap-3">
              <h2 className="m-0 text-lg font-bold leading-snug">{productLabel(t, ticket.productCode)}</h2>
              <Tag color={STATUS_COLOR[ticket.status]} className="m-0 shrink-0">
                {ticketStatusLabel(t, ticket.status)}
              </Tag>
            </div>
            <p className="m-0 mt-1 text-xs text-text-inverse/85">{productHint(t, ticket.productCode)}</p>
          </header>

          <div className="flex items-center gap-3 border-b border-dashed border-border px-5 py-3">
            <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-primary-soft text-lg text-primary">
              <ScheduleOutlined aria-hidden />
            </span>
            <div className="min-w-0">
              <p className="m-0 text-xs text-text-muted">{t("ticket.ticketNoLabel", { fallback: "Mã vé" })}</p>
              <p className="m-0 truncate font-mono text-sm font-semibold text-text">{ticket.ticketNo}</p>
            </div>
          </div>

          <div className="bg-primary-soft px-5 py-4 text-center">
            <p className="m-0 text-xs font-medium text-text-muted">
              {t("ticket.pricePaidLabel", { fallback: "Đã thanh toán" })}
            </p>
            <p className="m-0 text-2xl font-bold tabular-nums text-primary">
              {ticket.pricePaidVnd.toLocaleString("vi-VN")}đ
            </p>
          </div>

          <dl className="m-0 divide-y divide-border px-5">
            <DetailRow
              label={t("ticket.riderClassLabel", { fallback: "Đối tượng" })}
              value={t(
                ticket.riderClass === "PRIORITY" ? "ticket.riderClassPriority" : "ticket.riderClassStandard",
                { fallback: ticket.riderClass === "PRIORITY" ? "Ưu tiên" : "Phổ thông" },
              )}
            />
            <DetailRow
              label={t("ticket.purchasedAtLabel", { fallback: "Ngày mua" })}
              value={formatDateTime(ticket.purchasedAt)}
            />
            <DetailRow
              label={t("ticket.detailScopeLabel", { fallback: "Phạm vi" })}
              value={t("ticket.detailScope", { fallback: "Xe buýt và metro trong thành phố" })}
            />
          </dl>

          <p className="m-0 border-t border-border bg-surface-muted px-5 py-3 text-xs leading-relaxed text-text-muted">
            {ticketStatusNote(t, ticket.status)}
          </p>
        </article>
      ) : null}
    </Modal>
  )
}

function DetailRow({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex items-baseline justify-between gap-4 py-2.5">
      <dt className="text-xs text-text-muted">{label}</dt>
      <dd className="m-0 text-right text-sm font-medium text-text">{value}</dd>
    </div>
  )
}
