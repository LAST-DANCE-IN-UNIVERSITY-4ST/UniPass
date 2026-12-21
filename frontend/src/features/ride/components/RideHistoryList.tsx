"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Button, Empty, Modal, Pagination, Skeleton, Tag } from "antd"
import { ArrowRightOutlined } from "@ant-design/icons"
import { FormPanel, FormPanelTitle } from "../../../components/layout/FormPanel"
import { useTranslation, type Translate } from "../../../lib/i18n/i18nContext"
import { shortDashes } from "../../../lib/util/shortDashes"
import { ApiError } from "../../../lib/api/apiClient"
import { RideHistoryFilters } from "./RideHistoryFilters"
import { formatRideDistance } from "../lib/formatRideDistance"
import { EMPTY_RIDE_FILTER, hasRideFilter, toRideQuery, type RideFilterState, type RideQuery } from "../lib/rideFilter"
import { listMyRides } from "../../../services/rideService"
import { fetchRouteStopSequence, listRoutes } from "../../../services/networkCatalogService"
import type { RideHistory } from "../../../types/ride"
import { RouteMap, type RouteMapStop } from "../../gate/components/RouteMap"
import { resolveSecondsPerStage, simulatedPosition } from "../lib/journeySimulation"

const PAGE_SIZE = 10
const TEXT_DEBOUNCE_MS = 350

const STATUS_COLOR: Record<RideHistory["status"], string> = {
  OPEN: "processing",
  COMPLETED: "success",
  EXIT_INFERRED: "warning",
  CANCELLED: "error",
  DISPUTED: "error",
  FARE_FAILED: "error",
}

const MODE_BADGE: Record<RideHistory["mode"], string> = {
  BUS: "bg-warning-soft text-text",
  METRO: "bg-primary-soft text-primary",
  BRT: "bg-info-soft text-info",
}

const MODE_DOT: Record<RideHistory["mode"], string> = {
  BUS: "bg-bus",
  METRO: "bg-metro",
  BRT: "bg-info",
}

const MODE_ACCENT: Record<RideHistory["mode"], string> = {
  BUS: "border-l-bus",
  METRO: "border-l-metro",
  BRT: "border-l-info",
}

function localeTag(locale: string): string {
  return locale === "en" ? "en-GB" : "vi-VN"
}

function formatClock(iso: string, tag: string): string | null {
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return null
  return date.toLocaleTimeString(tag, { hour: "2-digit", minute: "2-digit", second: "2-digit", hour12: false })
}

function formatDay(iso: string, tag: string): string | null {
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return null
  return date.toLocaleDateString(tag, { weekday: "long", day: "2-digit", month: "2-digit", year: "numeric" })
}

function routeTitle(ride: RideHistory, t: Translate): string {
  const code = ride.routeCode ?? "-"
  if (ride.mode === "METRO") return t("ride.metroLine", { code, fallback: "Tuyến metro {{code}}" })
  if (ride.mode === "BRT") return t("ride.brtRoute", { code, fallback: "Tuyến BRT {{code}}" })
  return t("ride.busRoute", { code, fallback: "Tuyến xe buýt {{code}}" })
}

function elapsedLabel(boardedAt: string, nowMs: number, t: Translate): string {
  const start = Date.parse(boardedAt)
  if (Number.isNaN(start)) return t("ride.unknownTime", { fallback: "Không rõ giờ" })
  const totalSeconds = Math.max(0, Math.floor((nowMs - start) / 1000))
  const hours = Math.floor(totalSeconds / 3600)
  const minutes = Math.floor((totalSeconds % 3600) / 60)
  const seconds = totalSeconds % 60
  const clock = hours > 0
    ? `${hours}:${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}`
    : `${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}`
  return t("ride.durationRiding", { time: clock, fallback: "Đang đi · {{time}}" })
}

