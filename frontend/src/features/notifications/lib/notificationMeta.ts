import type { ComponentType } from "react"
import {
  AuditOutlined,
  CarOutlined,
  FileDoneOutlined,
  FileProtectOutlined,
  SafetyCertificateOutlined,
  ScheduleOutlined,
  WalletOutlined,
} from "@ant-design/icons"
import type { NotificationDto } from "../../../types/notification"

/** Colour family of a notification, taken from the design tokens only. */
export type NotificationTone = "primary" | "success" | "warning" | "danger" | "info"

export interface NotificationMeta {
  Icon: ComponentType<{ className?: string }>
  tone: NotificationTone
  /** i18n key and Vietnamese fallback of the category chip. */
  categoryKey: string
  categoryFallback: string
}

const META_BY_CODE: Record<string, NotificationMeta> = {
  WALLET_TOPUP: { Icon: WalletOutlined, tone: "success", categoryKey: "notifications.catWallet", categoryFallback: "Ví" },
  TICKET_PURCHASED: { Icon: ScheduleOutlined, tone: "success", categoryKey: "notifications.catTicket", categoryFallback: "Vé" },
  TICKET_CONCESSION_REFUND: { Icon: WalletOutlined, tone: "success", categoryKey: "notifications.catWallet", categoryFallback: "Ví" },
  TICKET_CANCELLED: { Icon: ScheduleOutlined, tone: "warning", categoryKey: "notifications.catTicket", categoryFallback: "Vé" },
  WALLET_TOPUP_FAILED: { Icon: WalletOutlined, tone: "danger", categoryKey: "notifications.catWallet", categoryFallback: "Ví" },
  RIDE_CHARGED: { Icon: CarOutlined, tone: "info", categoryKey: "notifications.catRide", categoryFallback: "Chuyến đi" },
  TICKET_ACTIVATED: { Icon: ScheduleOutlined, tone: "primary", categoryKey: "notifications.catTicket", categoryFallback: "Vé" },
  IDENTITY_REVIEWED: { Icon: SafetyCertificateOutlined, tone: "primary", categoryKey: "notifications.catProfile", categoryFallback: "Hồ sơ" },
  ENTITLEMENT_REVIEWED: { Icon: SafetyCertificateOutlined, tone: "primary", categoryKey: "notifications.catProfile", categoryFallback: "Hồ sơ" },
  IDENTITY_SUBMITTED: { Icon: SafetyCertificateOutlined, tone: "warning", categoryKey: "notifications.catProfile", categoryFallback: "Hồ sơ" },
  ENTITLEMENT_SUBMITTED: { Icon: SafetyCertificateOutlined, tone: "warning", categoryKey: "notifications.catProfile", categoryFallback: "Hồ sơ" },
  IDENTITY_RECEIVED: { Icon: SafetyCertificateOutlined, tone: "success", categoryKey: "notifications.catProfile", categoryFallback: "Hồ sơ" },
  ENTITLEMENT_RECEIVED: { Icon: SafetyCertificateOutlined, tone: "success", categoryKey: "notifications.catProfile", categoryFallback: "Hồ sơ" },
  TAP_DENIED_INSUFFICIENT_BALANCE: { Icon: WalletOutlined, tone: "danger", categoryKey: "notifications.catWallet", categoryFallback: "Ví" },
  SETTLEMENT_PENDING_APPROVAL: { Icon: AuditOutlined, tone: "warning", categoryKey: "notifications.catSettlement", categoryFallback: "Bù trừ" },
  SETTLEMENT_APPROVED: { Icon: FileDoneOutlined, tone: "success", categoryKey: "notifications.catSettlement", categoryFallback: "Bù trừ" },
  SETTLEMENT_REJECTED: { Icon: FileProtectOutlined, tone: "danger", categoryKey: "notifications.catSettlement", categoryFallback: "Bù trừ" },
  SETTLEMENT_STEP_APPROVED: { Icon: FileDoneOutlined, tone: "info", categoryKey: "notifications.catSettlement", categoryFallback: "Bù trừ" },
  SETTLEMENT_SUBMITTED: { Icon: AuditOutlined, tone: "info", categoryKey: "notifications.catSettlement", categoryFallback: "Bù trừ" },
  SETTLEMENT_STATEMENT_CONFIRMED: { Icon: FileDoneOutlined, tone: "success", categoryKey: "notifications.catStatement", categoryFallback: "Sao kê" },
  SETTLEMENT_STATEMENT_DISPUTED: { Icon: FileProtectOutlined, tone: "danger", categoryKey: "notifications.catStatement", categoryFallback: "Sao kê" },
  SETTLEMENT_STATEMENT_READY: { Icon: FileProtectOutlined, tone: "info", categoryKey: "notifications.catStatement", categoryFallback: "Sao kê" },
}

const GENERIC_META: NotificationMeta = {
  Icon: AuditOutlined,
  tone: "primary",
  categoryKey: "notifications.catGeneral",
  categoryFallback: "Thông báo",
}

/** Reads the event code the server put in the JSON payload; an unreadable payload gives no code. Source: NotificationPublisherImpl payload. */
export function notificationCode(notification: NotificationDto): string | null {
  if (!notification.payload) return null
  try {
    const parsed: unknown = JSON.parse(notification.payload)
    if (typeof parsed === "object" && parsed !== null && "code" in parsed) {
      const code = (parsed as { code: unknown }).code
      return typeof code === "string" ? code : null
    }
  } catch {
    return null
  }
  return null
}

/** Icon, colour and category of a notification, by its event code; a generic look for a code this screen does not know. */
export function notificationMeta(notification: NotificationDto): NotificationMeta {
  const code = notificationCode(notification)
  return (code && META_BY_CODE[code]) || GENERIC_META
}

/** Foreground and soft background of a tone, as CSS variables of the design tokens. */
export function toneColors(tone: NotificationTone): { fg: string; bg: string } {
  switch (tone) {
    case "success":
      return { fg: "var(--color-success)", bg: "var(--color-success-soft)" }
    case "warning":
      return { fg: "var(--color-warning)", bg: "var(--color-warning-soft)" }
    case "danger":
      return { fg: "var(--color-danger)", bg: "var(--color-danger-soft)" }
    case "info":
      return { fg: "var(--color-info)", bg: "var(--color-info-soft)" }
    default:
      return { fg: "var(--color-primary)", bg: "var(--color-primary-soft)" }
  }
}
