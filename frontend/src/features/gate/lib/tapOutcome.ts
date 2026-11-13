import type { GateDirection } from "../../../types/network"
import type { TapResponseDto } from "../../../types/tap"
import type { InsufficientBalanceData } from "./insufficientBalance"
import { formatVnd } from "./formatVnd"

type Translate = (key: string, opts?: { fallback?: string; [k: string]: unknown }) => string

export type OutcomeRow = { label: string; value: string; strong?: boolean }

export type TapOutcomeView = {
  tone: "success" | "warning" | "denied"
  title: string
  detail: string | null
  rows: OutcomeRow[]
}

/**
 * What the big screen of the simulated gate says after the server answered a tap (UNI-89 Q20). Every amount is a number the
 * server sent; nothing is computed here.
 */
export function describeTapOutcome(t: Translate, result: TapResponseDto, direction: GateDirection): TapOutcomeView {
  if (!result.allowed) {
    return {
      tone: "denied",
      title: t("gate.kiosk.denied", { fallback: "Từ chối" }),
      detail: result.denyReason?.trim() ? result.denyReason : t("gate.kiosk.deniedHint", { fallback: "Quẹt không được chấp nhận." }),
      rows: [],
    }
  }
  const rows: OutcomeRow[] = []
  let detail: string | null = null
  let tone: TapOutcomeView["tone"] = "success"

  if (direction === "BOARD") {
    if (result.fareAmountVnd != null && result.fareAmountVnd > 0) {
      rows.push({ label: t("gate.kiosk.held", { fallback: "Tạm giữ" }), value: formatVnd(result.fareAmountVnd), strong: true })
    } else {
      rows.push({ label: t("gate.kiosk.fare", { fallback: "Cước" }), value: t("gate.kiosk.noCharge", { fallback: "Không trừ ví" }), strong: true })
    }
    if (result.closedMissedRouteId != null) {
      tone = "warning"
      detail = t("gate.kiosk.closedPrevious", { fallback: "Chuyến trước chưa quẹt xuống nên được chốt đến cuối tuyến." })
    }
  } else {
    if (result.fareAmountVnd != null) {
      rows.push({
        label: t("gate.kiosk.tripFare", { fallback: "Cước chuyến" }),
        value: result.fareAmountVnd === 0 ? t("gate.kiosk.noCharge", { fallback: "Không trừ ví" }) : formatVnd(result.fareAmountVnd),
        strong: true,
      })
    }
    if (result.releasedAmountVnd != null && result.releasedAmountVnd > 0) {
      rows.push({ label: t("gate.kiosk.released", { fallback: "Hoàn lại" }), value: formatVnd(result.releasedAmountVnd) })
    }
    if (result.rideStatus === "EXIT_INFERRED") {
      tone = "warning"
      detail = t("gate.kiosk.inferred", { fallback: "Không ghi nhận lượt quẹt xuống; cước tính đến cuối tuyến." })
    }
  }
  if (result.balanceVnd != null) {
    rows.push({ label: t("gate.kiosk.balance", { fallback: "Số dư ví" }), value: formatVnd(result.balanceVnd) })
  }
  return {
    tone,
    title:
      direction === "BOARD"
        ? t("gate.kiosk.boardOk", { fallback: "Mời lên xe" })
        : t("gate.kiosk.alightOk", { fallback: "Quẹt xuống thành công" }),
    detail,
    rows,
  }
}

/** The big screen for a tap the server refused with an error (a bad QR, no balance, a closed ride, a lost connection). */
export function describeTapError(
  t: Translate,
  message: string,
  insufficient: InsufficientBalanceData | null,
): TapOutcomeView {
  const rows: OutcomeRow[] = insufficient
    ? [
        { label: t("gate.kiosk.balance", { fallback: "Số dư ví" }), value: formatVnd(insufficient.balanceVnd) },
        { label: t("gate.kiosk.requiredHold", { fallback: "Cần giữ" }), value: formatVnd(insufficient.requiredAmountVnd) },
        { label: t("gate.kiosk.shortfall", { fallback: "Cần nạp thêm" }), value: formatVnd(insufficient.shortfallVnd), strong: true },
      ]
    : []
  return { tone: "denied", title: t("gate.kiosk.denied", { fallback: "Từ chối" }), detail: message, rows }
}
