"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Button, Empty, Modal, Pagination, Skeleton, Tag } from "antd"
import { ArrowRightOutlined } from "@ant-design/icons"
import { FormPanel, FormPanelTitle } from "../../../components/layout/FormPanel"
import { useTranslation, type Translate } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { RideHistoryFilters } from "./RideHistoryFilters"
import { EMPTY_RIDE_FILTER, hasRideFilter, toRideQuery, type RideFilterState, type RideQuery } from "../lib/rideFilter"
import { listMyRides } from "../../../services/rideService"
import type { RideHistory } from "../../../types/ride"
import { RouteMap, type RouteMapStop } from "../../gate/components/RouteMap"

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
  const code = ride.routeCode ?? "—"
  if (ride.mode === "METRO") return t("ride.metroLine", { code, fallback: "Tuyến metro {{code}}" })
  if (ride.mode === "BRT") return t("ride.brtRoute", { code, fallback: "Tuyến BRT {{code}}" })
  return t("ride.busRoute", { code, fallback: "Tuyến xe buýt {{code}}" })
}

function distanceLabel(metres: number | null, tag: string, t: Translate): string {
  if (metres == null) return t("ride.distanceUnknown", { fallback: "Chưa có" })
  const km = (metres / 1000).toLocaleString(tag, { maximumFractionDigits: 3 })
  const metresLabel = metres.toLocaleString(tag)
  return t("ride.distanceValue", { km, metres: metresLabel, fallback: "{{km}} km · {{metres}} m" })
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
export function RideHistoryList() {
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
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const result = await listMyRides(page, PAGE_SIZE, JSON.parse(queryKey) as RideQuery)
        if (cancelled) return
        setItems(result.items)
        setTotal(result.totalElements)
      } catch (err) {
        if (cancelled) return
        setError(err instanceof ApiError && err.message ? err.message : t("ride.loadError", { fallback: "Không tải được lịch sử chuyến đi" }))
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [page, queryKey, t])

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
      <RideDetailModal ride={selected} tag={tag} t={t} onClose={() => setSelected(null)} />
    </FormPanel>
  )
}

function fareLabel(ride: RideHistory, tag: string): string | null {
  if (ride.fareAmountVnd == null) return null
  return `${ride.fareAmountVnd.toLocaleString(tag)}đ`
}

function formatListWhen(iso: string, tag: string): string {
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return "—"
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
          {fare ?? "—"}
        </p>
        <Button size="small" onClick={onOpen}>
          {t("ride.viewDetail", { fallback: "Xem chi tiết" })}
        </Button>
      </div>
    </li>
  )
}

function RideDetailModal({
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
      destroyOnHidden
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

function RideDetail({ ride, tag, t }: { ride: RideHistory; tag: string; t: Translate }) {
  const boardedClock = formatClock(ride.boardedAt, tag)
  const boardedDay = formatDay(ride.boardedAt, tag)
  const alightedClock = ride.alightedAt ? formatClock(ride.alightedAt, tag) : null
  const alightedDay = ride.alightedAt ? formatDay(ride.alightedAt, tag) : null
  const fare = fareLabel(ride, tag)
  const onBoard = durationLabel(ride.boardedAt, ride.alightedAt, t)
  const mapStops = rideMapStops(ride, t)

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
            {ride.fareAmountVnd != null ? fare : "—"}
          </p>
          <p className="m-0 text-[11px] text-text-muted">
            {ride.fareAmountVnd != null
              ? t("ride.fareRecorded", { fallback: "Cước đã ghi nhận" })
              : t("ride.farePending", { fallback: "Chưa chốt cước" })}
          </p>
        </div>
      </div>

      <div className="mt-4 grid grid-cols-1 items-stretch gap-3 rounded-lg border border-border bg-surface-muted p-3 sm:grid-cols-[minmax(0,1fr)_9.5rem_minmax(0,1fr)] sm:p-4">
        <JourneyPoint
          label={t("ride.boardedAt", { fallback: "Giờ lên" })}
          clock={boardedClock ?? t("ride.unknownTime", { fallback: "Không rõ giờ" })}
          day={boardedDay}
          stop={ride.originStopName ?? t("ride.unknownStop", { fallback: "Không rõ điểm dừng" })}
          dotClass={MODE_DOT[ride.mode]}
        />
        <div className="flex flex-col items-center justify-center border-y border-dashed border-border py-2 text-center sm:border-x sm:border-y-0 sm:px-3 sm:py-0">
          <p className="m-0 text-[11px] font-semibold uppercase tracking-wide text-text-muted">
            {t("ride.duration", { fallback: "Thời gian trên xe" })}
          </p>
          <p className="m-0 mt-1 text-sm font-semibold text-text">{onBoard}</p>
        </div>
        <JourneyPoint
          label={t("ride.alightedAt", { fallback: "Giờ xuống" })}
          clock={alightedClock ?? "—"}
          day={alightedDay}
          stop={
            ride.destinationStopName ??
            (ride.alightedAt
              ? t("ride.unknownStop", { fallback: "Không rõ điểm dừng" })
              : t("ride.notYetAlighted", { fallback: "Chưa quẹt xuống" }))
          }
          dotClass={ride.alightedAt ? MODE_DOT[ride.mode] : "border-2 border-warning bg-surface"}
          muted={!ride.alightedAt}
          align="end"
        />
      </div>

      <dl className="m-0 mt-3 grid grid-cols-2 gap-2 sm:grid-cols-4">
        <Fact label={t("ride.rideId", { fallback: "Mã chuyến" })} value={`#${ride.rideId}`} />
        <Fact label={t("ride.distance", { fallback: "Quãng đường" })} value={distanceLabel(ride.distanceM, tag, t)} />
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

      {mapStops.length > 0 ? (
        <div className="mt-3">
          <RouteMap
            stops={mapStops}
            mode={ride.mode === "METRO" ? "metro" : "bus"}
            drawLine={false}
            ariaLabel={t("ride.mapAria", { fallback: "Bản đồ điểm lên và điểm xuống của chuyến đi" })}
          />
        </div>
      ) : null}
    </article>
  )
}

function JourneyPoint({
  label,
  clock,
  day,
  stop,
  dotClass,
  muted = false,
  align = "start",
}: {
  label: string
  clock: string
  day: string | null
  stop: string
  dotClass: string
  muted?: boolean
  align?: "start" | "end"
}) {
  const alignClass = align === "end" ? "sm:items-end sm:text-right" : "sm:items-start sm:text-left"
  return (
    <div className={`flex min-w-0 flex-col ${alignClass}`}>
      <p className="m-0 inline-flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wide text-text-muted">
        <span className={`h-2 w-2 shrink-0 rounded-full ${dotClass}`} aria-hidden />
        {label}
      </p>
      <p className={`m-0 mt-1 text-xl font-bold tabular-nums leading-tight ${muted ? "text-text-muted" : "text-text"}`}>{clock}</p>
      {day ? <p className="m-0 text-xs capitalize text-text-muted">{day}</p> : null}
      <p className={`m-0 mt-1 text-sm font-medium ${muted ? "text-text-muted" : "text-text"}`}>{stop}</p>
    </div>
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
