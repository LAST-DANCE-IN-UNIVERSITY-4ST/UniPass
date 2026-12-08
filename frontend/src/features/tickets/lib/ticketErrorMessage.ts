import { ApiError } from "../../../lib/api/apiClient"
import type { Translate } from "../../../lib/i18n/i18nContext"

/** The Vietnamese `message` of each server error the buy-ticket screen can receive, copied from `ErrorCode.java`. */
export const TICKET_ERROR_MESSAGES = {
  INSUFFICIENT_BALANCE: "Số dư ví không đủ để giữ tiền/thanh toán cước",
  WALLET_NOT_ACTIVE: "Ví không ở trạng thái hoạt động",
  WALLET_NOT_FOUND: "Không tìm thấy ví của hành khách",
  TICKET_PRODUCT_NOT_SELLABLE: "Sản phẩm vé này chưa được bán trong đợt này",
  TICKET_PRODUCT_NOT_FOUND: "Không tìm thấy sản phẩm vé đang bán",
  TICKET_PRICE_NOT_FOUND: "Không tìm thấy giá vé còn hiệu lực",
  TICKET_ORDER_NOT_PAYABLE: "Đơn mua vé không còn ở trạng thái chờ thanh toán",
  ENTITLEMENT_REVIEW_PENDING: "Hồ sơ đang chờ duyệt (tối đa 03 ngày làm việc), tạm thời chưa thể mua vé tháng.",
} as const

export type TicketErrorCode = keyof typeof TICKET_ERROR_MESSAGES

const CODE_BY_MESSAGE = new Map<string, TicketErrorCode>(
  Object.entries(TICKET_ERROR_MESSAGES).map(([code, text]) => [text, code as TicketErrorCode]),
)

/** The `ErrorCode` name behind a failed ticket-order call, when its message is one of the known texts. */
export function ticketErrorCode(error: unknown): TicketErrorCode | undefined {
  return error instanceof ApiError ? CODE_BY_MESSAGE.get(error.message) : undefined
}

/** The text for a failed ticket-order call in the UI language (UNI-38 §3: insufficient balance links to /wallet). */
export function ticketErrorMessage(error: unknown, t: Translate): string {
  const code = ticketErrorCode(error)
  if (code) return t(`ticket.errors.server.${code}`, { fallback: TICKET_ERROR_MESSAGES[code] })
  if (error instanceof ApiError && error.message) return error.message
  return t("ticket.genericError", { fallback: "Có lỗi xảy ra, vui lòng thử lại" })
}
