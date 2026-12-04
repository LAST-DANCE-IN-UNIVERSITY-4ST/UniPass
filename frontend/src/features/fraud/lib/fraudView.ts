import type { FraudExplanation, FraudReason } from "../../../types/fraud"

/** Plain Vietnamese names of the seven Guard features (hướng dẫn UNI-97 mục 4.3). */
export const FEATURE_LABELS: Record<string, string> = {
  distinct_devices_10m_max: "Số thiết bị khác nhau trong 10 phút",
  min_inter_tap_seconds: "Khoảng cách ngắn nhất giữa hai lượt quẹt (giây)",
  max_implied_speed_kmh: "Tốc độ suy ra lớn nhất (km/h)",
  overlapping_open_rides: "Số chuyến đang mở chồng nhau",
  qr_expired_attempts_24h: "Lần quẹt QR hết hạn trong 24 giờ",
  deny_attempts_24h: "Lần quẹt bị từ chối trong 24 giờ",
  duplicate_tap_attempts_24h: "Lần quẹt lặp trong 24 giờ",
}

/** Parses the explanation JSON; an unreadable text gives an empty explanation (the screen then shows no reasons). */
export function parseExplanation(text: string): FraudExplanation {
  try {
    const parsed: unknown = JSON.parse(text)
    return parsed && typeof parsed === "object" ? (parsed as FraudExplanation) : {}
  } catch {
    return {}
  }
}

/** One sentence for a reason: the value, and how far it is from normal cards (z-score or the 99th percentile). */
export function describeReason(reason: FraudReason): string {
  const name = FEATURE_LABELS[reason.feature] ?? reason.feature
  const value = Number.isInteger(reason.value) ? String(reason.value) : reason.value.toFixed(1)
  if (reason.kind === "z" && reason.z !== undefined) {
    return `${name}: ${value} (lệch ${Math.abs(reason.z).toFixed(1)} độ lệch chuẩn so với thẻ bình thường)`
  }
  if (reason.p99 !== undefined) {
    return `${name}: ${value} (cao hơn mức 99% thẻ bình thường là ${reason.p99})`
  }
  return `${name}: ${value}`
}

/** Statuses a staff member may still choose from the current one (UNI-97 Q41 a: final states do not change). */
export function nextStatuses(current: string): Array<"UNDER_REVIEW" | "CONFIRMED" | "FALSE_POSITIVE" | "DISMISSED"> {
  if (current === "NEW") return ["UNDER_REVIEW", "CONFIRMED", "FALSE_POSITIVE", "DISMISSED"]
  if (current === "UNDER_REVIEW") return ["CONFIRMED", "FALSE_POSITIVE", "DISMISSED"]
  return []
}

const ALERT_TYPES: Record<string, string> = {
  PASS_SHARING: "Dùng chung vé",
  IMPOSSIBLE_TRAVEL: "Di chuyển bất khả thi",
  DUPLICATE_TAP: "Quẹt lặp",
  EXCESSIVE_INFERRED_EXIT: "Nhiều lần suy ra điểm xuống",
  BALANCE_MISMATCH: "Lệch số dư",
  VELOCITY: "Tần suất bất thường",
}

const SEVERITIES: Record<string, string> = { HIGH: "Cao", MEDIUM: "Trung bình", LOW: "Thấp" }

const STATUSES: Record<string, string> = {
  NEW: "Mới",
  UNDER_REVIEW: "Đang xem xét",
  CONFIRMED: "Đã xác nhận",
  FALSE_POSITIVE: "Báo nhầm",
  DISMISSED: "Đã bỏ qua",
}

const RIDE_ROLES: Record<string, string> = { PRIMARY: "Chuyến chính", EVIDENCE: "Bằng chứng", CONTEXT: "Bối cảnh" }

/** Plain Vietnamese for an alert type code (the code itself is not shown on screen). */
export function alertTypeLabel(code: string): string {
  return ALERT_TYPES[code] ?? code
}

/** Plain Vietnamese for the transport mode of an alert (1 bus, 2 metro); a dash when the alert has no mode (card rule, old alert). UNI-97 SPECS Q53, Q60. */
export function modeLabel(modeId: number | null | undefined): string {
  if (modeId === 1) return "Xe buýt"
  if (modeId === 2) return "Metro"
  return "—"
}

/** Plain Vietnamese for a severity code. */
export function severityLabel(code: string): string {
  return SEVERITIES[code] ?? code
}

/** Plain Vietnamese for an alert status code. */
export function statusLabel(code: string): string {
  return STATUSES[code] ?? code
}

/** Plain Vietnamese for the role of a ride in an alert. */
export function rideRoleLabel(code: string): string {
  return RIDE_ROLES[code] ?? code
}
