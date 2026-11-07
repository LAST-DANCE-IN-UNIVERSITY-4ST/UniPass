import type { Translate } from "../../../lib/i18n/i18nContext"
import type { PassengerTicketStatus } from "../../../types/ticket"

/** The three fixed products of the catalog (UNI-38 Q4, docs/database/00-danh-gia-va-pham-vi.md). Labels only, never a price. */
export const PRODUCT_LABEL: Record<string, { key: string; fallback: string }> = {
  MULTI_DAY: { key: "ticket.productDay", fallback: "Vé ngày" },
  MULTI_WEEK: { key: "ticket.productWeek", fallback: "Vé tuần" },
  MULTI_MONTH: { key: "ticket.productMonth", fallback: "Vé tháng liên thông" },
}

export const PRODUCT_CODES = Object.keys(PRODUCT_LABEL) as (keyof typeof PRODUCT_LABEL)[]

export const PRODUCT_HINT: Record<string, { key: string; fallback: string }> = {
  MULTI_DAY: { key: "ticket.productDayHint", fallback: "Đi lại không giới hạn trong 1 ngày" },
  MULTI_WEEK: { key: "ticket.productWeekHint", fallback: "Sử dụng trong 7 ngày liên tiếp" },
  MULTI_MONTH: {
    key: "ticket.productMonthHint",
    fallback: "Đi lại thoải mái trong 1 tháng với mọi phương tiện",
  },
}

/** The display name of a product code, falling back to the code itself if it is ever an unknown one. */
export function productLabel(t: Translate, productCode: string): string {
  const label = PRODUCT_LABEL[productCode]
  return label ? t(label.key, { fallback: label.fallback }) : productCode
}

/** Short catalog blurb under the product name. Never a price. */
export function productHint(t: Translate, productCode: string): string {
  const hint = PRODUCT_HINT[productCode]
  return hint ? t(hint.key, { fallback: hint.fallback }) : ""
}

/** Passenger-facing ticket status. ISSUED means bought, not yet tapped (UNI-31). Never show the enum code. */
const TICKET_STATUS_LABEL: Record<PassengerTicketStatus, { key: string; fallback: string }> = {
  ISSUED: { key: "ticket.statusIssued", fallback: "Chưa sử dụng" },
  ACTIVE: { key: "ticket.statusActive", fallback: "Đang sử dụng" },
  EXHAUSTED: { key: "ticket.statusExhausted", fallback: "Đã dùng hết" },
  EXPIRED: { key: "ticket.statusExpired", fallback: "Đã hết hạn" },
  CANCELLED: { key: "ticket.statusCancelled", fallback: "Đã hủy" },
  REFUNDED: { key: "ticket.statusRefunded", fallback: "Đã hoàn tiền" },
}

export function ticketStatusLabel(t: Translate, status: PassengerTicketStatus): string {
  const label = TICKET_STATUS_LABEL[status]
  return t(label.key, { fallback: label.fallback })
}

/** One sentence under the status. ISSUED waits for the first tap (UNI-31); no dates are invented here. */
const TICKET_STATUS_NOTE: Record<PassengerTicketStatus, { key: string; fallback: string }> = {
  ISSUED: {
    key: "ticket.statusNoteIssued",
    fallback: "Hạn dùng bắt đầu khi bạn quẹt lần đầu tại cổng.",
  },
  ACTIVE: {
    key: "ticket.statusNoteActive",
    fallback: "Vé đã kích hoạt và đang trong hạn sử dụng.",
  },
  EXHAUSTED: {
    key: "ticket.statusNoteExhausted",
    fallback: "Vé đã dùng hết.",
  },
  EXPIRED: {
    key: "ticket.statusNoteExpired",
    fallback: "Vé đã quá hạn sử dụng.",
  },
  CANCELLED: {
    key: "ticket.statusNoteCancelled",
    fallback: "Vé đã được hủy.",
  },
  REFUNDED: {
    key: "ticket.statusNoteRefunded",
    fallback: "Tiền vé đã hoàn vào ví điện tử.",
  },
}

export function ticketStatusNote(t: Translate, status: PassengerTicketStatus): string {
  const note = TICKET_STATUS_NOTE[status]
  return t(note.key, { fallback: note.fallback })
}