function durationLabel(boardedAt: string, alightedAt: string | null, t: Translate): string {
  if (!alightedAt) return t("ride.durationPending", { fallback: "Chưa xuống xe" })
  const start = Date.parse(boardedAt)
  const end = Date.parse(alightedAt)
  if (Number.isNaN(start) || Number.isNaN(end) || end < start) {
    return t("ride.unknownTime", { fallback: "Không rõ giờ" })
  }
  const totalSeconds = Math.floor((end - start) / 1000)
  const hours = Math.floor(totalSeconds / 3600)
  const minutes = Math.floor((totalSeconds % 3600) / 60)
  const seconds = totalSeconds % 60
  const parts: string[] = []
  if (hours > 0) parts.push(t("ride.durationHours", { hours, fallback: "{{hours}} giờ" }))
  if (minutes > 0 || hours > 0) parts.push(t("ride.durationMinutes", { minutes, fallback: "{{minutes}} phút" }))
  parts.push(t("ride.durationSeconds", { seconds, fallback: "{{seconds}} giây" }))
  return parts.join(" ")
}

/** The rider's own ride history, newest boarding first, read from GET /rides/mine (UNI-75 Q7). */
export function RideHistoryList({ active }: { active: boolean }) {
  const { t, locale } = useTranslation()
  const tag = localeTag(locale)
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [items, setItems] = useState<RideHistory[]>([])
  const [total, setTotal] = useState(0)
  const [selected, setSelected] = useState<RideHistory | null>(null)
  const [filter, setFilter] = useState<RideFilterState>(EMPTY_RIDE_FILTER)
  // The text box waits for a pause in typing before it asks the server.
  const [debouncedText, setDebouncedText] = useState(filter.text)
  useEffect(() => {
    const timer = window.setTimeout(() => setDebouncedText(filter.text), TEXT_DEBOUNCE_MS)
    return () => window.clearTimeout(timer)
  }, [filter.text])
  const query = useMemo(() => toRideQuery({ ...filter, text: debouncedText }), [filter, debouncedText])
  // The request depends on the query's content, not its identity.
  const queryKey = JSON.stringify(query)

  const changeFilter = (next: RideFilterState) => {
    setSelected(null)
    setPage(0)
    setFilter(next)
  }

  useEffect(() => {
    if (!active) return
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const result = await listMyRides(page, PAGE_SIZE, JSON.parse(queryKey) as RideQuery)
        if (cancelled) return
        setItems(result.items.map((ride) => ({
          ...ride,
          routeName: ride.routeName && shortDashes(ride.routeName),
          originStopName: ride.originStopName && shortDashes(ride.originStopName),
          destinationStopName: ride.destinationStopName && shortDashes(ride.destinationStopName),
        })))
        setTotal(result.totalElements)
      } catch (err) {
        if (cancelled) return
        setError(err instanceof ApiError && err.message ? err.message : t("ride.loadError", { fallback: "Không tải được lịch sử chuyến đi" }))
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    // Skip the discarded first effect when Strict Mode replays the initial mount.
    queueMicrotask(() => {
      if (!cancelled) void load()
    })
    return () => {
      cancelled = true
    }
  }, [active, page, queryKey, t])

  // Keep the current page and filters while the passenger looks up another trip.
  if (!active) return null

  return (
    <FormPanel>
      <FormPanelTitle>
        <span className="flex w-full items-baseline justify-between gap-3">
          <span>{t("ride.listTitle", { fallback: "Danh sách chuyến" })}</span>
          {!loading && !error ? (
            <span className="text-sm font-medium text-text-muted">
              {t("ride.tripCount", { count: total, fallback: "{{count}} chuyến" })}
            </span>
          ) : null}
        </span>
      </FormPanelTitle>
      <RideHistoryFilters value={filter} onChange={changeFilter} />
      <div className="p-0">
        {loading ? (
          <div className="p-4 sm:p-5">
            <Skeleton active paragraph={{ rows: 6 }} />
          </div>
        ) : error ? (
          <div className="p-4 sm:p-5">
            <Alert type="error" showIcon title={error} />
          </div>
        ) : items.length === 0 ? (
          <div className="p-4 sm:p-5">
            <Empty
              description={
                hasRideFilter(filter)
                  ? t("ride.emptyFiltered", { fallback: "Không có chuyến nào khớp bộ lọc" })
                  : t("ride.empty", { fallback: "Bạn chưa có chuyến đi nào" })
              }
            />
          </div>
        ) : (
          <>
            <ul className="m-0 list-none p-0">
              {items.map((ride, index) => (
                <RideHistoryRow
                  key={ride.rideId}
                  ride={ride}
                  tag={tag}
                  t={t}
                  last={index === items.length - 1}
                  onOpen={() => setSelected(ride)}
                />
              ))}
            </ul>
            <div className="flex justify-end px-4 py-3 sm:px-5" style={{ borderTop: "1px solid var(--color-border)" }}>
              <Pagination
                current={page + 1}
                pageSize={PAGE_SIZE}
                total={total}
                showSizeChanger={false}
                onChange={(nextPage) => {
                  setSelected(null)
                  setPage(nextPage - 1)
                }}
              />
            </div>
          </>
        )}
      </div>
      {/* Ant Design retains hidden children. Unmount the map so reopening the same ride reloads its stops. */}
      {selected && <RideDetailModal ride={selected} tag={tag} t={t} onClose={() => setSelected(null)} />}
    </FormPanel>
  )
}

