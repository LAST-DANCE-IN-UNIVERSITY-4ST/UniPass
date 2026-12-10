"use client"

import { useCallback, useEffect, useMemo, useState } from "react"
import { Alert, Empty, Skeleton, Table, Tag } from "antd"
import type { ColumnsType, TablePaginationConfig, TableProps } from "antd/es/table"
import type { FilterValue, SorterResult } from "antd/es/table/interface"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import {
  fetchAllStaffRoutes,
  getStaffRouteFilterOptions,
  getTopBusiestStops,
  listStaffRoutes,
  type StaffAnalyticsQuery,
  type StaffRouteSortField,
  type StaffRouteTableParams,
} from "../../../services/dashboardService"
import type { StaffRouteShare, StaffStopCount } from "../../../types/dashboard"
import type { DashboardFilter } from "../lib/dashboardFilter"
import { formatBusinessDate } from "../lib/dashboardFormat"
import { exportRoutesTable } from "../lib/statsExport"
import type { TableExportFormat } from "../lib/tableExport"
import { TableExportModal } from "./TableExportModal"
import { StatsPanel } from "./StatsPanel"
import { StopBarChart } from "./StopBarChart"
import { StopTapModal } from "./StopTapModal"
import { JourneyDrillModal } from "./JourneyDrillModal"
import { ResizableHeaderCell, resizableColumnProps } from "../lib/resizableTable"

const PAGE_SIZE_DEFAULT = 10
const TOP_STOPS_LIMIT = 10

const DEFAULT_TABLE: StaffRouteTableParams = { sortBy: "rides", sortDir: "desc" }

type RouteColKey = "businessDate" | "modeCode" | "routeCode" | "routeName" | "rides"

const DEFAULT_ROUTE_COL_WIDTHS: Record<RouteColKey, number> = {
  businessDate: 128,
  modeCode: 120,
  routeCode: 112,
  routeName: 200,
  rides: 120,
}

const COLUMN_TO_SORT: Record<string, StaffRouteSortField> = {
  modeCode: "modeCode",
  routeCode: "routeCode",
  routeName: "routeName",
  rides: "rides",
}

function toFilterOptions(values: string[], format?: (value: string) => string): { text: string; value: string }[] {
  return values.map((value) => ({ text: format ? format(value) : value, value }))
}

function columnFilterProps(values: string[], format?: (value: string) => string) {
  return {
    filters: toFilterOptions(values, format),
    filterMultiple: true as const,
    filterSearch: true as const,
  }
}

type RouteDrillState = {
  routeId: number
  routeCode: string
  routeName: string
  modeCode: string
  rides: number
} | null

type Props = {
  query: StaffAnalyticsQuery
  filter: DashboardFilter
  selectedRideId?: number | null
  onOpenRide: (rideId: number) => void
  onCloseDrill?: () => void
}

