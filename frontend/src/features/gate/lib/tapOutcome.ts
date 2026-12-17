import type { GateDirection } from "../../../types/network"
import type { TapResponseDto } from "../../../types/tap"
import type { InsufficientBalanceData } from "./insufficientBalance"
import { formatVnd } from "./formatVnd"

type Translate = (key: string, opts?: { fallback?: string; [k: string]: unknown }) => string

export type OutcomeRow = { label: string; value: string; strong?: boolean }

export type TapOutcomeContext = {
  mode?: "BUS" | "METRO" | "BRT" | string
  routeLabel?: string | null
  stopLabel?: string | null
  deviceLabel?: string | null
  locale?: string
}

export type TapOutcomeView = {
  tone: "success" | "warning" | "denied"
  kind: "board" | "receipt" | "denied"
  title: string
  subtitle: string | null
  ticketBadge: string | null
  tappedAtText: string | null
  receiptCode: string | null
  heroLabel: string | null
  heroValue: string | null
  detail: string | null
  footerNote: string | null
  rows: OutcomeRow[]
  /** API path (after the base path) of the concession rider's face photo, for the staff to look at; null when there is none. */
  portraitPath: string | null
}

export const DEFAULT_AFC_TOAST_SECONDS = 7

/**
 * Seconds the AFC toast/receipt stays visible before returning to ready.
 * Reads `NEXT_PUBLIC_AFC_TOAST_SECONDS`; clamps into [5, 10] seconds when set, defaults to 7s.
 */
export function resolveAfcToastMs(raw: string | number | undefined | null): number {
  const num = typeof raw === "number" ? raw : raw == null || String(raw).trim() === "" ? Number.NaN : Number(raw)
  if (!Number.isFinite(num) || num <= 0) return DEFAULT_AFC_TOAST_SECONDS * 1_000
  const clamped = Math.min(10, Math.max(5, num))
  return Math.round(clamped * 1_000)
}

function formatTapTimestamp(iso: string | null | undefined, locale?: string): string {
  const date = iso ? new Date(iso) : new Date()
  const safe = Number.isNaN(date.getTime()) ? new Date() : date
  const tag = locale === "en" ? "en-GB" : "vi-VN"
  const clock = safe.toLocaleTimeString(tag, { hour: "2-digit", minute: "2-digit", second: "2-digit", hour12: false })
  const day = safe.toLocaleDateString(tag, { day: "2-digit", month: "2-digit", year: "numeric" })
  return `${clock} · ${day}`
}

function formatReceiptCode(rideId: number | null | undefined, iso: string | null | undefined): string | null {
  if (rideId == null) return null
  const date = iso ? new Date(iso) : new Date()
  const safe = Number.isNaN(date.getTime()) ? new Date() : date
  const day = `${safe.getFullYear()}${String(safe.getMonth() + 1).padStart(2, "0")}${String(safe.getDate()).padStart(2, "0")}`
  return `UP-${day}-${String(rideId).padStart(6, "0")}`
}

function formatDistanceKm(distanceM: number | null | undefined, locale?: string): string | null {
  if (distanceM == null || distanceM <= 0) return null
  const tag = locale === "en" ? "en-GB" : "vi-VN"
  return `${(distanceM / 1000).toLocaleString(tag, { maximumFractionDigits: 2 })} km`
}

/**
 * Names the exact ticket product for the AFC screen:
 * - TIME_PASS: Vé ngày / Vé tuần / Vé tháng (same on Metro and Bus)
 * - FREE_ENTITLEMENT: Vé miễn cước
 * - Metro PAYG / single: Vé lượt
 * - Bus PAYG: Vé cự ly
 */
export function resolveAfcTicketBadge(
  t: Translate,
  result: TapResponseDto,
  isMetro: boolean,
): string {
  if (result.coverageType === "TIME_PASS" || (result.coverageType == null && result.fareAmountVnd === 0)) {
    const code = result.ticketProductCode?.toUpperCase()
    if (code === "MULTI_DAY") return t("gate.kiosk.ticketDay", { fallback: "Vé ngày" })
    if (code === "MULTI_WEEK") return t("gate.kiosk.ticketWeek", { fallback: "Vé tuần" })
    if (code === "MULTI_MONTH") return t("gate.kiosk.ticketMonth", { fallback: "Vé tháng" })
    return t("gate.kiosk.ticketPeriod", { fallback: "Vé kỳ hạn" })
  }
  if (result.coverageType === "FREE_ENTITLEMENT") {
    return t("gate.kiosk.ticketFree", { fallback: "Vé miễn cước" })
  }
  if (isMetro) {
    return t("gate.kiosk.ticketSingleRide", { fallback: "Vé lượt" })
  }
  return t("gate.kiosk.ticketDistance", { fallback: "Vé cự ly" })
}

/**
 * Builds the AFC toast / receipt payload from the server's TapResponseDto. Every money figure comes from the server.
 */
