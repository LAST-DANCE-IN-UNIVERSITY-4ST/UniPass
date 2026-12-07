import type { FraudEvidenceRide, FraudEvidenceTap, FraudExplanation, FraudReason } from "../../../types/fraud"

/** One staff sentence. `fallback` is Vietnamese. English lives under the same key. Placeholders that differ by language use a Vi/En suffix. */
export type Phrase = {
  key: string
  fallback: string
  params: Record<string, string | number>
}

type Translator = (key: string, options: { fallback: string; [param: string]: unknown }) => string

/** Fills `{{name}}` placeholders. Unknown names stay as written. */
export function fillPhrase(template: string, params: Record<string, string | number>): string {
  return template.replace(/\{\{\s*(\w+)\s*\}\}/g, (match, name: string) => {
    const value = params[name]
    return value !== undefined && value !== null ? String(value) : match
  })
}

/** The sentence in the active locale. The fallback is the Vietnamese sentence, used only when the key is missing. */
export function renderPhrase(t: Translator, line: Phrase): string {
  return t(line.key, { ...line.params, fallback: fillPhrase(line.fallback, line.params) })
}

const LEAD_FALLBACK: Record<string, string> = {
  PASS_SHARING:
    "Loại cảnh báo này là dấu hiệu dùng chung vé: cùng một thẻ xuất hiện trên nhiều thiết bị, có chuyến đang mở chồng nhau, hoặc mã QR đã hết hạn vẫn được đưa vào cổng.",
  IMPOSSIBLE_TRAVEL:
    "Loại cảnh báo này là di chuyển không kịp: hai lần quẹt của cùng một thẻ cách nhau quá ngắn so với quãng đường, nếu đi bằng xe buýt hoặc metro thì không tới nơi.",
  DUPLICATE_TAP: "Loại cảnh báo này là quẹt lặp: cùng một thẻ quẹt lại ngay sau lượt vừa quẹt.",
  VELOCITY:
    "Loại cảnh báo này là tần suất bất thường: thẻ quẹt quá dày, hoặc bị cổng từ chối quá nhiều lần trong một khoảng ngắn.",
  EXCESSIVE_INFERRED_EXIT:
    "Loại cảnh báo này là quá nhiều lần hệ thống phải tự suy ra điểm xuống, vì hành khách không quẹt khi xuống xe.",
  BALANCE_MISMATCH: "Loại cảnh báo này là số dư ví không khớp với các giao dịch đã ghi trên thẻ.",
}

const LEAD_OTHER =
  "Thẻ được đưa vào danh sách để nhân viên xem. Các câu bên dưới, dòng thời gian và các chuyến đi là bằng chứng đã lưu."

/** Plain reading of one feature number on the evidence table. */
export const FEATURE_HINT_FALLBACK: Record<string, string> = {
  distinct_devices_10m_max: "Số lớn nghĩa là trong 10 phút thẻ được dùng trên nhiều máy quẹt. Thẻ một người thường chỉ gặp một máy.",
  min_inter_tap_seconds: "Số nhỏ nghĩa là hai lần quẹt sát nhau. 86.400 nghĩa là không có hai lần quẹt để đo.",
  max_implied_speed_kmh: "Số lớn nghĩa là hai lần quẹt ở xa nhau nhưng cách nhau quá ít phút.",
  overlapping_open_rides: "Lớn hơn 0 nghĩa là thẻ đang có nhiều chuyến mở cùng lúc, như thể đang đi hai nơi một lúc.",
  qr_expired_attempts_24h: "Số lần mã QR đã hết hạn vẫn được đưa vào cổng trong 24 giờ.",
  deny_attempts_24h: "Số lần cổng từ chối thẻ trong 24 giờ.",
  duplicate_tap_attempts_24h: "Số lần quẹt lại ngay sau một lượt vừa quẹt, trong 24 giờ.",
}

/**
 * Why the card is on the list, then the evidence sentence.
 * A rule alert has no `reasons` array; the speed pair or the refused-tap count is the evidence.
 * Source: UNI-97 hướng dẫn mục 7 (nhân viên đọc lý do); de-xuat §8.
 */
export function whyPhrases(explanation: FraudExplanation, alertType: string): Phrase[] {
  const lines: Phrase[] = [leadPhrase(alertType)]
  const reasons = explanation.reasons ?? []
  if (reasons.length > 0) {
    lines.push(...reasons.map(reasonPhrase))
    return lines
  }
  if (explanation.speedKmh != null) {
    lines.push(travelPhrase(explanation))
    return lines
  }
  if (explanation.refusedTaps != null) {
    lines.push(refusedPhrase(explanation))
    return lines
  }
  const features = explanation.features
  if (features && Object.keys(features).length > 0) {
    lines.push(featuresPhrase(explanation.threshold))
    return lines
  }
  lines.push({
    key: "fraud.why.noDetail",
    fallback:
      "Phần giải thích lưu kèm không ghi từng dấu hiệu. Hãy đối chiếu dòng thời gian các lần quẹt và các chuyến đi bên dưới; đó là bằng chứng đã lưu theo thẻ này.",
    params: {},
  })
  return lines
}