/** Routes table and top stops: server paging, filters, sort; stop detail in a modal. */
export function RoutesStopsTab({ query, filter, selectedRideId, onOpenRide, onCloseDrill }: Props) {
  const { t } = useTranslation()
  const queryKey = JSON.stringify(query)
  const parsedQuery = useMemo(() => JSON.parse(queryKey) as StaffAnalyticsQuery, [queryKey])

  const [tableParams, setTableParams] = useState<StaffRouteTableParams>(DEFAULT_TABLE)
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(PAGE_SIZE_DEFAULT)
  const [total, setTotal] = useState(0)
  const [routes, setRoutes] = useState<StaffRouteShare[] | null>(null)
  const [filterOptions, setFilterOptions] = useState<{
    modeCodes: string[]
    routeCodes: string[]
    routeNames: string[]
    businessDates: string[]
  } | null>(null)
  const [topStops, setTopStops] = useState<StaffStopCount[] | null>(null)
  const [loadingRoutes, setLoadingRoutes] = useState(false)
  const [loadingStops, setLoadingStops] = useState(false)
  const [exporting, setExporting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [selectedStop, setSelectedStop] = useState<StaffStopCount | null>(null)
  const [modalOpen, setModalOpen] = useState(false)
  const [routeDrill, setRouteDrill] = useState<RouteDrillState>(null)
  const [colWidths, setColWidths] = useState(DEFAULT_ROUTE_COL_WIDTHS)

  const tableKey = JSON.stringify(tableParams)
  const setColWidth = (key: RouteColKey) => (next: number) => setColWidths((prev) => ({ ...prev, [key]: next }))
  const tableScrollX = useMemo(() => Object.values(colWidths).reduce((sum, w) => sum + w, 0), [colWidths])

  useEffect(() => {
    setTableParams(DEFAULT_TABLE)
    setPage(0)
  }, [queryKey])

  useEffect(() => {
    let cancelled = false
    setFilterOptions(null)
    getStaffRouteFilterOptions(parsedQuery)
      .then((options) => {
        if (!cancelled) setFilterOptions(options)
      })
      .catch(() => {
        if (!cancelled) setFilterOptions({ modeCodes: [], routeCodes: [], routeNames: [], businessDates: [] })
      })
    return () => {
      cancelled = true
    }
  }, [parsedQuery, queryKey])

  useEffect(() => {
    let cancelled = false
    setLoadingRoutes(true)
    listStaffRoutes(parsedQuery, JSON.parse(tableKey) as StaffRouteTableParams, page, pageSize)
      .then((result) => {
        if (!cancelled) {
          setRoutes(result.items ?? [])
          setTotal(result.totalElements ?? result.items?.length ?? 0)
          setError(null)
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setRoutes(null)
          setError(err instanceof ApiError && err.message ? err.message : t("dashboard.stats.loadError", { fallback: "Không tải được dữ liệu. Hãy thử lại." }))
        }
      })
      .finally(() => {
        if (!cancelled) setLoadingRoutes(false)
      })
    return () => {
      cancelled = true
    }
  }, [page, pageSize, parsedQuery, queryKey, t, tableKey])

  useEffect(() => {
    let cancelled = false
    setLoadingStops(true)
    setTopStops(null)
    getTopBusiestStops(parsedQuery, TOP_STOPS_LIMIT)
      .then((rows) => {
        if (!cancelled) setTopStops(rows)
      })
      .catch(() => {
        if (!cancelled) setTopStops([])
      })
      .finally(() => {
        if (!cancelled) setLoadingStops(false)
      })
    return () => {
      cancelled = true
    }
  }, [parsedQuery, queryKey])

  const sortActive = tableParams.sortBy != null && tableParams.sortDir != null
  const sortColumn = tableParams.sortBy ?? "rides"
  const sortOrder: "ascend" | "descend" = tableParams.sortDir === "asc" ? "ascend" : "descend"
  const filterSearchPlaceholder = t("dashboard.stats.filterSearch", { fallback: "Tìm trong danh sách" })

  const businessDateColumn = useMemo(() => {
    const selected = tableParams.businessDates
    if (!selected?.length) {
      return {
        text: t("dashboard.stats.routesDateAll", { fallback: "Cả kỳ" }),
        title: `${formatBusinessDate(parsedQuery.from)} – ${formatBusinessDate(parsedQuery.to)}`,
      }
    }
    const sorted = [...selected].sort()
    if (sorted.length === 1) {
      return { text: formatBusinessDate(sorted[0]), title: sorted[0] }
    }
    return {
      text: t("dashboard.stats.routesDateSelected", { count: sorted.length, fallback: "{{count}} ngày" }),
      title: sorted.map(formatBusinessDate).join(", "),
    }
  }, [parsedQuery.from, parsedQuery.to, t, tableParams.businessDates])

  const columns: ColumnsType<StaffRouteShare> = useMemo(
    () => [
      {
        title: t("dashboard.stats.col.businessDate", { fallback: "Ngày chuyến" }),
        key: "businessDate",
        filteredValue: tableParams.businessDates ?? null,
        ...(filterOptions != null ? columnFilterProps(filterOptions.businessDates, formatBusinessDate) : {}),
        ...resizableColumnProps(colWidths.businessDate, setColWidth("businessDate")),
        render: () => (
          <span className="block truncate text-sm" title={businessDateColumn.title}>
            {businessDateColumn.text}
          </span>
        ),
      },
      {
        title: t("dashboard.stats.col.mode", { fallback: "Phương tiện" }),
        dataIndex: "modeCode",
        key: "modeCode",
        filteredValue: tableParams.modeCodes ?? null,
        ...(filterOptions?.modeCodes?.length ? columnFilterProps(filterOptions.modeCodes) : {}),
        sortOrder: sortActive && sortColumn === "modeCode" ? sortOrder : undefined,
        sorter: true,
        sortDirections: ["ascend", "descend"] as const,
        ...resizableColumnProps(colWidths.modeCode, setColWidth("modeCode")),
        render: (modeCode: string) => (
          <Tag color={modeCode === "METRO" ? "green" : "gold"} className="m-0">
            {modeCode}
          </Tag>
        ),
      },
      {
        title: t("dashboard.stats.col.routeCode", { fallback: "Mã tuyến" }),
        dataIndex: "routeCode",
        key: "routeCode",
        filteredValue: tableParams.routeCodes ?? null,
        ...(filterOptions?.routeCodes?.length ? columnFilterProps(filterOptions.routeCodes) : {}),
        sortOrder: sortActive && sortColumn === "routeCode" ? sortOrder : undefined,
        sorter: true,
        sortDirections: ["ascend", "descend"] as const,
        ...resizableColumnProps(colWidths.routeCode, setColWidth("routeCode")),
      },
      {
        title: t("dashboard.stats.col.routeName", { fallback: "Tên tuyến" }),
        dataIndex: "routeName",
        key: "routeName",
        filteredValue: tableParams.routeNames ?? null,
        ...(filterOptions?.routeNames?.length ? columnFilterProps(filterOptions.routeNames) : {}),
        sortOrder: sortActive && sortColumn === "routeName" ? sortOrder : undefined,
        sorter: true,
        sortDirections: ["ascend", "descend"] as const,
        ...resizableColumnProps(colWidths.routeName, setColWidth("routeName")),
        render: (name: string) => (
          <span className="block truncate" title={name}>
            {name}
          </span>
        ),
      },
      {
        title: t("dashboard.stats.col.rides", { fallback: "Lượt khách" }),
        dataIndex: "rides",
        key: "rides",
        align: "right",
        sortOrder: sortActive && sortColumn === "rides" ? sortOrder : undefined,
        sorter: true,
        sortDirections: ["ascend", "descend"] as const,
        ...resizableColumnProps(colWidths.rides, setColWidth("rides")),
        render: (value: number) => value.toLocaleString("vi-VN"),
      },
    ],
    [
      businessDateColumn,
      colWidths,
      filterOptions,
      sortActive,
      sortColumn,
      sortOrder,
      t,
      tableParams.businessDates,
      tableParams.modeCodes,
      tableParams.routeCodes,
      tableParams.routeNames,
    ],
  )

  const onTableChange: TableProps<StaffRouteShare>["onChange"] = useCallback(
    (pagination: TablePaginationConfig, filters: Record<string, FilterValue | null>, sorter: SorterResult<StaffRouteShare> | SorterResult<StaffRouteShare>[]) => {
      const single = Array.isArray(sorter) ? sorter[0] : sorter
      const columnKey = String(single?.columnKey ?? single?.field ?? "")
      let nextSortBy: StaffRouteSortField | undefined
      let nextSortDir: "asc" | "desc" | undefined
      if (single?.order === "ascend") {
        nextSortBy = COLUMN_TO_SORT[columnKey] ?? (columnKey === "routeName" ? "routeName" : "rides")
        nextSortDir = "asc"
      } else if (single?.order === "descend") {
        nextSortBy = COLUMN_TO_SORT[columnKey] ?? (columnKey === "routeName" ? "routeName" : "rides")
        nextSortDir = "desc"
      }

      const toStrings = (values: FilterValue | null | undefined): string[] | undefined => {
        if (!values || values.length === 0) return undefined
        return values.map((v) => String(v))
      }

      setTableParams((prev) => ({
        ...prev,
        businessDates: toStrings(filters.businessDate),
        modeCodes: toStrings(filters.modeCode),
        routeCodes: toStrings(filters.routeCode),
        routeNames: toStrings(filters.routeName),
        sortBy: nextSortBy,
        sortDir: nextSortDir,
      }))
      setPage((pagination.current ?? 1) - 1)
      setPageSize(pagination.pageSize ?? PAGE_SIZE_DEFAULT)
    },
    [],
  )

  const onExport = async (format: TableExportFormat) => {
    setExporting(true)
    try {
      const all = await fetchAllStaffRoutes(parsedQuery, JSON.parse(tableKey) as StaffRouteTableParams)
      await exportRoutesTable(all, filter, t, format)
    } catch {
      setError(t("dashboard.stats.loadError", { fallback: "Không tải được dữ liệu. Hãy thử lại." }))
    } finally {
      setExporting(false)
    }
  }

  const openStop = (row: StaffStopCount) => {
    setSelectedStop(row)
    setModalOpen(true)
  }

  const drillQuery = useMemo((): StaffAnalyticsQuery => {
    if (routeDrill == null) return parsedQuery
    return { ...parsedQuery, routeIds: [routeDrill.routeId], passengerGroup: undefined }
  }, [parsedQuery, routeDrill])

  const drillTitle =
    routeDrill == null
      ? ""
      : t("dashboard.stats.routeJourneysTitle", { route: routeDrill.routeCode, fallback: "Chuyến đi — {{route}}" })

  const drillSubtitle =
    routeDrill == null
      ? null
      : t("dashboard.stats.drillJourneyHint", {
          count: routeDrill.rides.toLocaleString("vi-VN"),
          fallback: "{{count}} chuyến đã xong trong kỳ. Chọn một dòng để xem chi tiết quẹt và cước.",
        })

  const routesInitialLoading = routes == null && loadingRoutes

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-end gap-2">
        <span className="text-sm text-text-muted">
          {t("dashboard.stats.count", { count: (total ?? 0).toLocaleString("vi-VN"), fallback: "{{count}} kết quả" })}
        </span>
        <TableExportModal disabled={(total ?? 0) === 0} loading={exporting} onExport={onExport} />
      </div>
      {error ? <Alert type="error" showIcon title={error} /> : null}

      <StatsPanel
        title={t("dashboard.stats.topStopsTitle", { fallback: "Top 10 ga đông nhất" })}
        hint={t("dashboard.stats.stopTapClickHint", { fallback: "Chọn một cột để xem biểu đồ quẹt lên / xuống tại ga đó." })}
      >
        {loadingStops && topStops == null ? (
          <Skeleton active paragraph={{ rows: 4 }} />
        ) : (
          <StopBarChart rows={topStops ?? []} limit={TOP_STOPS_LIMIT} onStopClick={openStop} />
        )}
      </StatsPanel>

      <StatsPanel
        title={t("dashboard.stats.routesTableTitle", { fallback: "Lượt khách theo tuyến" })}
        hint={t("dashboard.stats.routesTableDrillHint", {
          fallback: "Số chuyến hoàn tất theo tuyến. Chọn một tuyến để xem danh sách chuyến (có xuất trong modal).",
        })}
      >
        {routesInitialLoading ? (
          <Skeleton active paragraph={{ rows: 5 }} />
        ) : routes != null && total === 0 ? (
          <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
        ) : (
          <Table
            size="small"
            rowKey="routeId"
            columns={columns}
            dataSource={routes ?? []}
            loading={loadingRoutes}
            tableLayout="fixed"
            scroll={{ x: tableScrollX }}
            components={{ header: { cell: ResizableHeaderCell } }}
            pagination={{ current: page + 1, pageSize, total: total ?? 0, showSizeChanger: true }}
            onChange={onTableChange}
            onRow={(row) => ({
              className: "cursor-pointer",
              onClick: () =>
                setRouteDrill({
                  routeId: row.routeId,
                  routeCode: row.routeCode,
                  routeName: row.routeName,
                  modeCode: row.modeCode,
                  rides: row.rides,
                }),
            })}
            locale={{
              emptyText: t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" }),
              filterSearchPlaceholder,
            }}
          />
        )}
      </StatsPanel>

      <JourneyDrillModal
        open={routeDrill != null}
        title={drillTitle}
        subtitle={drillSubtitle}
        query={drillQuery}
        routeFilterLocked
        selectedRideId={selectedRideId}
        onClose={() => {
          setRouteDrill(null)
          onCloseDrill?.()
        }}
        onOpenRide={onOpenRide}
      />

      <StopTapModal open={modalOpen} stop={selectedStop} query={parsedQuery} onClose={() => setModalOpen(false)} />
    </div>
  )
}