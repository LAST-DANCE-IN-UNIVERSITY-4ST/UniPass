import type { TapResponseDto } from "../../../types/tap"
import type { GateDirection } from "../../../types/network"
import type { GateTapContextLabels } from "../components/GateTapPanel"
import { formatVnd } from "./formatVnd"

type Translate = (key: string, opts?: { fallback?: string; [k: string]: unknown }) => string

/** Builds chip rows for the gate tap banner from API amounts + selected context labels. */
export function buildGateTapBannerItems(
  t: Translate,
  result: TapResponseDto,
  direction: GateDirection,
  labels: GateTapContextLabels | null,
): { label: string; value: string }[] {
  const items: { label: string; value: string }[] = []

  if (labels?.routeLabel) {
    items.push({ label: t("gate.route", { fallback: "Tuyến" }), value: labels.routeLabel })
  }
  if (labels?.stopLabel) {
    items.push({
      label:
        direction === "BOARD"
          ? t("gate.stop", { fallback: "Điểm dừng / ga" })
          : t("gate.stopAlight", { fallback: "Điểm xuống / ga xuống" }),
      value: labels.stopLabel,
    })
  }
  if (labels?.deviceLabel) {
    items.push({
      label: t("gate.vehicleDevice", { fallback: "Thiết bị / xe" }),
      value: labels.deviceLabel,
    })
  }
  if (result.rideId != null) {
    items.push({
      label: t("gate.rideId", { fallback: "Mã chuyến" }),
      value: String(result.rideId),
    })
  }
  if (result.rideStatus === "OPEN") {
    if (result.fareAmountVnd === 0) {
      items.push({
        label: t("gate.fareAmount", { fallback: "Cước" }),
        value: t("gate.boardNoWalletCharge", { fallback: "Vé hợp lệ / Miễn cước · Không trừ ví" }),
      })
    } else if (result.fareAmountVnd != null && result.fareAmountVnd > 0) {
      items.push({
        label: t("gate.heldAmount", { fallback: "Đã giữ (đến cuối tuyến)" }),
        value: formatVnd(result.fareAmountVnd),
      })
    } else {
      items.push({
        label: t("gate.fareAmount", { fallback: "Cước" }),
        value: t("gate.boardSettleAtExit", { fallback: "Chưa trừ ví · Tính tiền khi quẹt ra ga" }),
      })
    }
  }
  const closed = result.rideStatus === "COMPLETED" || result.rideStatus === "EXIT_INFERRED"
  if (closed && result.fareAmountVnd != null) {
    if (result.fareAmountVnd === 0 && (result.releasedAmountVnd == null || result.releasedAmountVnd === 0)) {
      items.push({
        label: t("gate.tripFare", { fallback: "Phí chuyến" }),
        value: t("gate.alightNoWalletCharge", { fallback: "Ghi nhận hành trình · Không trừ ví" }),
      })
    } else {
      items.push({
        label:
          result.rideStatus === "EXIT_INFERRED"
            ? t("gate.tripFareInferred", { fallback: "Phí chuyến (tính đến cuối tuyến)" })
            : t("gate.tripFare", { fallback: "Phí chuyến" }),
        value: formatVnd(result.fareAmountVnd),
      })
    }
  }
  if (closed && result.releasedAmountVnd != null && result.releasedAmountVnd > 0) {
    items.push({
      label: t("gate.releasedAmount", { fallback: "Đã hoàn (không đi hết tuyến)" }),
      value: formatVnd(result.releasedAmountVnd),
    })
  }
  if (result.rideStatus === "EXIT_INFERRED") {
    items.push({
      label: t("gate.exitInferred", { fallback: "Ghi chú" }),
      value: t("gate.exitInferredHint", {
        fallback: "Quên tap-out — hệ thống chốt đến điểm cuối tuyến.",
      }),
    })
  }
  return items
}