function fareLabel(ride: RideHistory, tag: string): string | null {
  if (ride.fareAmountVnd == null) return null
  return `${ride.fareAmountVnd.toLocaleString(tag)}đ`
}

function formatListWhen(iso: string, tag: string): string {
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return "-"
  const day = date.toLocaleDateString(tag, { day: "2-digit", month: "2-digit", year: "numeric" })
  const clock = date.toLocaleTimeString(tag, { hour: "2-digit", minute: "2-digit", hour12: false })
  return `${clock} · ${day}`
}

function RideHistoryRow({
  ride,
  tag,
  t,
  last,
  onOpen,
}: {
  ride: RideHistory
  tag: string
  t: Translate
  last: boolean
  onOpen: () => void
}) {
  const fare = fareLabel(ride, tag)
  return (
    <li
      className={`flex items-center justify-between gap-3 border-l-4 px-4 py-3 sm:px-5 ${MODE_ACCENT[ride.mode]}`}
      style={last ? undefined : { borderBottom: "1px solid var(--color-border)" }}
    >
      <div className="flex min-w-0 items-start gap-3">
        <span className={`mt-1 h-2.5 w-2.5 shrink-0 rounded-full ${MODE_DOT[ride.mode]}`} aria-hidden />
        <div className="min-w-0">
          <div className="flex flex-wrap items-center gap-2">
            <span className={`inline-flex rounded-full px-2 py-0.5 text-xs font-semibold ${MODE_BADGE[ride.mode]}`}>
              {t(`ride.mode.${ride.mode}`, { fallback: ride.mode })}
            </span>
            <span className="truncate font-semibold text-text">{routeTitle(ride, t)}</span>
          </div>
          {ride.routeName ? <p className="m-0 mt-0.5 truncate text-sm text-text-muted">{ride.routeName}</p> : null}
          <p className="m-0 mt-1 flex min-w-0 items-center gap-1.5 text-sm text-text">
            <span className="truncate">{ride.originStopName ?? t("ride.unknownStop", { fallback: "Không rõ điểm dừng" })}</span>
            <ArrowRightOutlined aria-hidden className="shrink-0 text-[10px] text-text-muted" />
            <span className="truncate">
              {ride.destinationStopName ?? t("ride.notYetAlighted", { fallback: "Chưa quẹt xuống" })}
            </span>
          </p>
          <p className="m-0 mt-0.5 text-xs text-text-muted">{formatListWhen(ride.boardedAt, tag)}</p>
        </div>
      </div>
      <div className="flex shrink-0 flex-col items-end gap-1.5">
        <Tag color={STATUS_COLOR[ride.status]} className="m-0">
          {t(`ride.status.${ride.status}`, { fallback: ride.status })}
        </Tag>
        <p className={`m-0 font-semibold tabular-nums ${fare != null ? "text-primary" : "text-text-muted"}`}>
          {fare ?? "-"}
        </p>
        <Button size="small" onClick={onOpen}>
          {t("ride.viewDetail", { fallback: "Xem chi tiết" })}
        </Button>
      </div>
    </li>
  )
}