/** Evidence sentences for the list. The lead sentence when the alert has no separate evidence line. */
export function listReasonPhrases(explanation: FraudExplanation, alertType: string): Phrase[] {
  const lines = whyPhrases(explanation, alertType)
  return lines.length > 1 ? lines.slice(1) : lines
}

/** One plain sentence for a model reason. Keeps the feature name the unit test looks for. */
export function reasonPhrase(reason: FraudReason): Phrase {
  const value = formatMeasure(reason.feature, reason.value)
  const usual = reason.p99 !== undefined ? formatMeasure(reason.feature, reason.p99) : ""
  const known = REASON_FALLBACK[reason.feature]
  if (known && (!known.includes("{{usual}}") || reason.p99 !== undefined)) {
    return {
      key: `fraud.why.reason.${reason.feature}`,
      fallback: known,
      params: { value, usual },
    }
  }
  const name = reason.feature
  const usualVi = usual ? ` (99% thẻ đi bình thường không vượt quá ${usual})` : ""
  const usualEn = usual ? ` (99% of normal cards stay at or below ${usual})` : ""
  return {
    key: "fraud.why.reason.other",
    fallback: "{{name}}: {{value}}. Mức này khác các thẻ đi bình thường{{usualVi}}.",
    params: { name, value, usualVi, usualEn },
  }
}

const REASON_FALLBACK: Record<string, string> = {
  distinct_devices_10m_max:
    "Trong một khoảng 10 phút, thẻ được quẹt trên {{value}} thiết bị khác nhau. Ở các thẻ đi bình thường, 99% không vượt quá {{usual}} thiết bị.",
  min_inter_tap_seconds:
    "Hai lần quẹt gần nhau nhất chỉ cách {{value}} giây. Khoảng cách này ngắn hơn nhiều so với thẻ đi bình thường.",
  max_implied_speed_kmh:
    "Tốc độ suy ra lớn nhất giữa hai lần quẹt là {{value}} km/h, cao hơn nhiều so với thẻ đi bình thường.",
  overlapping_open_rides:
    "Có {{value}} chuyến đang mở chồng lên nhau. Ở các thẻ đi bình thường, 99% không vượt quá {{usual}} chuyến.",
  qr_expired_attempts_24h:
    "Trong 24 giờ có {{value}} lần đưa mã QR đã hết hạn vào cổng. Ở các thẻ đi bình thường, 99% không vượt quá {{usual}} lần.",
  deny_attempts_24h:
    "Trong 24 giờ có {{value}} lần quẹt bị cổng từ chối. Ở các thẻ đi bình thường, 99% không vượt quá {{usual}} lần.",
  duplicate_tap_attempts_24h:
    "Trong 24 giờ có {{value}} lần quẹt lặp (quẹt lại ngay sau lượt vừa quẹt). Ở các thẻ đi bình thường, 99% không vượt quá {{usual}} lần.",
}

/** One tap on the timeline, as a sentence: when, up or down, where, route, device, and whether the gate let it through. */
export function tapPhrase(tap: FraudEvidenceTap): Phrase {
  const action = actionWords(tap.tapType)
  const result = resultWords(tap.resultCode)
  const named = tap.stopName ?? tap.stopCode ?? ""
  const routeVi = tap.routeCode ? ` Tuyến ${tap.routeCode}.` : ""
  const routeEn = tap.routeCode ? ` Route ${tap.routeCode}.` : ""
  const deviceVi = tap.deviceId != null ? ` Thiết bị số ${tap.deviceId}.` : ""
  const deviceEn = tap.deviceId != null ? ` Device ${tap.deviceId}.` : ""
  return {
    key: "fraud.tap.line",
    fallback: "{{at}}: {{actionVi}} tại {{placeVi}}.{{routeVi}}{{deviceVi}} Kết quả: {{resultVi}}.",
    params: {
      at: whenText(tap.at),
      actionVi: action.vi,
      actionEn: action.en,
      placeVi: named || "không rõ điểm dừng",
      placeEn: named || "unknown stop",
      routeVi,
      routeEn,
      deviceVi,
      deviceEn,
      resultVi: result.vi,
      resultEn: result.en,
    },
  }
}

