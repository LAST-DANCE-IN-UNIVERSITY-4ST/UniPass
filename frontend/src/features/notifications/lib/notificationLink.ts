import type { NotificationDto } from "../../../types/notification"
import { notificationCode } from "./notificationMeta"

/** Reads the JSON payload the server saved with a notification; an unreadable payload gives an empty object. */
function readPayload(notification: NotificationDto): Record<string, unknown> {
  if (!notification.payload) return {}
  try {
    const parsed: unknown = JSON.parse(notification.payload)
    return typeof parsed === "object" && parsed !== null ? (parsed as Record<string, unknown>) : {}
  } catch {
    return {}
  }
}

function idOf(payload: Record<string, unknown>, key: string): string | null {
  const value = payload[key]
  return typeof value === "string" && value.length > 0 ? value : null
}

/**
 * The page where the person acts on a notification, from its event code and the ids in its payload, or null when the
 * notification has no page to go to. Source: payloads of the server's NotificationEvent publishers.
 */
export function notificationHref(notification: NotificationDto): string | null {
  const code = notificationCode(notification)
  if (!code) return null
  const payload = readPayload(notification)
  const runId = idOf(payload, "settlementRunId")
  const statementId = idOf(payload, "operatorStatementId")

  switch (code) {
    case "SETTLEMENT_PENDING_APPROVAL":
      return runId ? `/approvals/${runId}` : "/approvals"
    case "SETTLEMENT_SUBMITTED":
    case "SETTLEMENT_STEP_APPROVED":
    case "SETTLEMENT_APPROVED":
    case "SETTLEMENT_REJECTED":
      return runId ? `/settlement/${runId}` : "/settlement"
    case "SETTLEMENT_STATEMENT_READY":
      return "/statements"
    case "SETTLEMENT_STATEMENT_CONFIRMED":
    case "SETTLEMENT_STATEMENT_DISPUTED":
      return statementId ? `/statements/${statementId}` : "/statements"
    case "WALLET_TOPUP":
    case "WALLET_TOPUP_FAILED":
    case "TAP_DENIED_INSUFFICIENT_BALANCE":
      return "/wallet"
    case "TICKET_PURCHASED":
    case "TICKET_ACTIVATED":
    case "TICKET_CANCELLED":
      return "/tickets"
    case "TICKET_CONCESSION_REFUND": {
      const receiptId = idOf(payload, "refundReceiptId")
      return receiptId ? `/receipts/${receiptId}` : "/tickets"
    }
    case "RIDE_CHARGED":
      return "/trips"
    case "IDENTITY_REVIEWED":
    case "IDENTITY_RECEIVED":
    case "ENTITLEMENT_REVIEWED":
    case "ENTITLEMENT_RECEIVED":
      return "/profile"
    case "IDENTITY_SUBMITTED":
      return "/entitlements/review"
    case "ENTITLEMENT_SUBMITTED":
      return "/entitlements/review"
    default:
      return null
  }
}
