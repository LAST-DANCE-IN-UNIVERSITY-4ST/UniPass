import type { RouteMapStop } from "../../gate/components/RouteMap"
import type { FraudEvidenceRide, FraudEvidenceTap, FraudExplanation, FraudReason } from "../../../types/fraud"
import { fillPhrase, reasonPhrase } from "./fraudExplain"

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

/** One plain sentence for a model reason: the measured value, compared with normal cards. */
export function describeReason(reason: FraudReason): string {
  const line = reasonPhrase(reason)
  return fillPhrase(line.fallback, line.params)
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

const SCORE_TYPES: Record<string, string> = {
  PERCENTILE: "Vị trí so với thẻ đi bình thường (gần 1 thì ít thẻ bình thường đáng nghi hơn)",
  PROBABILITY: "Xác suất do model tính, chưa phải xác suất gian lận thật",
}

const MEDIUM_TYPES: Record<string, string> = {
  APP_QR: "Thẻ ảo (mã QR)",
  NFC_CARD: "Thẻ vật lý",
  CCCD_CHIP: "Căn cước gắn chip",
  BANK_CARD_EMV: "Thẻ ngân hàng",
  PAPER_QR_TICKET: "Vé giấy mã QR",
  STAMP_QR: "Tem mã QR",
}

const TAP_TYPES: Record<string, string> = { IN: "Lên", OUT: "Xuống", INSPECT: "Kiểm tra" }

/** How the risk score was produced (hướng dẫn UNI-97, điểm phân vị hoặc xác suất chưa hiệu chuẩn). */
export function scoreTypeLabel(code: string | undefined): string {
  if (!code) return "—"
  return SCORE_TYPES[code] ?? code
}

/** Plain name of a fare medium. The token is never shown. */
export function mediumTypeLabel(code: string | null | undefined): string {
  if (!code) return "—"
  return MEDIUM_TYPES[code] ?? code
}

/** Boarding or alighting, for the timeline. */
export function tapTypeLabel(code: string): string {
  return TAP_TYPES[code] ?? code
}

/** One displayed feature row, in the fixed Guard order. A missing pair uses the sentinel 86.400 seconds (hướng dẫn mục 2). */
export function featureRows(features: Record<string, number> | undefined): Array<{ key: string; label: string; text: string; missingPair: boolean }> {
  if (!features) return []
  return Object.keys(FEATURE_LABELS)
    .filter((key) => typeof features[key] === "number")
    .map((key) => {
      const value = features[key]
      const missingPair = key === "min_inter_tap_seconds" && value === 86400
      return { key, label: FEATURE_LABELS[key], text: formatQuantity(key, value), missingPair }
    })
}

function formatQuantity(key: string, value: number): string {
  if (key === "max_implied_speed_kmh") return value.toLocaleString("vi-VN", { maximumFractionDigits: 1 })
  if (Number.isInteger(value)) return value.toLocaleString("vi-VN")
  return value.toLocaleString("vi-VN", { maximumFractionDigits: 2 })
}

/**
 * Stops to draw: the card's taps that have coordinates, oldest first.
 * When no tap has a coordinate, the boarding and alighting stops of the evidence rides.
 */
export function fraudMapStops(taps: readonly FraudEvidenceTap[], rides: readonly FraudEvidenceRide[]): RouteMapStop[] {
  const fromTaps = taps.filter((tap) => tap.latitude != null && tap.longitude != null)
  if (fromTaps.length > 0) {
    return fromTaps.map((tap, index) => ({
      id: `${tap.at}-${index}`,
      code: tap.stopCode ?? "",
      name: tap.stopName ?? tap.stopCode ?? "",
      latitude: tap.latitude as number,
      longitude: tap.longitude as number,
      kind: index === 0 ? "board" : index === fromTaps.length - 1 ? "alight" : "stop",
      detail: tap.routeCode ?? undefined,
    }))
  }
  const fromRides: RouteMapStop[] = []
  for (const ride of rides) {
    if (ride.originLatitude != null && ride.originLongitude != null) {
      fromRides.push({
        id: `board-${ride.rideId}`,
        code: ride.originStopCode ?? "",
        name: ride.originStopName ?? "",
        latitude: ride.originLatitude,
        longitude: ride.originLongitude,
        kind: "board",
        detail: ride.routeCode ?? undefined,
      })
    }
    if (ride.destinationLatitude != null && ride.destinationLongitude != null) {
      fromRides.push({
        id: `alight-${ride.rideId}`,
        code: ride.destinationStopCode ?? "",
        name: ride.destinationStopName ?? "",
        latitude: ride.destinationLatitude,
        longitude: ride.destinationLongitude,
        kind: "alight",
        detail: ride.routeCode ?? undefined,
      })
    }
  }
  return fromRides
}