export function describeTapOutcome(
  t: Translate,
  result: TapResponseDto,
  direction: GateDirection,
  modeOrCtx?: "BUS" | "METRO" | "BRT" | string | TapOutcomeContext,
): TapOutcomeView {
  const view = describeTapOutcomeBody(t, result, direction, modeOrCtx)
  const portraitPath =
    result.allowed && result.portraitEntitlementId && result.portraitEvidenceId != null
      ? `/afc/portraits/${result.portraitEntitlementId}/${result.portraitEvidenceId}`
      : null
  return { ...view, portraitPath }
}

function describeTapOutcomeBody(
  t: Translate,
  result: TapResponseDto,
  direction: GateDirection,
  modeOrCtx?: "BUS" | "METRO" | "BRT" | string | TapOutcomeContext,
): Omit<TapOutcomeView, "portraitPath"> {
  const ctx: TapOutcomeContext =
    typeof modeOrCtx === "string" || modeOrCtx == null ? { mode: modeOrCtx } : modeOrCtx

  if (!result.allowed) {
    return {
      tone: "denied",
      kind: "denied",
      title: t("gate.kiosk.denied", { fallback: "Từ chối" }),
      subtitle: null,
      ticketBadge: null,
      tappedAtText: formatTapTimestamp(result.tappedAt, ctx.locale),
      receiptCode: null,
      heroLabel: null,
      heroValue: null,
      detail: result.denyReason?.trim() ? result.denyReason : t("gate.kiosk.deniedHint", { fallback: "Quẹt không được chấp nhận." }),
      footerNote: null,
      rows: [],
    }
  }

  const isMetro = ctx.mode === "METRO"
  const ticketBadge = resolveAfcTicketBadge(t, result, isMetro)
  const tappedAtText = formatTapTimestamp(result.tappedAt, ctx.locale)
  const isPassOrFree =
    result.coverageType === "TIME_PASS" ||
    result.coverageType === "FREE_ENTITLEMENT" ||
    (result.coverageType == null && result.fareAmountVnd === 0)

  const rows: OutcomeRow[] = []
  let detail: string | null = null
  let tone: TapOutcomeView["tone"] = "success"
  let heroLabel: string | null = null
  let heroValue: string | null = null

  if (direction === "BOARD") {
    if (isPassOrFree) {
      heroLabel = t("gate.kiosk.fare", { fallback: "Cước" })
      heroValue = t("gate.kiosk.noCharge", { fallback: "Không trừ ví" })
      rows.push({ label: heroLabel, value: heroValue, strong: true })
    } else if (isMetro) {
      heroLabel = t("gate.kiosk.fare", { fallback: "Cước" })
      heroValue = t("gate.kiosk.settleAtExit", { fallback: "Tính tiền khi quẹt ra ga" })
      rows.push({ label: heroLabel, value: heroValue, strong: true })
    } else if (result.fareAmountVnd != null && result.fareAmountVnd > 0) {
      heroLabel = t("gate.kiosk.held", { fallback: "Tạm giữ" })
      heroValue = formatVnd(result.fareAmountVnd)
      rows.push({ label: heroLabel, value: heroValue, strong: true })
    } else {
      heroLabel = t("gate.kiosk.fare", { fallback: "Cước" })
      heroValue = t("gate.kiosk.settleAtExit", { fallback: "Tính tiền khi quẹt ra ga" })
      rows.push({ label: heroLabel, value: heroValue, strong: true })
    }

    rows.push({ label: t("gate.kiosk.ticketType", { fallback: "Loại vé" }), value: ticketBadge })
    const boardStop = ctx.stopLabel ?? result.originStopName
    if (boardStop) {
      rows.push({
        label: isMetro ? t("gate.kiosk.entryStation", { fallback: "Ga vào" }) : t("gate.kiosk.boardStop", { fallback: "Trạm lên" }),
        value: boardStop,
      })
    }
    if (result.vehiclePlate) {
      rows.push({
        label: t("gate.shift.vehicle", { fallback: "Xe" }),
        value: result.tripDepartTime ? `${result.vehiclePlate} · ${result.tripDepartTime}` : result.vehiclePlate,
      })
    }
    rows.push({ label: t("gate.kiosk.tapTime", { fallback: "Thời gian quẹt" }), value: tappedAtText })

    if (result.closedMissedRouteId != null) {
      tone = "warning"
      const charged = result.closedMissedFareVnd
      if (charged != null && charged > 0) {
        const missedMetro = result.closedMissedMode === "METRO"
        const routeName = result.closedMissedRouteName?.trim()
          || t(missedMetro ? "gate.kiosk.metroRouteFallback" : "gate.kiosk.busRouteFallback", {
            fallback: missedMetro ? "metro" : "xe buýt",
          })
        detail = t(missedMetro ? "gate.kiosk.missedMetroCharge" : "gate.kiosk.missedBusCharge", {
          route: routeName,
          amount: formatVnd(charged),
          fallback: missedMetro
            ? "Bạn chưa quẹt ra ở tuyến metro {{route}}. Hệ thống đã tính cước đến hết chặng: {{amount}}."
            : "Bạn chưa quẹt xuống tuyến xe buýt {{route}}. Hệ thống đã tính cước đến hết chặng: {{amount}}.",
        })
        rows.unshift({
          label: t(missedMetro ? "gate.kiosk.missedMetroFare" : "gate.kiosk.missedBusFare", {
            fallback: missedMetro ? "Cước metro đến hết chặng" : "Cước xe buýt đến hết chặng",
          }),
          value: formatVnd(charged),
        })
      } else {
        detail = t("gate.kiosk.closedPrevious", { fallback: "Chuyến trước chưa quẹt xuống nên được chốt đến cuối tuyến." })
      }
    }
    if (result.repeatTap) {
      detail = t("gate.kiosk.repeatTap", {
        fallback: "Thẻ đã quẹt lên chuyến này rồi. Không tính thêm tiền, vẫn là một chuyến.",
      })
    }

    return {
      tone,
      kind: "board",
      title: isMetro
        ? t("gate.kiosk.metroBoardOk", { fallback: "Mời qua cổng vào ga" })
        : t("gate.kiosk.boardOk", { fallback: "Mời lên xe" }),
      subtitle: t("gate.kiosk.tapInSuccessBadge", { fallback: "Quẹt thẻ thành công" }),
      ticketBadge,
      tappedAtText,
      receiptCode: null,
      heroLabel,
      heroValue,
      detail,
      footerNote: null,
      rows,
    }
  }

  if (result.fareAmountVnd != null) {
    heroLabel = t("gate.kiosk.tripFare", { fallback: "Cước chuyến" })
    heroValue = isPassOrFree && result.fareAmountVnd === 0
      ? t("gate.kiosk.noCharge", { fallback: "Không trừ ví" })
      : formatVnd(result.fareAmountVnd)
    rows.push({ label: heroLabel, value: heroValue, strong: true })
  }
  if (!isMetro && result.releasedAmountVnd != null && result.releasedAmountVnd > 0) {
    rows.push({ label: t("gate.kiosk.released", { fallback: "Hoàn lại" }), value: formatVnd(result.releasedAmountVnd) })
  }
  rows.push({ label: t("gate.kiosk.ticketType", { fallback: "Loại vé" }), value: ticketBadge })
  const alightStop = ctx.stopLabel ?? result.destinationStopName
  if (result.originStopName && alightStop) {
    rows.push({ label: t("gate.kiosk.journey", { fallback: "Hành trình" }), value: `${result.originStopName} → ${alightStop}` })
  } else if (alightStop) {
    rows.push({
      label: isMetro ? t("gate.kiosk.exitStation", { fallback: "Ga ra" }) : t("gate.kiosk.alightStop", { fallback: "Trạm xuống" }),
      value: alightStop,
    })
  }
  const km = formatDistanceKm(result.distanceM, ctx.locale)
  if (km) {
    rows.push({ label: t("gate.kiosk.distance", { fallback: "Quãng đường" }), value: km })
  }
  rows.push({ label: t("gate.kiosk.tapTime", { fallback: "Thời gian quẹt" }), value: tappedAtText })

  if (result.rideStatus === "EXIT_INFERRED") {
    tone = "warning"
    detail = t("gate.kiosk.inferred", { fallback: "Không ghi nhận lượt quẹt xuống; cước tính đến cuối tuyến." })
  }

  return {
    tone,
    kind: "receipt",
    title: isMetro
      ? t("gate.kiosk.metroAlightOk", { fallback: "Mời qua cổng ra ga" })
      : t("gate.kiosk.alightOk", { fallback: "Quẹt xuống thành công" }),
    subtitle: t("gate.kiosk.receiptTitle", { fallback: "Biên lai" }),
    ticketBadge,
    tappedAtText,
    receiptCode: formatReceiptCode(result.rideId, result.tappedAt),
    heroLabel,
    heroValue,
    detail,
    footerNote: null,
    rows,
  }
}

