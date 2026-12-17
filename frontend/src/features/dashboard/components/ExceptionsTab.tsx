"use client"

import { useCallback, useEffect, useMemo, useState } from "react"
import { Alert, Empty, Skeleton, Table, Tag } from "antd"
import type { ColumnsType, TablePaginationConfig, TableProps } from "antd/es/table"
import type { FilterValue, SorterResult } from "antd/es/table/interface"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import {
  fetchAllStaffExceptions,
  getStaffExceptionFilterOptions,
  listStaffExceptions,
  STAFF_EXCEPTION_EMPTY_FILTER,
  type StaffAnalyticsQuery,
  type StaffExceptionFilterOptions,
  type StaffExceptionSortField,
  type StaffExceptionTableParams,
} from "../../../services/dashboardService"
import type { StaffException, StaffExceptionKind } from "../../../types/dashboard"
import { exportExceptionsTable } from "../lib/statsExport"
import type { TableExportFormat } from "../lib/tableExport"
import { TableExportModal } from "./TableExportModal"
import type { DashboardFilter } from "../lib/dashboardFilter"
import { formatBusinessDate, formatWhen } from "../lib/dashboardFormat"
import { ResizableHeaderCell, resizableColumnProps } from "../lib/resizableTable"
import { StatsPanel } from "./StatsPanel"
import { ExceptionKindCharts } from "./ExceptionKindCharts"
import { ExceptionDetailModal } from "./ExceptionDetailModal"

const PAGE_SIZE_DEFAULT = 10

type ExceptionColKey = "kind" | "occurredAt" | "routeCode" | "stopName" | "detail"

const DEFAULT_EXCEPTION_COL_WIDTHS: Record<ExceptionColKey, number> = {
  kind: 168,
  occurredAt: 148,
  routeCode: 112,
  stopName: 160,
  detail: 280,
}

const KIND_COLOR: Record<StaffExceptionKind, string> = {
  TAP_DENIED: "error",
  RIDE_OVERDUE: "warning",
  RIDE_EXIT_INFERRED: "orange",
  FRAUD_ALERT: "volcano",
}
const KIND_FALLBACK: Record<StaffExceptionKind, string> = {
  TAP_DENIED: "Quẹt bị từ chối",
  RIDE_OVERDUE: "Quá hạn chưa quẹt xuống",
  RIDE_EXIT_INFERRED: "Hệ thống tự đóng chuyến",
  FRAUD_ALERT: "Cảnh báo gian lận",
}

const EXCEPTION_KINDS: StaffExceptionKind[] = ["TAP_DENIED", "RIDE_OVERDUE", "RIDE_EXIT_INFERRED", "FRAUD_ALERT"]

const COLUMN_TO_SORT: Record<string, StaffExceptionSortField> = {
  kind: "kind",
  occurredAt: "occurredAt",
  routeCode: "routeCode",
  stopName: "stopName",
  detail: "detail",
}

const DEFAULT_TABLE: StaffExceptionTableParams = { sortBy: "occurredAt", sortDir: "desc" }

function toFilterOptions(values: string[], emptyLabel: string, format?: (value: string) => string): { text: string; value: string }[] {
  return values.map((value) => {
    const text = value === STAFF_EXCEPTION_EMPTY_FILTER ? emptyLabel : format ? format(value) : value
    return { text, value }
  })
}

/** Ant Design column filter props; omit until filter-options has loaded. */
function columnFilterProps(values: string[], emptyLabel: string, format?: (value: string) => string) {
  return {
    filters: toFilterOptions(values, emptyLabel, format),
    filterMultiple: true as const,
    filterSearch: true as const,
  }
}

type Props = {
  query: StaffAnalyticsQuery
  filter: DashboardFilter
  onOpenRide: (rideId: number) => void
}