/** One evidence ride, as a sentence: why it is attached, the route, boarding, alighting, and the distance in metres. */
export function ridePhrase(ride: FraudEvidenceRide): Phrase {
  const role = roleWords(ride.roleInAlert)
  const mode = modeWords(ride.modeId == null ? undefined : String(ride.modeId))
  const route = ride.routeCode ?? "—"
  const nameVi = ride.routeName ? ` — ${ride.routeName}` : ""
  const nameEn = ride.routeName ? ` — ${ride.routeName}` : ""
  const distanceVi = ride.distanceM != null ? ` Quãng đường ${ride.distanceM.toLocaleString("vi-VN")} m.` : ""
  const distanceEn = ride.distanceM != null ? ` Distance ${ride.distanceM.toLocaleString("vi-VN")} m.` : ""
  const originName = ride.originStopName ?? ride.originStopCode ?? ""
  const destinationName = ride.destinationStopName ?? ride.destinationStopCode ?? ""
  return {
    key: "fraud.ride.line",
    fallback:
      "{{roleVi}} Tuyến {{route}}{{nameVi}} ({{modeVi}}). Lên lúc {{boarded}} tại {{originVi}}. Xuống lúc {{alightedVi}} tại {{destinationVi}}.{{distanceVi}}",
    params: {
      roleVi: role.vi,
      roleEn: role.en,
      route,
      nameVi,
      nameEn,
      modeVi: mode.vi,
      modeEn: mode.en,
      boarded: whenText(ride.boardedAt),
      alightedVi: ride.alightedAt ? whenText(ride.alightedAt) : "chưa quẹt xuống",
      alightedEn: ride.alightedAt ? whenText(ride.alightedAt) : "no tap-out",
      originVi: originName || "không rõ điểm dừng",
      originEn: originName || "unknown stop",
      destinationVi: destinationName || "không rõ điểm dừng",
      destinationEn: destinationName || "unknown stop",
      distanceVi,
      distanceEn,
    },
  }
}

/** Plain name of a rule code stored in the explanation. The code itself is not shown. */
export function rulePhrase(code: string | undefined): Phrase | null {
  if (!code) return null
  if (code === "IMPOSSIBLE_TRAVEL_RULE") {
    return {
      key: "fraud.ruleName.impossibleTravel",
      fallback: "Quy tắc di chuyển liên thông: hai lần quẹt ở hai phương tiện, tốc độ vượt trần",
      params: {},
    }
  }
  if (code === "CARD_VELOCITY_RULE") {
    return {
      key: "fraud.ruleName.cardVelocity",
      fallback: "Quy tắc từ chối dày: nhiều lần quẹt bị từ chối trong một khoảng ngắn, kể cả lượt không gắn tuyến",
      params: {},
    }
  }
  return { key: "fraud.ruleName.other", fallback: "Quy tắc {{code}}", params: { code } }
}

function leadPhrase(alertType: string): Phrase {
  const fallback = LEAD_FALLBACK[alertType]
  if (!fallback) return { key: "fraud.why.lead.OTHER", fallback: LEAD_OTHER, params: {} }
  return { key: `fraud.why.lead.${alertType}`, fallback, params: {} }
}

function travelPhrase(explanation: FraudExplanation): Phrase {
  const first = modeWords(explanation.firstMode)
  const second = modeWords(explanation.secondMode)
  const params = {
    firstModeVi: first.vi,
    firstModeEn: first.en,
    secondModeVi: second.vi,
    secondModeEn: second.en,
    firstAt: whenText(explanation.firstTapAt),
    secondAt: whenText(explanation.secondTapAt),
    speed: formatMeasure("max_implied_speed_kmh", explanation.speedKmh ?? 0),
    ceiling: explanation.ceilingKmh != null ? formatMeasure("max_implied_speed_kmh", explanation.ceilingKmh) : "",
  }
  if (explanation.ceilingKmh == null) {
    return {
      key: "fraud.why.travelNoCeiling",
      fallback:
        "Bằng chứng: lần quẹt trước trên {{firstModeVi}} lúc {{firstAt}}, lần quẹt sau trên {{secondModeVi}} lúc {{secondAt}}. Tốc độ suy ra {{speed}} km/h.",
      params,
    }
  }
  return {
    key: "fraud.why.travel",
    fallback:
      "Bằng chứng: lần quẹt trước trên {{firstModeVi}} lúc {{firstAt}}, lần quẹt sau trên {{secondModeVi}} lúc {{secondAt}}. Tốc độ suy ra {{speed}} km/h, cao hơn trần {{ceiling}} km/h của mạng lưới.",
    params,
  }
}

