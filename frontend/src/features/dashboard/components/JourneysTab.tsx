"use client"

import { useEffect, useMemo, useRef, useState } from "react"
import { Alert, Button, Empty, Skeleton, Table, Tag } from "antd"
import type { TablePaginationConfig, TableProps } from "antd"
import { useTranslation, type Translate } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { getStaffJourney, listStaffJourneys, type StaffAnalyticsQuery } from "../../../services/dashboardService"
import type { JourneyStatus, StaffJourney, StaffJourneyDetail } from "../../../types/dashboard"
import { exportJourneysTable } from "../lib/statsExport"
import type { TableExportFormat } from "../lib/tableExport"
import { formatClockTime, formatDuration, formatWhen } from "../lib/dashboardFormat"
import { formatVnd } from "../../gate/lib/formatVnd"
import { resizableColumnProps, useResizableColumnWidths } from "../lib/resizableTable"
import { TableExportModal } from "./TableExportModal"

const PAGE_SIZE = 10
const EXPORT_PAGE_SIZE = 100
const EXPORT_MAX_PAGES = 20

const STATUS_COLOR: Record<JourneyStatus, string> = { COMPLETED: "success", IN_PROGRESS: "processing", OVERDUE: "warning", INFERRED: "orange", OTHER: "default" }
const STATUS_FALLBACK: Record<JourneyStatus, string> = {
  COMPLETED: "Hoàn tất",
  IN_PROGRESS: "Đang đi",
  OVERDUE: "Quá hạn",
  INFERRED: "Tự đóng",
  OTHER: "Khác",
}

export function journeyStatusLabel(t: Translate, status: JourneyStatus): string {
  return t(`dashboard.stats.status.${status}`, { fallback: STATUS_FALLBACK[status] })
}

function errorText(err: unknown, t: Translate): string {
  return err instanceof ApiError && err.message ? err.message : t("dashboard.stats.loadError", { fallback: "Không tải được dữ liệu. Hãy thử lại." })
}

export const JOURNEY_COVERAGE_TYPES = ["STORED_VALUE", "TIME_PASS", "SINGLE_TICKET", "FREE_ENTITLEMENT", "UNPAID"] as const

export function ticketLabel(t: Translate, coverageType: string): string {
  return t(`ride.coverageType.${coverageType}`, { fallback: coverageType })
}

