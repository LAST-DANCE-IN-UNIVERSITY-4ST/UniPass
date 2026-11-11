import type { TapResponseDto } from "../../../types/tap"
import type { GateDirection } from "../../../types/network"
import type { GateTapContextLabels } from "../components/GateTapPanel"
import { formatDistanceMetres } from "./formatDistance"
import { estimateTravelMinutes } from "./estimateTravelMinutes"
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
  if (result.rideStatus === "OPEN" && result.fareAmountVnd != null) {
    items.push({
      label: t("gate.heldAmount", { fallback: "Đã giữ (đến cuối tuyến)" }),
      value: formatVnd(result.fareAmountVnd),
    })
  }
  const closed = result.rideStatus === "COMPLETED" || result.rideStatus === "EXIT_INFERRED"
  if (closed && result.fareAmountVnd != null) {
    items.push({
      label:
        result.rideStatus === "EXIT_INFERRED"
          ? t("gate.tripFareInferred", { fallback: "Phí chuyến (tính đến cuối tuyến)" })
          : t("gate.tripFare", { fallback: "Phí chuyến" }),
      value: formatVnd(result.fareAmountVnd),
    })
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
  if (result.balanceVnd != null) {
    items.push({
      label: t("gate.balance", { fallback: "Số dư ví" }),
      value: formatVnd(result.balanceVnd),
    })
  }

  return items
}

/** Passenger QR banner chips from an OPEN ride history row. */
export function buildPassengerTapInItems(
  t: Translate,
  ride: {
    routeCode: string | null
    routeName: string | null
    mode: string
    originStopName: string | null
    distanceM: number | null
    fareAmountVnd: number | null
  },
): { label: string; value: string }[] {
  const items: { label: string; value: string }[] = []
  const route =
    ride.routeName?.trim() ||
    ride.routeCode?.trim() ||
    t("card.tapInRouteUnknown", { fallback: "Không rõ tuyến" })
  items.push({ label: t("card.tapInRoute", { fallback: "Tuyến" }), value: route })
  items.push({
    label: t("card.tapInMode", { fallback: "Phương tiện" }),
    value:
      ride.mode === "METRO"
        ? t("gate.diagramModeMetro", { fallback: "Metro" })
        : ride.mode === "BRT"
          ? t("card.tapInModeBrt", { fallback: "BRT" })
          : t("gate.diagramModeBus", { fallback: "Buýt" }),
  })
  if (ride.originStopName?.trim()) {
    items.push({
      label: t("card.tapInStop", { fallback: "Trạm lên" }),
      value: ride.originStopName.trim(),
    })
  }
  if (ride.fareAmountVnd != null) {
    items.push({
      label: t("card.tapInHold", { fallback: "Số tiền giữ" }),
      value: formatVnd(ride.fareAmountVnd),
    })
  }
  if (ride.distanceM != null && ride.distanceM > 0) {
    items.push({
      label: t("card.tapInDistance", { fallback: "Cự ly (đến cuối tuyến)" }),
      value: formatDistanceMetres(ride.distanceM),
    })
    const minutes = estimateTravelMinutes(ride.distanceM, ride.mode)
    if (minutes > 0) {
      items.push({
        label: t("card.tapInEta", { fallback: "Ước lượng thời gian" }),
        value: t("card.tapInEtaValue", {
          fallback: "khoảng {{minutes}} phút",
          minutes,
        }),
      })
    }
  }
  return items
}