export function RideDetailModal({
  ride,
  tag,
  t,
  onClose,
}: {
  ride: RideHistory | null
  tag: string
  t: Translate
  onClose: () => void
}) {
  return (
    <Modal
      title={t("ride.detailTitle", { fallback: "Chi tiết chuyến đi" })}
      open={ride != null}
      onCancel={onClose}
      footer={
        <Button type="primary" onClick={onClose}>
          {t("ride.detailClose", { fallback: "Đóng" })}
        </Button>
      }
      centered
      width={640}
    >
      {ride ? <RideDetail ride={ride} tag={tag} t={t} /> : null}
    </Modal>
  )
}

// The stops of one ride that can be drawn: the boarding and the alighting stop, only when their coordinates are known.
function rideMapStops(ride: RideHistory, t: Translate): RouteMapStop[] {
  const stops: RouteMapStop[] = []
  if (ride.originLatitude != null && ride.originLongitude != null) {
    stops.push({
      id: "board",
      code: ride.originStopCode ?? "",
      name: ride.originStopName ?? t("ride.unknownStop", { fallback: "Không rõ điểm dừng" }),
      latitude: ride.originLatitude,
      longitude: ride.originLongitude,
      kind: "board",
    })
  }
  if (ride.destinationLatitude != null && ride.destinationLongitude != null) {
    stops.push({
      id: "alight",
      code: ride.destinationStopCode ?? "",
      name: ride.destinationStopName ?? t("ride.unknownStop", { fallback: "Không rõ điểm dừng" }),
      latitude: ride.destinationLatitude,
      longitude: ride.destinationLongitude,
      kind: "alight",
    })
  }
  return stops
}

function sameStop(code: string | null, name: string | null, stopCode: string, stopName: string): boolean {
  const leftCode = code?.trim().toUpperCase()
  const rightCode = stopCode.trim().toUpperCase()
  if (leftCode && rightCode && leftCode === rightCode) return true
  const leftName = name?.trim().toLowerCase()
  const rightName = stopName.trim().toLowerCase()
  return Boolean(leftName && rightName && shortDashes(leftName) === shortDashes(rightName))
}

let catalogRoutes: ReturnType<typeof listRoutes> | null = null

/**
 * The route drawn the same way as the trip screen: GET /routes, then GET /routes/{id}/stop-sequence.
 * Boarding and alighting stops are marked on that line. One load per route; the live clock must not fetch again.
 */