// The ride in a drawer: summary, timeline of taps, and tap list (UNI-89 SPECS 4.11).
function JourneyDetailBody({ detail }: { detail: StaffJourneyDetail }) {
  const { t } = useTranslation()
  const { journey } = detail
  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center gap-2">
        <Tag color={STATUS_COLOR[journey.journeyStatus]}>{journeyStatusLabel(t, journey.journeyStatus)}</Tag>
        <Tag>{ticketLabel(t, journey.coverageType)}</Tag>
        <span className="text-sm text-text-muted">#{journey.rideId}</span>
      </div>
      <section aria-label={t("dashboard.stats.ticket", { fallback: "Loại vé" })}>
        <h4 className="m-0 text-xs font-semibold uppercase tracking-wide text-text-muted">{t("dashboard.stats.ticket", { fallback: "Loại vé" })}</h4>
        <p className="m-0 mt-1 text-base font-semibold text-text">{ticketLabel(t, journey.coverageType)}</p>
        <p className="m-0 mt-0.5 text-sm text-text-muted">
          {journey.coverageType === "STORED_VALUE" && journey.mode === "METRO"
            ? t("dashboard.stats.ticketHint.STORED_VALUE_METRO", {
                fallback: "Đi Metro bằng ví: vào ga mở cổng không giữ tiền, ra ga tính và trừ đúng cước chặng.",
              })
            : t(`dashboard.stats.ticketHint.${journey.coverageType}`, {
                fallback: t("dashboard.stats.ticketHint.OTHER", { fallback: "Quyền đi ghi trên chuyến." }),
              })}
        </p>
      </section>
      <dl className="m-0 grid grid-cols-2 gap-2 text-sm">
        <div>
          <dt className="text-xs text-text-muted">{t("dashboard.stats.col.passenger", { fallback: "Hành khách" })}</dt>
          <dd className="m-0 font-medium text-text">{journey.passengerMask ?? "—"}</dd>
        </div>
        <div>
          <dt className="text-xs text-text-muted">{t("dashboard.stats.col.route", { fallback: "Tuyến" })}</dt>
          <dd className="m-0 font-medium text-text">{journey.routeCode} · {journey.routeName}</dd>
        </div>
        <div>
          <dt className="text-xs text-text-muted">{t("dashboard.stats.col.duration", { fallback: "Thời lượng" })}</dt>
          <dd className="m-0 font-medium text-text">{formatDuration(journey.durationMinutes)}</dd>
        </div>
        <div>
          <dt className="text-xs text-text-muted">{t("dashboard.stats.distance", { fallback: "Quãng đường" })}</dt>
          <dd className="m-0 font-medium text-text">{detail.distanceM == null ? "—" : `${(detail.distanceM / 1000).toLocaleString("vi-VN", { maximumFractionDigits: 3 })} km`}</dd>
        </div>
      </dl>

      <section aria-label={t("dashboard.stats.fareSection", { fallback: "Cước" })}>
        <h4 className="m-0 mb-2 text-xs font-semibold uppercase tracking-wide text-text-muted">{t("dashboard.stats.fareSection", { fallback: "Cước" })}</h4>
        <dl className="m-0 grid grid-cols-1 gap-2 text-sm sm:grid-cols-3">
          <div>
            <dt className="text-xs text-text-muted">{t("dashboard.stats.recorded", { fallback: "Cước ghi nhận" })}</dt>
            <dd className="m-0 font-semibold tabular-nums text-text">
              {journey.fareAmountVnd == null ? "—" : formatVnd(journey.fareAmountVnd)}
            </dd>
          </div>
          <div>
            <dt className="text-xs text-text-muted">{t("dashboard.stats.held", { fallback: "Đã giữ khi lên xe" })}</dt>
            <dd className="m-0 font-semibold tabular-nums text-text">
              {detail.heldAmountVnd == null ? "—" : formatVnd(detail.heldAmountVnd)}
            </dd>
          </div>
          <div>
            <dt className="text-xs text-text-muted">{t("dashboard.stats.released", { fallback: "Đã hoàn khi xuống xe" })}</dt>
            <dd className="m-0 font-semibold tabular-nums text-text">
              {detail.releasedAmountVnd == null ? "—" : formatVnd(detail.releasedAmountVnd)}
            </dd>
          </div>
        </dl>
      </section>

      <section aria-label={t("dashboard.stats.timeline", { fallback: "Dòng thời gian" })}>
        <h4 className="m-0 mb-2 text-xs font-semibold uppercase tracking-wide text-text-muted">{t("dashboard.stats.timeline", { fallback: "Dòng thời gian" })}</h4>
        <ol className="m-0 list-none space-y-3 p-0">
          <li className="flex gap-3">
            <span className="mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full bg-primary" aria-hidden />
            <div>
              <p className="m-0 text-sm font-semibold text-text">{formatClockTime(journey.boardedAt)} · {t("dashboard.stats.tapIn", { fallback: "Quẹt lên" })}</p>
              <p className="m-0 text-sm text-text">{journey.originStopName ?? "—"}</p>
            </div>
          </li>
          <li className="flex gap-3">
            <span className={`mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full ${journey.alightedAt ? "bg-primary" : "border-2 border-warning bg-surface"}`} aria-hidden />
            <div>
              <p className="m-0 text-sm font-semibold text-text">
                {journey.alightedAt ? `${formatClockTime(journey.alightedAt)} · ${t("dashboard.stats.tapOut", { fallback: "Quẹt xuống" })}` : t("dashboard.stats.noTapOut", { fallback: "Chưa có lượt quẹt xuống" })}
              </p>
              <p className="m-0 text-sm text-text">{journey.destinationStopName ?? "—"}</p>
            </div>
          </li>
        </ol>
      </section>

      <section aria-label={t("dashboard.stats.taps", { fallback: "Các lần quẹt" })}>
        <h4 className="m-0 mb-1 text-xs font-semibold uppercase tracking-wide text-text-muted">{t("dashboard.stats.taps", { fallback: "Các lần quẹt" })}</h4>
        {detail.taps.length === 0 ? (
          <p className="m-0 text-sm text-text-muted">{t("dashboard.stats.noTaps", { fallback: "Không có lần quẹt gắn với chuyến này." })}</p>
        ) : (
          <ul className="m-0 list-none space-y-1 p-0 text-sm">
            {detail.taps.map((tap) => (
              <li key={tap.tapEventId} className="flex flex-wrap justify-between gap-2">
                <span className="text-text">
                  {tap.tapType === "IN" ? t("dashboard.stats.tapIn", { fallback: "Quẹt lên" }) : t("dashboard.stats.tapOut", { fallback: "Quẹt xuống" })} · {tap.stopName ?? "—"}
                </span>
                <span className="text-text-muted">
                  {tap.deviceSerial ?? "—"} · {formatClockTime(tap.tappedAt)}
                  {tap.offline ? ` · ${t("dashboard.stats.offline", { fallback: "gửi muộn" })}` : ""}
                </span>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  )
}

/** One ride in a centered dialog. A side drawer reads as a menu; a trip record stays in the middle until the operator closes it. */
export function JourneyDrawer({ rideId, onClose }: { rideId: number | null; onClose: () => void }) {
  const { t } = useTranslation()
  const panelRef = useRef<HTMLDivElement>(null)
  const [detail, setDetail] = useState<StaffJourneyDetail | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (rideId == null) return
    let cancelled = false
    getStaffJourney(rideId)
      .then((result) => {
        if (!cancelled) {
          setDetail(result)
          setError(null)
        }
      })
      .catch((err) => {
        if (!cancelled) setError(errorText(err, t))
      })
    return () => {
      cancelled = true
    }
  }, [rideId, t])

  useEffect(() => {
    if (rideId == null) return
    const panel = panelRef.current
    if (panel && typeof panel.focus === "function") panel.focus()
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape") onClose()
    }
    document.addEventListener("keydown", onKey)
    return () => document.removeEventListener("keydown", onKey)
  }, [rideId, onClose])

  if (rideId == null) return null

  return (
    <div
      className="unipass-overlay-backdrop fixed inset-0 z-[1100] flex items-center justify-center bg-black/45 p-4"
      onMouseDown={onClose}
    >
      <div
        ref={panelRef}
        role="dialog"
        aria-modal="true"
        aria-label={t("dashboard.stats.journeyDetail", { fallback: "Chi tiết chuyến đi" })}
        tabIndex={-1}
        className="unipass-overlay-panel max-h-[min(90dvh,40rem)] w-full max-w-lg overflow-y-auto rounded-2xl bg-surface p-4 shadow-card outline-none"
        onMouseDown={(event) => event.stopPropagation()}
      >
        <div className="mb-3 flex items-center justify-between gap-3">
          <h3 className="m-0 text-base font-semibold text-text">{t("dashboard.stats.journeyDetail", { fallback: "Chi tiết chuyến đi" })}</h3>
          <Button type="text" size="small" onClick={onClose}>
            {t("common.close", { fallback: "Đóng" })}
          </Button>
        </div>
        {error ? <Alert type="error" showIcon title={error} /> : detail && detail.journey.rideId === rideId ? <JourneyDetailBody detail={detail} /> : <Skeleton active paragraph={{ rows: 8 }} />}
      </div>
    </div>
  )
}

export const JOURNEY_STATUSES = ["COMPLETED", "IN_PROGRESS", "OVERDUE", "INFERRED", "OTHER"] as const

/** The journey list: status filter on the column, detail drawer, CSV export (UNI-89 SPECS 4.11, Q24). */
export function JourneysTab({ query, initialStatus, onOpen }: { query: StaffAnalyticsQuery; initialStatus: JourneyStatus | null; onOpen: (rideId: number) => void }) {
  const { t } = useTranslation()
  const queryKey = JSON.stringify(query)
  const [status, setStatus] = useState<JourneyStatus | "ALL">(initialStatus ?? "ALL")
  const [page, setPage] = useState(0)
  const [rows, setRows] = useState<StaffJourney[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [exporting, setExporting] = useState(false)

  const resetKey = `${queryKey}|${status}`
  const [prevResetKey, setPrevResetKey] = useState(resetKey)
  if (resetKey !== prevResetKey) {
    setPrevResetKey(resetKey)
    setPage(0)
  }

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const result = await listStaffJourneys(JSON.parse(queryKey) as StaffAnalyticsQuery, status === "ALL" ? undefined : status, page, PAGE_SIZE)
        if (cancelled) return
        setRows(result.items)
        setTotal(result.totalElements)
      } catch (err) {
        if (!cancelled) setError(errorText(err, t))
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [queryKey, status, page, t])

  const exportTableData = async (format: TableExportFormat) => {
    setExporting(true)
    try {
      const parsedQuery = JSON.parse(queryKey) as StaffAnalyticsQuery
      const all: StaffJourney[] = []
      for (let next = 0; next < EXPORT_MAX_PAGES; next += 1) {
        const result = await listStaffJourneys(parsedQuery, status === "ALL" ? undefined : status, next, EXPORT_PAGE_SIZE)
        all.push(...result.items)
        if (all.length >= result.totalElements || result.items.length === 0) break
      }
      await exportJourneysTable(all, { from: parsedQuery.from, to: parsedQuery.to }, t, format)
    } catch (err) {
      setError(errorText(err, t))
    } finally {
      setExporting(false)
    }
  }

  const onTableChange: TableProps<StaffJourney>["onChange"] = (pagination: TablePaginationConfig, filters) => {
    const nextStatus = (filters.journeyStatus?.[0] as JourneyStatus | undefined) ?? "ALL"
    setStatus(nextStatus)
    setPage((pagination.current ?? 1) - 1)
  }

  const col = useResizableColumnWidths({
    passenger: 128,
    coverage: 132,
    route: 104,
    trip: 220,
    boarded: 148,
    duration: 96,
    status: 128,
    action: 80,
  })

  const columns = useMemo(
    (): TableProps<StaffJourney>["columns"] => [
      {
        title: t("dashboard.stats.col.passenger", { fallback: "Hành khách" }),
        dataIndex: "passengerMask",
        key: "passengerMask",
        render: (value: string | null) => value ?? "—",
        ...resizableColumnProps(col.widths.passenger, col.setWidth("passenger")),
      },
      {
        title: t("dashboard.stats.ticket", { fallback: "Loại vé" }),
        dataIndex: "coverageType",
        key: "coverageType",
        render: (value: string) => ticketLabel(t, value),
        ...resizableColumnProps(col.widths.coverage, col.setWidth("coverage")),
      },
      {
        title: t("dashboard.stats.col.route", { fallback: "Tuyến" }),
        dataIndex: "routeCode",
        key: "routeCode",
        ...resizableColumnProps(col.widths.route, col.setWidth("route")),
      },
      {
        title: t("dashboard.stats.col.trip", { fallback: "Lên → Xuống" }),
        key: "trip",
        render: (_, r) => `${r.originStopName ?? "—"} → ${r.destinationStopName ?? "—"}`,
        ...resizableColumnProps(col.widths.trip, col.setWidth("trip")),
      },
      {
        title: t("dashboard.stats.col.boarded", { fallback: "Giờ lên" }),
        dataIndex: "boardedAt",
        key: "boardedAt",
        render: (value: string) => formatWhen(value),
        ...resizableColumnProps(col.widths.boarded, col.setWidth("boarded")),
      },
      {
        title: t("dashboard.stats.col.duration", { fallback: "Thời lượng" }),
        dataIndex: "durationMinutes",
        key: "durationMinutes",
        render: (value: number | null) => formatDuration(value),
        ...resizableColumnProps(col.widths.duration, col.setWidth("duration")),
      },
      {
        title: t("dashboard.stats.col.status", { fallback: "Trạng thái" }),
        dataIndex: "journeyStatus",
        key: "journeyStatus",
        filteredValue: status === "ALL" ? null : [status],
        filterMultiple: false,
        filters: JOURNEY_STATUSES.map((value) => ({ text: journeyStatusLabel(t, value), value })),
        render: (value: JourneyStatus) => <Tag color={STATUS_COLOR[value]}>{journeyStatusLabel(t, value)}</Tag>,
        ...resizableColumnProps(col.widths.status, col.setWidth("status")),
      },
      {
        title: "",
        key: "action",
        width: col.widths.action,
        render: (_, r) => (
          <Button size="small" onClick={() => onOpen(r.rideId)}>
            {t("dashboard.stats.view", { fallback: "Xem" })}
          </Button>
        ),
      },
    ],
    [col, onOpen, status, t],
  )

  return (
    <div className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center justify-end gap-2">
        <span className="text-sm text-text-muted">{t("dashboard.stats.count", { count: total.toLocaleString("vi-VN"), fallback: "{{count}} kết quả" })}</span>
        {total > EXPORT_PAGE_SIZE * EXPORT_MAX_PAGES ? (
          <span className="text-xs text-text-muted">{t("dashboard.stats.exportCap", { count: (EXPORT_PAGE_SIZE * EXPORT_MAX_PAGES).toLocaleString("vi-VN"), fallback: "CSV lấy tối đa {{count}} dòng mới nhất" })}</span>
        ) : null}
        <TableExportModal size="small" disabled={total === 0} loading={exporting} onExport={exportTableData} />
      </div>
      {error ? <Alert type="error" showIcon title={error} /> : null}
      <Table<StaffJourney>
        size="small"
        rowKey="rideId"
        loading={loading}
        dataSource={rows}
        columns={columns}
        scroll={{ x: col.scrollX }}
        locale={{ emptyText: <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} /> }}
        pagination={{ current: page + 1, pageSize: PAGE_SIZE, total, showSizeChanger: false }}
        onChange={onTableChange}
        {...col.tableLayout}
      />
    </div>
  )
}