function refusedPhrase(explanation: FraudExplanation): Phrase {
  return {
    key: "fraud.why.refused",
    fallback:
      "Bằng chứng: trong {{minutes}} phút, từ {{firstAt}} đến {{lastAt}}, thẻ bị từ chối {{count}} lần. Các lần này gồm cả lượt quẹt không gắn tuyến. Thẻ đi bình thường không bị từ chối dày như vậy.",
    params: {
      minutes: explanation.windowMinutes ?? "—",
      count: explanation.refusedTaps ?? "—",
      firstAt: whenText(explanation.firstAt),
      lastAt: whenText(explanation.lastAt),
    },
  }
}

function featuresPhrase(threshold: number | undefined): Phrase {
  if (threshold == null) {
    return {
      key: "fraud.why.featuresOnly",
      fallback:
        "Không có một dấu hiệu đơn lẻ nào được ghi riêng. Hãy đọc bảy số đo trong 24 giờ và dòng thời gian bên dưới để thấy thẻ khác các thẻ bình thường ở chỗ nào.",
      params: {},
    }
  }
  return {
    key: "fraud.why.featuresOnlyThreshold",
    fallback:
      "Không có một dấu hiệu đơn lẻ nào được ghi riêng. Điểm rủi ro của thẻ vẫn vượt ngưỡng đưa vào danh sách ({{threshold}}). Hãy đọc bảy số đo trong 24 giờ và dòng thời gian bên dưới.",
    params: { threshold: formatMeasure("score", threshold) },
  }
}

function formatMeasure(key: string, value: number): string {
  if (key === "max_implied_speed_kmh" || key === "score") {
    return value.toLocaleString("vi-VN", { maximumFractionDigits: key === "score" ? 4 : 1 })
  }
  if (Number.isInteger(value)) return value.toLocaleString("vi-VN")
  return value.toLocaleString("vi-VN", { maximumFractionDigits: 1 })
}

function whenText(value: string | null | undefined): string {
  if (!value) return "—"
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString("vi-VN")
}

function modeWords(code: string | undefined): { vi: string; en: string } {
  if (code === "BUS" || code === "1") return { vi: "xe buýt", en: "bus" }
  if (code === "METRO" || code === "2") return { vi: "metro", en: "metro" }
  return { vi: "không rõ phương tiện", en: "unknown mode" }
}

function actionWords(code: string): { vi: string; en: string } {
  if (code === "IN") return { vi: "lên xe", en: "boarded" }
  if (code === "OUT") return { vi: "xuống xe", en: "alighted" }
  if (code === "INSPECT") return { vi: "được soát vé trên xe", en: "inspected on board" }
  return { vi: `quẹt (${code})`, en: `tapped (${code})` }
}

function resultWords(code: string): { vi: string; en: string } {
  const known = RESULT[code]
  if (known) return known
  return {
    vi: `mã ${code} (chưa có diễn giải)`,
    en: `code ${code} (no plain-language name yet)`,
  }
}

const RESULT: Record<string, { vi: string; en: string }> = {
  ALLOW: { vi: "được cho qua", en: "allowed through" },
  DENY_NO_MEDIA: { vi: "từ chối vì không có thẻ hoặc mã", en: "refused: no card or code" },
  DENY_BLACKLIST: { vi: "từ chối vì thẻ đang bị chặn", en: "refused: card is blocked" },
  DENY_INSUFFICIENT: { vi: "từ chối vì số dư không đủ", en: "refused: balance too low" },
  DENY_WRONG_STATION: { vi: "từ chối vì sai ga hoặc sai điểm dừng", en: "refused: wrong station or stop" },
  DENY_EXPIRED: { vi: "từ chối vì vé hoặc mã đã hết hạn", en: "refused: ticket or code expired" },
  DENY_ALREADY_USED: { vi: "từ chối vì vé đã được dùng", en: "refused: ticket already used" },
  QR_CODE_INVALID: { vi: "từ chối vì mã QR không hợp lệ", en: "refused: QR code is not valid" },
  QR_CODE_EXPIRED: { vi: "từ chối vì mã QR đã hết hạn", en: "refused: QR code expired" },
  INSUFFICIENT_BALANCE: { vi: "từ chối vì số dư không đủ", en: "refused: balance too low" },
  TAP_OUT_WITHOUT_IN: { vi: "từ chối vì quẹt xuống khi chưa quẹt lên", en: "refused: tap-out with no tap-in" },
}

function roleWords(code: string): { vi: string; en: string } {
  if (code === "PRIMARY") {
    return { vi: "Chuyến gắn trực tiếp với cảnh báo.", en: "The ride attached directly to this alert." }
  }
  if (code === "EVIDENCE") return { vi: "Chuyến dùng làm bằng chứng.", en: "A ride kept as evidence." }
  if (code === "CONTEXT") return { vi: "Chuyến xung quanh, để so sánh.", en: "A nearby ride, for comparison." }
  return { vi: "Chuyến liên quan.", en: "A related ride." }
}
