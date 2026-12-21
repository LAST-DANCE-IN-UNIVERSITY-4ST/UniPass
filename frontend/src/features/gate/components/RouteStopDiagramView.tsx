"use client"

import { Typography } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { RouteStopSequenceDto } from "../../../types/routeDiagram"
import { catalogOptionLabel } from "../lib/direction"
import { formatDistanceMetres } from "../lib/formatDistance"
import { RouteMap, type RouteMapStop } from "./RouteMap"

type RouteStopDiagramViewProps = {
  sequence: RouteStopSequenceDto
  showVariant?: boolean
}

function isBusRoute(routeCode: string): boolean {
  return routeCode.toUpperCase().startsWith("BUS")
}

/** Dot timeline + a real map (OpenStreetMap, Leaflet) drawn from the stop coordinates the API returns (UNI-79 Q15). */
export function RouteStopDiagramView({ sequence, showVariant = true }: RouteStopDiagramViewProps) {
  const { t } = useTranslation()
  const { stops } = sequence
  const bus = isBusRoute(sequence.routeCode)

  const mapStops: RouteMapStop[] = stops.map((s) => ({
    id: s.stopId,
    code: s.stopCode,
    name: s.stopName,
    latitude: s.latitude,
    longitude: s.longitude,
    kind: s.terminal ? "terminal" : "stop",
    detail: `${t("gate.diagramSeq", { fallback: "STT {{n}}", n: s.seqNo })} · ${formatDistanceMetres(s.cumulativeDistanceM)}`,
  }))

  return (
    <div className="flex flex-col gap-5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        {showVariant && (
          <Typography.Text type="secondary" className="text-sm">
            {t("gate.diagramVariant", {
              fallback: "Biến thể {{code}} — cự ly tích lũy từ gốc tuyến (m).",
              code: sequence.directionCode,
            })}
          </Typography.Text>
        )}
        <span
          className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ${
            bus ? "bg-info-soft text-info" : "bg-primary-soft text-primary-dark"
          }`}
        >
          {bus
            ? t("gate.diagramModeBus", { fallback: "Buýt" })
            : t("gate.diagramModeMetro", { fallback: "Metro" })}
        </span>
      </div>

      <div className="overflow-x-auto rounded-xl border border-border bg-surface p-4 shadow-card">
        <ol className="m-0 flex min-w-min list-none items-start gap-0 p-0">
          {stops.map((stop, index) => (
            <li key={stop.stopId} className="flex items-start">
              {index > 0 ? (
                <div className="flex min-w-[5rem] flex-col items-center justify-center px-1 pt-3.5">
                  <span className="rounded-md bg-surface-muted px-1.5 py-0.5 text-[10px] font-semibold tabular-nums text-primary-dark">
                    +{formatDistanceMetres(stop.segmentDistanceM)}
                  </span>
                  <span
                    className={`mt-2 h-1 w-full min-w-[2.5rem] rounded-full ${bus ? "bg-info" : "bg-metro"}`}
                    aria-hidden
                  />
                </div>
              ) : null}
              <div className="flex w-32 shrink-0 flex-col items-center text-center">
                <span
                  className={`relative flex h-4 w-4 items-center justify-center rounded-full border-[3px] ${
                    stop.terminal
                      ? bus
                        ? "border-info bg-info"
                        : "border-metro bg-metro"
                      : bus
                        ? "border-info bg-surface"
                        : "border-metro bg-surface"
                  }`}
                  title={catalogOptionLabel(stop.stopCode, stop.stopName)}
                />
                <Typography.Text className="mt-2 text-xs font-semibold leading-tight text-text">
                  {stop.stopCode}
                </Typography.Text>
                <Typography.Text className="mt-0.5 line-clamp-2 text-[11px] leading-snug text-text-muted">
                  {stop.stopName}
                </Typography.Text>
                <Typography.Text className="mt-1 text-[10px] tabular-nums text-text-muted">
                  {t("gate.diagramSeq", { fallback: "STT {{n}}", n: stop.seqNo })}
                  {" · "}
                  {formatDistanceMetres(stop.cumulativeDistanceM)}
                </Typography.Text>
                <Typography.Text className="text-[10px] text-text-muted">
                  {stop.zoneCode}
                  {stop.terminal
                    ? ` · ${t("gate.diagramTerminal", { fallback: "Cuối tuyến" })}`
                    : ""}
                </Typography.Text>
              </div>
            </li>
          ))}
        </ol>
      </div>

      <div className="overflow-hidden rounded-xl border border-border bg-surface shadow-card">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-border bg-surface-muted px-4 py-2.5">
          <Typography.Text className="text-sm font-semibold text-text">
            {t("gate.diagramMap", { fallback: "Bản đồ vị trí các trạm" })}
          </Typography.Text>
          <div className="flex flex-wrap items-center gap-3 text-xs text-text-muted">
            <span className="inline-flex items-center gap-1.5">
              <span className={`inline-block h-1.5 w-6 rounded-full ${bus ? "bg-info" : "bg-metro"}`} aria-hidden />
              {bus
                ? t("gate.mapLegendBus", { fallback: "Tuyến buýt" })
                : t("gate.mapLegendMetro", { fallback: "Tuyến metro" })}
            </span>
            <span className="inline-flex items-center gap-1.5">
              <span
                className={`inline-block h-3 w-3 rounded-full border-2 bg-surface ${bus ? "border-info" : "border-metro"}`}
                aria-hidden
              />
              {t("gate.mapLegendStop", { fallback: "Trạm" })}
            </span>
            <span className="inline-flex items-center gap-1.5">
              <span className={`inline-block h-3 w-3 rounded-full ${bus ? "bg-info" : "bg-metro"}`} aria-hidden />
              {t("gate.mapLegendTerminal", { fallback: "Đầu / cuối" })}
            </span>
          </div>
        </div>
        <div className="p-3 sm:p-4">
          <RouteMap
            stops={mapStops}
            mode={bus ? "bus" : "metro"}
            ariaLabel={t("gate.diagramMapAria", { fallback: "Bản đồ vị trí các trạm trên tuyến" })}
          />
        </div>
      </div>
    </div>
  )
}
