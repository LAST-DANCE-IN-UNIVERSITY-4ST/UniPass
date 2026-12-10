"use client"

import { useCallback, useEffect, useMemo, useState } from "react"
import { Alert, Empty, Table, Tag } from "antd"
import type { TablePaginationConfig, TableProps } from "antd/es/table"
import type { FilterValue, SorterResult, TableCurrentDataSource } from "antd/es/table/interface"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import {
  getStaffJourneyRouteFilterOptions,
  listStaffJourneys,
  type StaffAnalyticsQuery,
} from "../../../services/dashboardService"
import type { JourneyStatus, StaffJourney } from "../../../types/dashboard"
import { formatDuration, formatWhen } from "../lib/dashboardFormat"
import { exportJourneysTable } from "../lib/statsExport"
import type { TableExportFormat } from "../lib/tableExport"
import { resizableColumnProps, useResizableColumnWidths } from "../lib/resizableTable"
import { JOURNEY_COVERAGE_TYPES, JOURNEY_STATUSES, journeyStatusLabel, ticketLabel } from "./JourneysTab"
import { DashboardModal } from "../lib/dashboardOverlayModal"
import { TableExportModal } from "./TableExportModal"

const PAGE_SIZE_DEFAULT = 10
const PAGE_SIZE_OPTIONS = [10, 20, 50] as const
const EXPORT_PAGE_SIZE = 100
const EXPORT_MAX_PAGES = 20
/** Space for modal chrome, meta lines, table header and pagination — tbody gets the rest. */
const TABLE_SCROLL_VIEWPORT_RESERVE_PX = 300
const TABLE_SCROLL_Y_MIN = 220
const TABLE_SCROLL_Y_MAX = 480

const STATUS_COLOR: Record<StaffJourney["journeyStatus"], string> = {
  COMPLETED: "success",
  IN_PROGRESS: "processing",
  OVERDUE: "warning",
  INFERRED: "orange",
  OTHER: "default",
}

/** Ant Design still runs column filters on `dataSource` unless `onFilter` always passes. */
const SERVER_SIDE_FILTER = () => true

function toStringList(values: FilterValue | null | undefined): string[] | null {
  if (!values || values.length === 0) return null
  return values.map((v) => String(v))
}

type Props = {
  open: boolean
  title: string
  subtitle?: string | null
  query: StaffAnalyticsQuery
  passengerGroup?: string
  selectedRideId?: number | null
  routeFilterLocked?: boolean
  onClose: () => void
  onOpenRide: (rideId: number) => void
}

