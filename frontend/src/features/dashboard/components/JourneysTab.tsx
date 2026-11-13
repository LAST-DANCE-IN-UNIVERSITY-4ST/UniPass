"use client"

import { useEffect, useState } from "react"
import { Alert, Button, Drawer, Empty, Segmented, Skeleton, Table, Tag } from "antd"
import { DownloadOutlined } from "@ant-design/icons"
import { useTranslation, type Translate } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { getStaffJourney, listStaffJourneys, type StaffAnalyticsQuery } from "../../../services/dashboardService"
import { formatVnd } from "../../gate/lib/formatVnd"
import type { JourneyStatus, StaffJourney, StaffJourneyDetail } from "../../../types/dashboard"
import { downloadCsv, toCsv } from "../lib/csv"
import { formatClockTime, formatDuration, formatWhen } from "../lib/dashboardFormat"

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

// The ride in a drawer: the summary, the timeline of its taps, and the fare in three numbers (UNI-89 SPECS 4.11).
function JourneyDetailBody({ detail }: { detail: StaffJourneyDetail }) {
  const { t } = useTranslation()
  const { journey } = detail
  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center gap-2">
        <Tag color={STATUS_COLOR[journey.journeyStatus]}>{journeyStatusLabel(t, journey.journeyStatus)}</Tag>
        <span className="text-sm text-text-muted">#{journey.rideId}</span>
      </div>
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

      <section aria-label={t("dashboard.stats.fareSection", { fallback: "Cước" })}>
        <h4 className="m-0 mb-1 text-xs font-semibold uppercase tracking-wide text-text-muted">{t("dashboard.stats.fareSection", { fallback: "Cước" })}</h4>
        <dl className="m-0 text-sm">
          {[
            [t("dashboard.stats.held", { fallback: "Đã giữ khi lên xe" }), detail.heldAmountVnd],
            [t("dashboard.stats.released", { fallback: "Đã hoàn khi xuống xe" }), detail.releasedAmountVnd],
            [t("dashboard.stats.recorded", { fallback: "Cước ghi nhận" }), journey.fareAmountVnd],
          ].map(([label, value]) => (
            <div key={String(label)} className="flex justify-between gap-3 py-1.5" style={{ borderBottom: "1px solid var(--color-border)" }}>
              <dt className="text-text-muted">{label}</dt>
              <dd className="m-0 font-semibold tabular-nums text-text">{typeof value === "number" ? formatVnd(value) : "—"}</dd>
            </div>
          ))}
        </dl>
        <p className="m-0 mt-1 text-xs text-text-muted">{t(`ride.coverageType.${journey.coverageType}`, { fallback: journey.coverageType })}</p>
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

/** One ride in a drawer, loaded when opened. */
export function JourneyDrawer({ rideId, onClose }: { rideId: number | null; onClose: () => void }) {
  const { t } = useTranslation()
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

  return (
    <Drawer open={rideId != null} onClose={onClose} size={420} destroyOnHidden title={t("dashboard.stats.journeyDetail", { fallback: "Chi tiết chuyến đi" })}>
      {error ? <Alert type="error" showIcon title={error} /> : detail && detail.journey.rideId === rideId ? <JourneyDetailBody detail={detail} /> : <Skeleton active paragraph={{ rows: 8 }} />}
    </Drawer>
  )
}

/** The journey list: a status filter, a table with a detail drawer, and CSV export of the whole filter (UNI-89 SPECS 4.11, Q24). */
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

  const exportCsv = async () => {
    setExporting(true)
    try {
      const all: StaffJourney[] = []
      for (let next = 0; next < EXPORT_MAX_PAGES; next += 1) {
        const result = await listStaffJourneys(JSON.parse(queryKey) as StaffAnalyticsQuery, status === "ALL" ? undefined : status, next, EXPORT_PAGE_SIZE)
        all.push(...result.items)
        if (all.length >= result.totalElements || result.items.length === 0) break
      }
      downloadCsv(
        "unipass-journeys.csv",
        toCsv(
          ["rideId", "businessDate", "passenger", "mode", "route", "origin", "destination", "boardedAt", "alightedAt", "durationMinutes", "fareVnd", "coverage", "status"],
          all.map((r) => [r.rideId, r.businessDate, r.passengerMask, r.mode, r.routeCode, r.originStopName, r.destinationStopName, r.boardedAt, r.alightedAt, r.durationMinutes, r.fareAmountVnd, r.coverageType, r.journeyStatus]),
        ),
      )
    } catch (err) {
      setError(errorText(err, t))
    } finally {
      setExporting(false)
    }
  }

  return (
    <div className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <Segmented
          value={status}
          onChange={(next) => setStatus(next as JourneyStatus | "ALL")}
          options={[
            { value: "ALL", label: t("dashboard.stats.status.ALL", { fallback: "Tất cả" }) },
            ...(["COMPLETED", "IN_PROGRESS", "OVERDUE", "INFERRED", "OTHER"] as const).map((value) => ({ value, label: journeyStatusLabel(t, value) })),
          ]}
        />
        <div className="flex items-center gap-2">
          <span className="text-sm text-text-muted">{t("dashboard.stats.count", { count: total.toLocaleString("vi-VN"), fallback: "{{count}} kết quả" })}</span>
          {total > EXPORT_PAGE_SIZE * EXPORT_MAX_PAGES ? (
            <span className="text-xs text-text-muted">{t("dashboard.stats.exportCap", { count: (EXPORT_PAGE_SIZE * EXPORT_MAX_PAGES).toLocaleString("vi-VN"), fallback: "CSV lấy tối đa {{count}} dòng mới nhất" })}</span>
          ) : null}
          <Button size="small" icon={<DownloadOutlined aria-hidden />} loading={exporting} disabled={total === 0} onClick={() => void exportCsv()}>
            {t("dashboard.stats.exportCsv", { fallback: "Xuất CSV" })}
          </Button>
        </div>
      </div>
      {error ? <Alert type="error" showIcon title={error} /> : null}
      <Table<StaffJourney>
        size="small"
        rowKey="rideId"
        loading={loading}
        dataSource={rows}
        scroll={{ x: true }}
        locale={{ emptyText: <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} /> }}
        pagination={{ current: page + 1, pageSize: PAGE_SIZE, total, showSizeChanger: false, onChange: (next) => setPage(next - 1) }}
        columns={[
          { title: t("dashboard.stats.col.passenger", { fallback: "Hành khách" }), dataIndex: "passengerMask", render: (value: string | null) => value ?? "—" },
          { title: t("dashboard.stats.col.route", { fallback: "Tuyến" }), dataIndex: "routeCode" },
          {
            title: t("dashboard.stats.col.trip", { fallback: "Lên → Xuống" }),
            render: (_, r) => `${r.originStopName ?? "—"} → ${r.destinationStopName ?? "—"}`,
          },
          { title: t("dashboard.stats.col.boarded", { fallback: "Giờ lên" }), dataIndex: "boardedAt", render: (value: string) => formatWhen(value) },
          { title: t("dashboard.stats.col.duration", { fallback: "Thời lượng" }), dataIndex: "durationMinutes", render: (value: number | null) => formatDuration(value) },
          { title: t("dashboard.stats.col.fare", { fallback: "Cước" }), dataIndex: "fareAmountVnd", align: "right", render: (value: number | null) => (value == null ? "—" : formatVnd(value)) },
          {
            title: t("dashboard.stats.col.status", { fallback: "Trạng thái" }),
            dataIndex: "journeyStatus",
            render: (value: JourneyStatus) => <Tag color={STATUS_COLOR[value]}>{journeyStatusLabel(t, value)}</Tag>,
          },
          {
            title: "",
            render: (_, r) => (
              <Button size="small" onClick={() => onOpen(r.rideId)}>
                {t("dashboard.stats.view", { fallback: "Xem" })}
              </Button>
            ),
          },
        ]}
      />
    </div>
  )
}