function RideRouteMap({ ride, t }: { ride: RideHistory; t: Translate }) {
  const [stops, setStops] = useState<RouteMapStop[] | null>(null)
  const routeCode = ride.routeCode
  const originCode = ride.originStopCode
  const originName = ride.originStopName
  const destinationCode = ride.destinationStopCode
  const destinationName = ride.destinationStopName

  useEffect(() => {
    let cancelled = false
    const fallback = rideMapStops(ride, t)
    const finish = (next: RouteMapStop[]) => {
      if (!cancelled) setStops(next)
    }
    if (!routeCode) {
      finish(fallback)
      return () => {
        cancelled = true
      }
    }
    catalogRoutes ??= listRoutes()
    catalogRoutes
      .then(async (routes) => {
        if (cancelled) return null
        const match = routes.find((route) => route.routeCode.toUpperCase() === routeCode.toUpperCase())
        if (!match) return null
        return fetchRouteStopSequence(match.routeId)
      })
      .then((sequence) => {
        if (cancelled) return
        if (!sequence || sequence.stops.length === 0) {
          finish(fallback)
          return
        }
        finish(
          sequence.stops.map((stop) => ({
            id: stop.stopId,
            code: stop.stopCode,
            name: shortDashes(stop.stopName),
            latitude: stop.latitude,
            longitude: stop.longitude,
            kind: sameStop(originCode, originName, stop.stopCode, stop.stopName)
              ? "board"
              : sameStop(destinationCode, destinationName, stop.stopCode, stop.stopName)
                ? "alight"
                : stop.terminal
                  ? "terminal"
                  : "stop",
          })),
        )
      })
      .catch(() => {
        catalogRoutes = null
        finish(fallback)
      })
    return () => {
      cancelled = true
    }
  }, [routeCode, ride.rideId, originCode, originName, destinationCode, destinationName, ride.originLatitude, ride.originLongitude, ride.destinationLatitude, ride.destinationLongitude, t])

  // Estimated vehicle (UNI-89 Q9): from the boarding stop to the end of the route, one stage per configured number of
  // seconds. After the tap-out the icon stands at the alighting stop. It is a drawing, not a position from the vehicle.
  const open = ride.status === "OPEN" && ride.alightedAt == null
  const [sawOpen, setSawOpen] = useState(open)
  if (open && !sawOpen) setSawOpen(true)
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    if (!open) return
    const timer = window.setInterval(() => setNow(Date.now()), 500)
    return () => window.clearInterval(timer)
  }, [open])
  const secondsPerStage = resolveSecondsPerStage(process.env.NEXT_PUBLIC_JOURNEY_SECONDS_PER_STAGE)
  const vehicle = useMemo(() => {
    if (stops == null || stops.length < 2 || !(open || sawOpen)) return null
    const boardIndex = stops.findIndex((stop) => stop.kind === "board")
    const alightIndex = stops.findIndex((stop) => stop.kind === "alight")
    const reverse =
      (!open && boardIndex >= 0 && alightIndex >= 0 && alightIndex < boardIndex) ||
      (open && boardIndex === stops.length - 1)
    const ordered = reverse ? [...stops].reverse() : stops
    const startAt = ordered.findIndex((stop) => stop.kind === "board")
    const ahead = ordered.slice(startAt < 0 ? 0 : startAt)
    const alightAt = open ? -1 : ahead.findIndex((stop) => stop.kind === "alight")
    if (!open && alightAt < 0) return null
    const position = simulatedPosition(ahead, now - Date.parse(ride.boardedAt), secondsPerStage, open ? null : alightAt)
    return position ? { latitude: position.latitude, longitude: position.longitude } : null
  }, [stops, open, sawOpen, now, ride.boardedAt, secondsPerStage])

  if (stops == null) {
    return (
      <p className="m-0 rounded-xl border border-border bg-surface-muted p-4 text-sm text-text-muted">
        {t("ride.mapLoading", { fallback: "Đang tải bản đồ tuyến" })}
      </p>
    )
  }
  if (stops.length === 0) return null
  return (
    <>
      <RouteMap
        stops={stops}
        mode={ride.mode === "METRO" ? "metro" : "bus"}
        wheelZoom
        vehicle={vehicle}
        ariaLabel={t("ride.mapAria", { fallback: "Bản đồ điểm lên và điểm xuống của chuyến đi" })}
      />
      {vehicle ? (
        <p className="m-0 mt-1.5 text-xs text-text-muted">
          {t("ride.simEstimated", { fallback: "Vị trí ước tính, không phải vị trí xe thật." })}
        </p>
      ) : null}
    </>
  )
}

