"use client"

import { Typography } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { RouteStopSequenceDto } from "../../../types/routeDiagram"
import { catalogOptionLabel } from "../lib/direction"
import { formatDistanceMetres } from "../lib/formatDistance"

type RouteStopDiagramViewProps = {
  sequence: RouteStopSequenceDto
}

function shortStopLabel(stopCode: string): string {
  return stopCode.replace(/^METRO_/, "").replace(/^BUS_/, "")
}

function isBusRoute(routeCode: string): boolean {
  return routeCode.toUpperCase().startsWith("BUS")
}

/** Dot timeline + schematic map from API coordinates (no map library). */
export function RouteStopDiagramView({ sequence }: RouteStopDiagramViewProps) {
  const { t } = useTranslation()
  const { stops } = sequence
  const bus = isBusRoute(sequence.routeCode)

  const lats = stops.map((s) => s.latitude)
  const lons = stops.map((s) => s.longitude)
  const minLat = Math.min(...lats)
  const maxLat = Math.max(...lats)
  const minLon = Math.min(...lons)
  const maxLon = Math.max(...lons)

  const w = 560
  const h = 260
  const padX = 48
  const padY = 52

  const toX = (lon: number) => {
    const span = maxLon - minLon || 0.001
    return padX + ((lon - minLon) / span) * (w - padX * 2)
  }
  const toY = (lat: number) => {
    const span = maxLat - minLat || 0.001
    return h - padY - ((lat - minLat) / span) * (h - padY * 2)
  }

  const linePoints = stops.map((s) => `${toX(s.longitude)},${toY(s.latitude)}`).join(" ")
  const lineStroke = bus ? "var(--color-bus)" : "var(--color-metro)"
  const softFill = bus ? "var(--color-warning-soft)" : "var(--color-primary-soft)"

  return (
    <div className="flex flex-col gap-5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <Typography.Text type="secondary" className="text-sm">
          {t("gate.diagramVariant", {
            fallback: "Biến thể {{code}} — cự ly tích lũy từ gốc tuyến (m).",
            code: sequence.directionCode,
          })}
        </Typography.Text>
        <span
          className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ${
            bus ? "bg-warning-soft text-text" : "bg-primary-soft text-primary-dark"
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
                    className={`mt-2 h-1 w-full min-w-[2.5rem] rounded-full ${bus ? "bg-bus" : "bg-metro"}`}
                    aria-hidden
                  />
                </div>
              ) : null}
              <div className="flex w-32 shrink-0 flex-col items-center text-center">
                <span
                  className={`relative flex h-4 w-4 items-center justify-center rounded-full border-[3px] ${
                    stop.terminal
                      ? bus
                        ? "border-bus bg-bus"
                        : "border-metro bg-metro"
                      : bus
                        ? "border-bus bg-surface"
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
        <div className="flex items-center justify-between border-b border-border bg-surface-muted px-4 py-2.5">
          <Typography.Text className="text-sm font-semibold text-text">
            {t("gate.diagramMap", { fallback: "Sơ đồ vị trí (demo)" })}
          </Typography.Text>
          <Typography.Text className="text-xs text-text-muted">
            {catalogOptionLabel(sequence.routeCode, sequence.routeName)}
          </Typography.Text>
        </div>
        <div className="p-3 sm:p-4">
          <svg
            viewBox={`0 0 ${w} ${h}`}
            className="block w-full"
            role="img"
            aria-label={t("gate.diagramMapAria", { fallback: "Sơ đồ vị trí các trạm trên tuyến" })}
          >
            <defs>
              <pattern id="gate-map-grid" width="28" height="28" patternUnits="userSpaceOnUse">
                <path
                  d="M 28 0 L 0 0 0 28"
                  fill="none"
                  stroke="var(--color-border)"
                  strokeWidth="1"
                  opacity="0.7"
                />
              </pattern>
              <filter id="gate-map-glow" x="-20%" y="-20%" width="140%" height="140%">
                <feGaussianBlur stdDeviation="2.5" result="blur" />
                <feMerge>
                  <feMergeNode in="blur" />
                  <feMergeNode in="SourceGraphic" />
                </feMerge>
              </filter>
            </defs>

            <rect x={0} y={0} width={w} height={h} fill="var(--color-page)" rx={12} />
            <rect x={0} y={0} width={w} height={h} fill={softFill} opacity={0.45} rx={12} />
            <rect x={8} y={8} width={w - 16} height={h - 16} fill="url(#gate-map-grid)" rx={10} />

            {stops.length > 1 ? (
              <>
                <polyline
                  fill="none"
                  stroke={lineStroke}
                  strokeWidth={10}
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  opacity={0.22}
                  points={linePoints}
                />
                <polyline
                  fill="none"
                  stroke={lineStroke}
                  strokeWidth={4}
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  points={linePoints}
                  filter="url(#gate-map-glow)"
                />
              </>
            ) : null}

            {stops.map((s, index) => {
              const x = toX(s.longitude)
              const y = toY(s.latitude)
              const labelAbove = index % 2 === 0
              const labelY = labelAbove ? y - 18 : y + 28
              const short = shortStopLabel(s.stopCode)
              return (
                <g key={s.stopId}>
                  <circle cx={x} cy={y} r={s.terminal ? 11 : 9} fill="var(--color-surface)" opacity={0.9} />
                  <circle
                    cx={x}
                    cy={y}
                    r={s.terminal ? 8 : 6.5}
                    fill={s.terminal ? lineStroke : "var(--color-surface)"}
                    stroke={lineStroke}
                    strokeWidth={3}
                  />
                  {s.terminal ? (
                    <circle cx={x} cy={y} r={2.5} fill="var(--color-surface)" />
                  ) : null}
                  <rect
                    x={x - short.length * 3.4 - 6}
                    y={labelY - 11}
                    width={short.length * 6.8 + 12}
                    height={16}
                    rx={8}
                    fill="var(--color-surface)"
                    stroke="var(--color-border)"
                    strokeWidth={1}
                  />
                  <text
                    x={x}
                    y={labelY}
                    textAnchor="middle"
                    className="text-[11px] font-semibold"
                    fill="var(--color-text)"
                  >
                    {short}
                  </text>
                </g>
              )
            })}
          </svg>
        </div>
      </div>
    </div>
  )
}