/** Exceptions to handle: kind share charts plus a server-paged table with column filters, sort and export. */
export function ExceptionsTab({ query, filter, onOpenRide }: Props) {
  const { t } = useTranslation()
  const queryKey = JSON.stringify(query)
  const parsedQuery = useMemo(() => JSON.parse(queryKey) as StaffAnalyticsQuery, [queryKey])

  const [tableParams, setTableParams] = useState<StaffExceptionTableParams>(DEFAULT_TABLE)
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(PAGE_SIZE_DEFAULT)
  const [total, setTotal] = useState(0)
  const [items, setItems] = useState<StaffException[] | null>(null)
  const [filterOptions, setFilterOptions] = useState<StaffExceptionFilterOptions | null>(null)
  const [loading, setLoading] = useState(false)
  const [exporting, setExporting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [colWidths, setColWidths] = useState(DEFAULT_EXCEPTION_COL_WIDTHS)
  const [kindCounts, setKindCounts] = useState<{ kind: StaffExceptionKind; count: number }[] | null>(null)
  const [loadingKindCounts, setLoadingKindCounts] = useState(false)
  const [selectedException, setSelectedException] = useState<StaffException | null>(null)

  const tableKey = JSON.stringify(tableParams)
  const setColWidth = (key: ExceptionColKey) => (next: number) => setColWidths((prev) => ({ ...prev, [key]: next }))
  const tableScrollX = useMemo(() => Object.values(colWidths).reduce((sum, w) => sum + w, 0), [colWidths])

  useEffect(() => {
    setTableParams(DEFAULT_TABLE)
    setPage(0)
  }, [queryKey])

  useEffect(() => {
    let cancelled = false
    setFilterOptions(null)
    getStaffExceptionFilterOptions(parsedQuery)
      .then((options) => {
        if (!cancelled) setFilterOptions(options)
      })
      .catch((err) => {
        if (!cancelled) {
          setFilterOptions({ kinds: [], routeCodes: [], stopNames: [], details: [], businessDates: [] })
          const message =
            err instanceof ApiError && err.message
              ? err.message
              : t("dashboard.stats.filterOptionsError", { fallback: "Không tải được danh sách lọc cột. Hãy rebuild server và thử lại." })
          setError(message)
        }
      })
    return () => {
      cancelled = true
    }
  }, [parsedQuery, queryKey])

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    listStaffExceptions(parsedQuery, JSON.parse(tableKey) as StaffExceptionTableParams, page, pageSize)
      .then((result) => {
        if (!cancelled) {
          setItems(result.items ?? [])
          setTotal(result.totalElements ?? result.items?.length ?? 0)
          setError(null)
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err instanceof ApiError && err.message ? err.message : t("dashboard.stats.loadError", { fallback: "Không tải được dữ liệu. Hãy thử lại." }))
        }
      })
      .finally(() => {
        setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [page, pageSize, parsedQuery, queryKey, t, tableKey])

  useEffect(() => {
    let cancelled = false
    setLoadingKindCounts(true)
    setKindCounts(null)
    const chartParams = JSON.parse(tableKey) as StaffExceptionTableParams
    Promise.all(
      EXCEPTION_KINDS.map((kind) =>
        listStaffExceptions(parsedQuery, { ...chartParams, kinds: [kind] }, 0, 1).then((result) => ({
          kind,
          count: result.totalElements ?? 0,
        })),
      ),
    )
      .then((rows) => {
        if (!cancelled) setKindCounts(rows)
      })
      .catch(() => {
        if (!cancelled) setKindCounts(EXCEPTION_KINDS.map((kind) => ({ kind, count: 0 })))
      })
      .finally(() => {
        if (!cancelled) setLoadingKindCounts(false)
      })
    return () => {
      cancelled = true
    }
  }, [parsedQuery, queryKey, tableKey])

  const emptyLabel = t("dashboard.stats.filterEmpty", { fallback: "(trống)" })
  const filterSearchPlaceholder = t("dashboard.stats.filterSearch", { fallback: "Tìm trong danh sách" })

  const sortActive = tableParams.sortBy != null && tableParams.sortDir != null
  const sortColumn = tableParams.sortBy ?? "occurredAt"
  const sortOrder: "ascend" | "descend" = tableParams.sortDir === "asc" ? "ascend" : "descend"

  const kindFilterChoices = useMemo(() => {
    const fromApi = filterOptions?.kinds?.filter((k): k is StaffExceptionKind => EXCEPTION_KINDS.includes(k))
    return fromApi != null && fromApi.length > 0 ? fromApi : EXCEPTION_KINDS
  }, [filterOptions?.kinds])

  const columns: ColumnsType<StaffException> = useMemo(
    () => [
      {
        title: t("dashboard.stats.col.exceptionKind", { fallback: "Loại" }),
        dataIndex: "kind",
        key: "kind",
        filteredValue: tableParams.kinds ?? null,
        ...(filterOptions
          ? {
              filters: kindFilterChoices.map((kind) => ({
                text: t(`dashboard.stats.kind.${kind}`, { fallback: KIND_FALLBACK[kind] }),
                value: kind,
              })),
              filterMultiple: true as const,
              filterSearch: true as const,
            }
          : {}),
        sortOrder: sortActive && sortColumn === "kind" ? sortOrder : undefined,
        sorter: true,
        sortDirections: ["ascend", "descend"] as const,
        ...resizableColumnProps(colWidths.kind, setColWidth("kind")),
        render: (kind: StaffExceptionKind) => (
          <Tag color={KIND_COLOR[kind]} className="m-0 max-w-full truncate">
            {t(`dashboard.stats.kind.${kind}`, { fallback: KIND_FALLBACK[kind] })}
          </Tag>
        ),
      },
      {
        title: t("dashboard.stats.col.time", { fallback: "Thời gian" }),
        dataIndex: "occurredAt",
        key: "businessDate",
        filteredValue: tableParams.businessDates ?? null,
        ...(filterOptions?.businessDates?.length
          ? columnFilterProps(filterOptions.businessDates, emptyLabel, formatBusinessDate)
          : {}),
        sortOrder: sortActive && sortColumn === "occurredAt" ? sortOrder : undefined,
        sorter: true,
        sortDirections: ["ascend", "descend"] as const,
        ...resizableColumnProps(colWidths.occurredAt, setColWidth("occurredAt")),
        render: (value: string) => (
          <span className="block truncate" title={formatWhen(value)}>
            {formatWhen(value)}
          </span>
        ),
      },
      {
        title: t("dashboard.stats.col.route", { fallback: "Tuyến" }),
        dataIndex: "routeCode",
        key: "routeCode",
        filteredValue: tableParams.routeCodes ?? null,
        ...(filterOptions ? columnFilterProps(filterOptions.routeCodes, emptyLabel) : {}),
        sortOrder: sortActive && sortColumn === "routeCode" ? sortOrder : undefined,
        sorter: true,
        sortDirections: ["ascend", "descend"] as const,
        ...resizableColumnProps(colWidths.routeCode, setColWidth("routeCode")),
        render: (value: string | null) => (
          <span className="block truncate" title={value ?? undefined}>
            {value ?? "—"}
          </span>
        ),
      },
      {
        title: t("dashboard.stats.col.stop", { fallback: "Ga / điểm dừng" }),
        dataIndex: "stopName",
        key: "stopName",
        filteredValue: tableParams.stopNames ?? null,
        ...(filterOptions ? columnFilterProps(filterOptions.stopNames, emptyLabel) : {}),
        sortOrder: sortActive && sortColumn === "stopName" ? sortOrder : undefined,
        sorter: true,
        sortDirections: ["ascend", "descend"] as const,
        ...resizableColumnProps(colWidths.stopName, setColWidth("stopName")),
        render: (value: string | null) => (
          <span className="block truncate" title={value ?? undefined}>
            {value ?? "—"}
          </span>
        ),
      },
      {
        title: t("dashboard.stats.col.detail", { fallback: "Chi tiết" }),
        dataIndex: "detail",
        key: "detail",
        filteredValue: tableParams.details ?? null,
        ...(filterOptions ? columnFilterProps(filterOptions.details, emptyLabel) : {}),
        sortOrder: sortActive && sortColumn === "detail" ? sortOrder : undefined,
        sorter: true,
        sortDirections: ["ascend", "descend"] as const,
        ...resizableColumnProps(colWidths.detail, setColWidth("detail")),
        render: (value: string | null) => (
          <span className="block truncate" title={value ?? undefined}>
            {value ?? "—"}
          </span>
        ),
      },
    ],
    [colWidths, emptyLabel, filterOptions, kindFilterChoices, sortActive, sortColumn, sortOrder, t, tableParams.businessDates, tableParams.kinds, tableParams.routeCodes, tableParams.stopNames, tableParams.details],
  )

  const onTableChange: TableProps<StaffException>["onChange"] = useCallback(
    (pagination: TablePaginationConfig, filters: Record<string, FilterValue | null>, sorter: SorterResult<StaffException> | SorterResult<StaffException>[]) => {
      const single = Array.isArray(sorter) ? sorter[0] : sorter
      const rawKey = String(single?.columnKey ?? single?.field ?? "")
      const sortKey = rawKey === "businessDate" ? "occurredAt" : rawKey
      let nextSortBy: StaffExceptionSortField | undefined
      let nextSortDir: "asc" | "desc" | undefined
      if (single?.order === "ascend") {
        nextSortBy = COLUMN_TO_SORT[sortKey] ?? "occurredAt"
        nextSortDir = "asc"
      } else if (single?.order === "descend") {
        nextSortBy = COLUMN_TO_SORT[sortKey] ?? "occurredAt"
        nextSortDir = "desc"
      }

      const toStrings = (values: FilterValue | null | undefined): string[] | undefined => {
        if (!values || values.length === 0) return undefined
        return values.map((v) => String(v))
      }

      setTableParams((prev) => ({
        ...prev,
        kinds: toStrings(filters.kind) as StaffExceptionKind[] | undefined,
        businessDates: toStrings(filters.businessDate),
        routeCodes: toStrings(filters.routeCode),
        stopNames: toStrings(filters.stopName),
        details: toStrings(filters.detail),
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
      const all = await fetchAllStaffExceptions(parsedQuery, JSON.parse(tableKey) as StaffExceptionTableParams)
      await exportExceptionsTable(all, filter, t, format)
    } catch {
      setError(t("dashboard.stats.loadError", { fallback: "Không tải được dữ liệu. Hãy thử lại." }))
    } finally {
      setExporting(false)
    }
  }

  if (error && items == null) return <Alert type="error" showIcon title={error} />

  const initialLoading = items == null && loading

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-end gap-2">
        <span className="text-sm text-text-muted">
          {t("dashboard.stats.count", { count: (total ?? 0).toLocaleString("vi-VN"), fallback: "{{count}} kết quả" })}
        </span>
        <TableExportModal disabled={(total ?? 0) === 0} loading={exporting} onExport={onExport} />
      </div>
      {error ? <Alert type="error" showIcon title={error} /> : null}
      <ExceptionKindCharts kindCounts={kindCounts} loading={loadingKindCounts} />
      <StatsPanel
        title={t("dashboard.stats.exceptionsTableTitle", { fallback: "Chi tiết cần xử lý" })}
        hint={t("dashboard.stats.exceptionsDrillHint", {
          fallback: "Chọn một dòng để xem đầy đủ thông tin; có thể mở chuyến đi liên quan nếu có.",
        })}
      >
        {initialLoading ? (
          <Skeleton active paragraph={{ rows: 5 }} />
        ) : items != null && total === 0 ? (
          <Empty description={t("dashboard.stats.noExceptions", { fallback: "Không có gì cần kiểm tra trong kỳ này." })} />
        ) : (
          <>
            <Table
              size="small"
              rowKey={(row) => `${row.kind}-${row.occurredAt}-${row.rideId ?? "x"}`}
              columns={columns}
              dataSource={items ?? []}
              loading={loading}
              tableLayout="fixed"
              scroll={{ x: tableScrollX }}
              components={{ header: { cell: ResizableHeaderCell } }}
              pagination={{ current: page + 1, pageSize, total: total ?? 0, showSizeChanger: true }}
              onChange={onTableChange}
              onRow={(row) => ({
                className: "cursor-pointer",
                onClick: () => setSelectedException(row),
              })}
              locale={{
                filterSearchPlaceholder,
              }}
            />
            <p className="m-0 mt-2 text-xs text-text-muted">
              {t("dashboard.stats.fraudScopeNote", { fallback: "Cảnh báo gian lận chỉ hiện khi xem toàn mạng và không lọc theo phương tiện, tuyến hay ga." })}
            </p>
          </>
        )}
      </StatsPanel>

      <ExceptionDetailModal
        item={selectedException}
        onClose={() => setSelectedException(null)}
        onOpenRide={onOpenRide}
      />
    </div>
  )
}