function RideDetail({ ride, tag, t }: { ride: RideHistory; tag: string; t: Translate }) {
  const boardedClock = formatClock(ride.boardedAt, tag)
  const boardedDay = formatDay(ride.boardedAt, tag)
  const alightedClock = ride.alightedAt ? formatClock(ride.alightedAt, tag) : null
  const alightedDay = ride.alightedAt ? formatDay(ride.alightedAt, tag) : null
  const fare = fareLabel(ride, tag)
  const distance = formatRideDistance(ride.distanceM, tag, t)
  const riding = ride.status === "OPEN" && ride.alightedAt == null
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    if (!riding) return
    const timer = window.setInterval(() => setNow(Date.now()), 1000)
    return () => window.clearInterval(timer)
  }, [riding])
  const onBoard = riding ? elapsedLabel(ride.boardedAt, now, t) : durationLabel(ride.boardedAt, ride.alightedAt, t)

  return (
    <article className={`overflow-hidden rounded-lg border border-border border-l-4 bg-surface p-4 ${MODE_ACCENT[ride.mode]}`}>
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <div className="flex flex-wrap items-center gap-2">
            <span className={`inline-flex items-center gap-1.5 rounded-full px-2 py-0.5 text-xs font-semibold ${MODE_BADGE[ride.mode]}`}>
              <span className={`h-1.5 w-1.5 rounded-full ${MODE_DOT[ride.mode]}`} aria-hidden />
              {t(`ride.mode.${ride.mode}`, { fallback: ride.mode })}
            </span>
            <span className="font-semibold text-text">{routeTitle(ride, t)}</span>
          </div>
          {ride.routeName ? <p className="m-0 mt-1 text-sm text-text-muted">{ride.routeName}</p> : null}
        </div>
        <div className="shrink-0 text-right">
          <Tag color={STATUS_COLOR[ride.status]} className="m-0">
            {t(`ride.status.${ride.status}`, { fallback: ride.status })}
          </Tag>
          <p className={`m-0 mt-1 text-lg font-bold tabular-nums ${ride.fareAmountVnd != null ? "text-primary" : "text-text-muted"}`}>
            {ride.fareAmountVnd != null ? fare : "-"}
          </p>
          <p className="m-0 text-[11px] text-text-muted">
            {ride.fareAmountVnd != null
              ? t("ride.fareRecorded", { fallback: "Cước đã ghi nhận" })
              : t("ride.farePending", { fallback: "Chưa chốt cước" })}
          </p>
        </div>
      </div>

      <div className="mt-4 rounded-lg border border-border bg-surface-muted p-3 sm:p-4">
        <ol className="m-0 list-none space-y-3 p-0">
          <li className="relative flex gap-3 pb-3">
            <span className="flex flex-col items-center" aria-hidden>
              <span className={`mt-1 h-2.5 w-2.5 shrink-0 rounded-full ${MODE_DOT[ride.mode]}`} />
              <span className="mt-1 w-px flex-1 bg-border" />
            </span>
            <div className="min-w-0 flex-1">
              <p className="m-0 text-[11px] font-semibold uppercase tracking-wide text-text-muted">
                {t("ride.boardedAt", { fallback: "Giờ lên" })}
              </p>
              <p className="m-0 mt-0.5 text-sm font-semibold text-text">
                {ride.originStopName ?? t("ride.unknownStop", { fallback: "Không rõ điểm dừng" })}
              </p>
              <p className="m-0 mt-0.5 text-xs tabular-nums text-text-muted">
                {boardedClock ?? t("ride.unknownTime", { fallback: "Không rõ giờ" })}
                {boardedDay ? ` · ${boardedDay}` : ""}
              </p>
            </div>
          </li>

          <li className="relative flex gap-3 pb-3">
            <span className="flex flex-col items-center" aria-hidden>
              <span className="mt-1 h-2.5 w-2.5 shrink-0 rounded-full bg-border" />
              <span className="mt-1 w-px flex-1 bg-border" />
            </span>
            <div className="min-w-0 flex-1">
              <p className="m-0 text-[11px] font-semibold uppercase tracking-wide text-text-muted">
                {t("ride.duration", { fallback: "Thời gian trên xe" })}
              </p>
              <p className="m-0 mt-0.5 text-sm font-semibold text-text">{onBoard}</p>
              <p className="m-0 mt-0.5 text-xs text-text-muted">{distance}</p>
            </div>
          </li>

          <li className="relative flex gap-3 pb-3">
            <span className="flex flex-col items-center" aria-hidden>
              <span
                className={`mt-1 h-2.5 w-2.5 shrink-0 rounded-full ${
                  ride.alightedAt ? MODE_DOT[ride.mode] : "border-2 border-warning bg-surface"
                }`}
              />
              <span className="mt-1 w-px flex-1 bg-border" />
            </span>
            <div className="min-w-0 flex-1">
              <p className="m-0 text-[11px] font-semibold uppercase tracking-wide text-text-muted">
                {t("ride.alightedAt", { fallback: "Giờ xuống" })}
              </p>
              <p className={`m-0 mt-0.5 text-sm font-semibold ${ride.alightedAt ? "text-text" : "text-text-muted"}`}>
                {ride.destinationStopName ??
                  (ride.alightedAt
                    ? t("ride.unknownStop", { fallback: "Không rõ điểm dừng" })
                    : t("ride.notYetAlighted", { fallback: "Chưa quẹt xuống" }))}
              </p>
              <p className="m-0 mt-0.5 text-xs tabular-nums text-text-muted">
                {alightedClock ?? "-"}
                {alightedDay ? ` · ${alightedDay}` : ""}
              </p>
              {ride.status === "EXIT_INFERRED" ? (
                <p className="m-0 mt-0.5 text-xs text-warning">
                  {t("ride.exitInferredNote", { fallback: "Không ghi nhận lượt quẹt xuống; hệ thống tự đóng chuyến." })}
                </p>
              ) : null}
            </div>
          </li>

          <li className="relative flex gap-3">
            <span className="flex flex-col items-center" aria-hidden>
              <span
                className={`mt-1 h-2.5 w-2.5 shrink-0 rounded-full ${
                  ride.status === "OPEN" ? "bg-warning" : "bg-success"
                }`}
              />
            </span>
            <div className="min-w-0 flex-1">
              <p className="m-0 text-[11px] font-semibold uppercase tracking-wide text-text-muted">
                {ride.fareAmountVnd != null
                  ? t("ride.fareRecorded", { fallback: "Cước đã ghi nhận" })
                  : t("ride.farePending", { fallback: "Chưa chốt cước" })}
              </p>
              <p className="m-0 mt-0.5 text-sm font-bold tabular-nums text-primary">
                {ride.fareAmountVnd != null ? fare : "-"}
              </p>
              <p className="m-0 mt-0.5 text-xs text-text-muted">
                {t(`ride.coverageType.${ride.coverageType}`, { fallback: ride.coverageType })}
              </p>
            </div>
          </li>
        </ol>
      </div>

      <dl className="m-0 mt-3 grid grid-cols-2 gap-2 sm:grid-cols-4">
        <Fact label={t("ride.rideId", { fallback: "Mã chuyến" })} value={`#${ride.rideId}`} />
        <Fact label={t("ride.distance", { fallback: "Quãng đường" })} value={distance} />
        <Fact
          label={t("ride.payment", { fallback: "Thanh toán" })}
          value={
            ride.paymentClass
              ? t(`ride.paymentClass.${ride.paymentClass}`, { fallback: ride.paymentClass })
              : t("ride.paymentUnknown", { fallback: "Không rõ" })
          }
        />
        <Fact
          label={t("ride.coverage", { fallback: "Nguồn cước" })}
          value={t(`ride.coverageType.${ride.coverageType}`, { fallback: ride.coverageType })}
        />
      </dl>

      <div className="mt-3">
        <RideRouteMap ride={ride} t={t} />
      </div>
    </article>
  )
}

function Fact({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-md border border-border bg-surface px-3 py-2">
      <dt className="text-[11px] text-text-muted">{label}</dt>
      <dd className="m-0 mt-0.5 text-sm font-semibold text-text">{value}</dd>
    </div>
  )
}