/** Level-2 drill-down: paged journeys for a summary row (passenger group or route). */
export function JourneyDrillModal({
  open,
  title,
  subtitle,
  query,
  passengerGroup,
  selectedRideId,
  routeFilterLocked = false,
  onClose,
  onOpenRide,
}: Props) {
  const { t } = useTranslation()

  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(PAGE_SIZE_DEFAULT)
  const [status, setStatus] = useState<JourneyStatus | "ALL">("ALL")
  const [routeCodes, setRouteCodes] = useState<string[] | null>(null)
  const [coverageTypes, setCoverageTypes] = useState<string[] | null>(null)
  const [routeOptions, setRouteOptions] = useState<string[] | null>(null)

  const [rows, setRows] = useState<StaffJourney[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [exporting, setExporting] = useState(false)
  const [tableScrollY, setTableScrollY] = useState(360)

  useEffect(() => {
    if (!open) return
    const updateScrollY = () => {
      const next = window.innerHeight - TABLE_SCROLL_VIEWPORT_RESERVE_PX
      setTableScrollY(Math.max(TABLE_SCROLL_Y_MIN, Math.min(TABLE_SCROLL_Y_MAX, next)))
    }
    updateScrollY()
    window.addEventListener("resize", updateScrollY)
    return () => window.removeEventListener("resize", updateScrollY)
  }, [open])

  const scopeQuery = useMemo((): StaffAnalyticsQuery => {
    const scoped = { ...query }
    delete scoped.passengerGroup
    return scoped
  }, [query])

  const drillScopeKey = useMemo(
    () =>
      JSON.stringify({
        from: scopeQuery.from,
        to: scopeQuery.to,
        mode: scopeQuery.mode,
        routeIds: scopeQuery.routeIds,
        stopId: scopeQuery.stopId,
        passengerGroup: passengerGroup ?? null,
      }),
    [passengerGroup, scopeQuery.from, scopeQuery.mode, scopeQuery.routeIds, scopeQuery.stopId, scopeQuery.to],
  )

  const fetchKey = useMemo(
    () =>
      JSON.stringify({
        scope: scopeQuery,
        passengerGroup: passengerGroup ?? null,
        status,
        routeCodes,
        coverageTypes,
        page,
        pageSize,
      }),
    [coverageTypes, page, pageSize, passengerGroup, routeCodes, scopeQuery, status],
  )

  useEffect(() => {
    if (!open) return
    setPage(0)
    setPageSize(PAGE_SIZE_DEFAULT)
    setStatus("ALL")
    setRouteCodes(null)
    setCoverageTypes(null)
    setRouteOptions(null)
  }, [open, drillScopeKey])

  useEffect(() => {
    if (!open || routeFilterLocked) return
    let cancelled = false
    getStaffJourneyRouteFilterOptions(scopeQuery, passengerGroup)
      .then((codes) => {
        if (!cancelled) setRouteOptions(codes)
      })
      .catch(() => {
        if (!cancelled) setRouteOptions([])
      })
    return () => {
      cancelled = true
    }
  }, [open, passengerGroup, routeFilterLocked, scopeQuery])

  useEffect(() => {
    if (!open) return
    let cancelled = false
    setLoading(true)
    setError(null)
    listStaffJourneys(
      scopeQuery,
      status === "ALL" ? undefined : status,
      page,
      pageSize,
      {
        passengerGroup,
        routeCodes: routeCodes ?? undefined,
        coverageTypes: coverageTypes ?? undefined,
      },
    )
      .then((result) => {
        if (cancelled) return
        setRows(result.items)
        setTotal(result.totalElements)
      })
      .catch((err) => {
        if (cancelled) return
        setError(err instanceof ApiError && err.message ? err.message : t("dashboard.stats.loadError", { fallback: "Không tải được dữ liệu. Hãy thử lại." }))
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [fetchKey, open, page, pageSize, passengerGroup, routeCodes, scopeQuery, status, coverageTypes, t])

  const onTableChange: TableProps<StaffJourney>["onChange"] = useCallback(
    (
      pagination: TablePaginationConfig,
      filters: Record<string, FilterValue | null>,
      _sorter: SorterResult<StaffJourney> | SorterResult<StaffJourney>[],
      extra: TableCurrentDataSource<StaffJourney>,
    ) => {
      const action = extra?.action
      if (action === "filter") {
        const nextStatus = (filters.journeyStatus?.[0] as JourneyStatus | undefined) ?? "ALL"
        setStatus(nextStatus)
        setRouteCodes(toStringList(filters.routeCode))
        setCoverageTypes(toStringList(filters.coverageType))
        setPage(0)
      } else if (action === "paginate") {
        setPage((pagination.current ?? 1) - 1)
        setPageSize(pagination.pageSize ?? PAGE_SIZE_DEFAULT)
      } else {
        const nextStatus = (filters.journeyStatus?.[0] as JourneyStatus | undefined) ?? "ALL"
        setStatus(nextStatus)
        setRouteCodes(toStringList(filters.routeCode))
        setCoverageTypes(toStringList(filters.coverageType))
        setPage((pagination.current ?? 1) - 1)
        setPageSize(pagination.pageSize ?? PAGE_SIZE_DEFAULT)
      }
    },
    [],
  )

  const filterSearchPlaceholder = t("dashboard.stats.filterSearch", { fallback: "Tìm trong danh sách" })

  const exportTableData = useCallback(
    async (format: TableExportFormat) => {
      setExporting(true)
      setError(null)
      try {
        const statusParam = status === "ALL" ? undefined : status
        const listOptions = {
          passengerGroup,
          routeCodes: routeCodes ?? undefined,
          coverageTypes: coverageTypes ?? undefined,
        }
        const all: StaffJourney[] = []
        for (let next = 0; next < EXPORT_MAX_PAGES; next += 1) {
          const result = await listStaffJourneys(scopeQuery, statusParam, next, EXPORT_PAGE_SIZE, listOptions)
          all.push(...result.items)
          if (all.length >= result.totalElements || result.items.length === 0) break
        }
        await exportJourneysTable(all, { from: scopeQuery.from, to: scopeQuery.to }, t, format)
      } catch (err) {
        setError(err instanceof ApiError && err.message ? err.message : t("dashboard.stats.loadError", { fallback: "Không tải được dữ liệu. Hãy thử lại." }))
      } finally {
        setExporting(false)
      }
    },
    [coverageTypes, passengerGroup, routeCodes, scopeQuery, status, t],
  )

  const col = useResizableColumnWidths({
    ordinal: 56,
    passenger: 128,
    coverage: 140,
    route: 100,
    trip: 200,
    boarded: 148,
    duration: 96,
    status: 120,
  })

  const columns = useMemo(
    (): TableProps<StaffJourney>["columns"] => [
      {
        title: t("dashboard.stats.col.ordinal", { fallback: "TT" }),
        key: "ordinal",
        width: col.widths.ordinal,
        render: (_, __, index) => (page * pageSize + index + 1).toLocaleString("vi-VN"),
      },
      {
        title: t("dashboard.stats.col.passenger", { fallback: "Hành khách" }),
        dataIndex: "passengerMask",
        key: "passengerMask",
        render: (v: string | null) => v ?? "—",
        ...resizableColumnProps(col.widths.passenger, col.setWidth("passenger")),
      },
      {
        title: t("dashboard.stats.ticket", { fallback: "Loại vé" }),
        dataIndex: "coverageType",
        key: "coverageType",
        filteredValue: coverageTypes,
        filters: JOURNEY_COVERAGE_TYPES.map((value) => ({
          text: ticketLabel(t, value),
          value,
        })),
        filterMultiple: true,
        filterSearch: true,
        onFilter: SERVER_SIDE_FILTER,
        render: (value: string) => ticketLabel(t, value),
        ...resizableColumnProps(col.widths.coverage, col.setWidth("coverage")),
      },
      {
        title: t("dashboard.stats.col.route", { fallback: "Tuyến" }),
        dataIndex: "routeCode",
        key: "routeCode",
        filteredValue: routeFilterLocked ? null : routeCodes,
        ...(routeFilterLocked || routeOptions == null
          ? {}
          : {
              filters: routeOptions.map((code) => ({ text: code, value: code })),
              filterMultiple: true,
              filterSearch: true,
              onFilter: SERVER_SIDE_FILTER,
            }),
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
        render: (v: string) => formatWhen(v),
        ...resizableColumnProps(col.widths.boarded, col.setWidth("boarded")),
      },
      {
        title: t("dashboard.stats.col.duration", { fallback: "Thời lượng" }),
        dataIndex: "durationMinutes",
        key: "durationMinutes",
        render: (v: number | null) => formatDuration(v),
        ...resizableColumnProps(col.widths.duration, col.setWidth("duration")),
      },
      {
        title: t("dashboard.stats.col.status", { fallback: "Trạng thái" }),
        dataIndex: "journeyStatus",
        key: "journeyStatus",
        filteredValue: status === "ALL" ? null : [status],
        filterMultiple: false,
        filters: JOURNEY_STATUSES.map((value) => ({ text: journeyStatusLabel(t, value), value })),
        onFilter: SERVER_SIDE_FILTER,
        render: (value: StaffJourney["journeyStatus"]) => (
          <Tag color={STATUS_COLOR[value]}>{journeyStatusLabel(t, value)}</Tag>
        ),
        ...resizableColumnProps(col.widths.status, col.setWidth("status")),
      },
    ],
    [
      col,
      coverageTypes,
      page,
      pageSize,
      routeCodes,
      routeFilterLocked,
      routeOptions,
      status,
      t,
    ],
  )

  return (
    <DashboardModal
      open={open}
      title={title}
      width={880}
      footer={null}
      zIndex={1000}
      styles={{ body: { maxHeight: "calc(100vh - 6rem)", overflow: "hidden" } }}
      onCancel={onClose}
    >
      {subtitle ? <p className="m-0 mb-3 text-sm text-text-muted">{subtitle}</p> : null}
      {error ? <Alert type="error" showIcon title={error} className="mb-3" /> : null}
      <div className="mb-2 flex flex-wrap items-center justify-end gap-2">
        <span className="text-sm text-text-muted">
          {t("dashboard.stats.count", { count: total.toLocaleString("vi-VN"), fallback: "{{count}} kết quả" })}
        </span>
        {total > EXPORT_PAGE_SIZE * EXPORT_MAX_PAGES ? (
          <span className="text-xs text-text-muted">
            {t("dashboard.stats.exportCap", {
              count: (EXPORT_PAGE_SIZE * EXPORT_MAX_PAGES).toLocaleString("vi-VN"),
              fallback: "CSV lấy tối đa {{count}} dòng mới nhất",
            })}
          </span>
        ) : null}
        <TableExportModal size="small" disabled={total === 0} loading={exporting} onExport={exportTableData} />
      </div>
      <Table<StaffJourney>
        size="small"
        rowKey="rideId"
        loading={loading}
        dataSource={rows}
        columns={columns}
        scroll={{ x: col.scrollX, y: tableScrollY }}
        {...col.tableLayout}
        pagination={{
          current: page + 1,
          pageSize,
          total,
          showSizeChanger: true,
          pageSizeOptions: [...PAGE_SIZE_OPTIONS],
        }}
        onChange={onTableChange}
        locale={{
          emptyText: <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />,
          filterSearchPlaceholder,
        }}
        rowClassName={(record) => (record.rideId === selectedRideId ? "bg-primary-soft" : "")}
        onRow={(record) => ({
          onClick: () => onOpenRide(record.rideId),
          className: "cursor-pointer",
        })}
      />
    </DashboardModal>
  )
}