/** The toast / alert on the AFC gate when the server refused a tap with an error. Never exposes the passenger's wallet balance. */
export function describeTapError(
  t: Translate,
  message: string,
  insufficient: InsufficientBalanceData | null,
  direction?: GateDirection,
  mode?: "BUS" | "METRO" | "BRT" | string,
  locale?: string,
): TapOutcomeView {
  const requiredLabel =
    mode === "METRO"
      ? direction === "ALIGHT"
        ? t("gate.kiosk.tripFare", { fallback: "Cước chuyến" })
        : t("gate.kiosk.minEntryBalance", { fallback: "Tối thiểu vào ga" })
      : t("gate.kiosk.requiredHold", { fallback: "Cần giữ" })
  const rows: OutcomeRow[] = insufficient
    ? [{ label: requiredLabel, value: formatVnd(insufficient.requiredAmountVnd), strong: true }]
    : []
  return {
    tone: "denied",
    kind: "denied",
    title: t("gate.kiosk.denied", { fallback: "Từ chối" }),
    subtitle: null,
    ticketBadge: null,
    tappedAtText: formatTapTimestamp(null, locale),
    receiptCode: null,
    heroLabel: rows[0]?.label ?? null,
    heroValue: rows[0]?.value ?? null,
    detail: message,
    footerNote: null,
    rows,
    portraitPath: null,
  }
}
