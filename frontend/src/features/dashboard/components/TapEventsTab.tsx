"use client"

import { useEffect, useLayoutEffect, useMemo, useRef, useState, type ReactNode } from "react"
import { Alert, Button, Checkbox, DatePicker, Empty, Input, Popover, Table, Tag } from "antd"
import type { TableProps } from "antd"
import { DownOutlined, DownloadOutlined, FilterFilled, FilterOutlined } from "@ant-design/icons"
import dayjs, { type Dayjs } from "dayjs"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { listStaffTapEvents, type StaffAnalyticsQuery } from "../../../services/dashboardService"
import { listDevices, listRoutes, listStops } from "../../../services/networkCatalogService"
import type { AfcDeviceDto, RouteDto, StopDto } from "../../../types/network"
import type { StaffTapEvent } from "../../../types/dashboard"
import { downloadCsv, toCsv } from "../lib/csv"
import { formatWhen } from "../lib/dashboardFormat"

const PAGE_SIZE = 10
const EXPORT_PAGE_SIZE = 100
const EXPORT_MAX_PAGES = 20
const DAY = "YYYY-MM-DD"
const MIN_COL_WIDTH = 96

type TypeFilter = "IN" | "OUT"
type ResultFilter = "ALLOW" | "DENIED"
type ColKey = "tappedAt" | "tapType" | "routeIds" | "stopIds" | "deviceIds" | "resultCode" | "sync"

const DEFAULT_WIDTHS: Record<ColKey, number> = {
  tappedAt: 168,
  tapType: 120,
  routeIds: 168,
  stopIds: 180,
  deviceIds: 140,
  resultCode: 132,
  sync: 108,
}

type TapListFilter = {
  from: string
  to: string
  routeIds: number[]
  stopIds: number[]
  deviceIds: number[]
  types: TypeFilter[]
  results: ResultFilter[]
}

type SelectOption<T extends string | number = string | number> = { value: T; label: string }

/** Fixed one-line filter slot (chips scroll inside the cell, never grow the header). */
const FILTER_ROW = "h-8 min-h-8 max-h-8 min-w-0 w-full overflow-hidden [&_.ant-picker]:w-full [&_.ant-picker]:!h-8"

function sameFilter(a: TapListFilter, b: TapListFilter): boolean {
  return (
    a.from === b.from &&
    a.to === b.to &&
    sameIds(a.routeIds, b.routeIds) &&
    sameIds(a.stopIds, b.stopIds) &&
    sameIds(a.deviceIds, b.deviceIds) &&
    sameIds(a.types, b.types) &&
    sameIds(a.results, b.results)
  )
}

function sameIds<T extends string | number>(a: T[], b: T[]): boolean {
  return a.length === b.length && a.every((id, i) => id === b[i])
}

function fromParent(query: StaffAnalyticsQuery): TapListFilter {
  return {
    from: query.from,
    to: query.to,
    routeIds: query.routeIds ? [...query.routeIds] : [],
    stopIds: query.stopIds?.length ? [...query.stopIds] : query.stopId != null ? [query.stopId] : [],
    deviceIds: query.deviceIds ? [...query.deviceIds] : [],
    types: [],
    results: [],
  }
}

function toQuery(parent: StaffAnalyticsQuery, local: TapListFilter): StaffAnalyticsQuery {
  return {
    from: local.from,
    to: local.to,
    mode: parent.mode,
    routeIds: local.routeIds.length > 0 ? local.routeIds : undefined,
    stopIds: local.stopIds.length > 0 ? local.stopIds : undefined,
    deviceIds: local.deviceIds.length > 0 ? local.deviceIds : undefined,
  }
}

function ColumnHead({
  label,
  active,
  filterRow,
  showFilterRow,
  onOpenFilter,
}: {
  label: string
  active?: boolean
  filterRow?: ReactNode
  showFilterRow: boolean
  onOpenFilter?: () => void
}) {
  return (
    <div className="flex min-w-0 flex-col gap-1 py-0.5 pr-2 font-normal">
      <div className="flex min-w-0 items-center gap-1">
        <span className="min-w-0 flex-1 truncate font-medium text-text">{label}</span>
        {onOpenFilter ? (
          <button
            type="button"
            className={`inline-flex h-6 w-6 shrink-0 items-center justify-center rounded border-0 bg-transparent p-0 ${
              active || showFilterRow ? "text-primary" : "text-text-muted hover:text-text"
            }`}
            aria-label={label}
            aria-pressed={showFilterRow}
            onMouseDown={(event) => event.stopPropagation()}
            onClick={(event) => {
              event.stopPropagation()
              onOpenFilter()
            }}
          >
            {active ? <FilterFilled aria-hidden /> : <FilterOutlined aria-hidden />}
          </button>
        ) : null}
      </div>
      {showFilterRow ? <div className={FILTER_ROW}>{filterRow ?? <div className="h-8" aria-hidden />}</div> : null}
    </div>
  )
}

const CHIP_SCROLL =
  "flex min-w-0 flex-1 items-center gap-1 overflow-x-auto overflow-y-hidden px-1.5 [scrollbar-width:none] [-ms-overflow-style:none] [&::-webkit-scrollbar]:hidden"

function MultiFilterSelect<T extends string | number>({
  value,
  options,
  placeholder,
  autoOpen,
  onChange,
}: {
  value: T[]
  options: SelectOption<T>[]
  placeholder: string
  autoOpen?: boolean
  onChange: (next: T[]) => void
}) {
  const { t } = useTranslation()
  const [open, setOpen] = useState(false)
  const [search, setSearch] = useState("")
  const stripRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    setOpen(Boolean(autoOpen))
  }, [autoOpen])

  useEffect(() => {
    if (!open) setSearch("")
  }, [open])

  useEffect(() => {
    const el = stripRef.current
    if (!el) return
    el.scrollLeft = el.scrollWidth
  }, [value])

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase()
    if (!q) return options
    return options.filter((option) => option.label.toLowerCase().includes(q))
  }, [options, search])

  const labelOf = (id: T) => options.find((option) => option.value === id)?.label ?? String(id)

  const toggle = (id: T) => {
    onChange(value.includes(id) ? value.filter((item) => item !== id) : [...value, id])
  }

  const scrollChips = (event: React.WheelEvent<HTMLDivElement>) => {
    if (Math.abs(event.deltaY) <= Math.abs(event.deltaX)) return
    event.currentTarget.scrollLeft += event.deltaY
    event.preventDefault()
    event.stopPropagation()
  }

  const panel = (
    <div className="w-72 max-w-[min(100vw-2rem,18rem)]" onMouseDown={(event) => event.stopPropagation()}>
      <Input
        size="small"
        allowClear
        value={search}
        placeholder={t("common.search", { fallback: "Tìm kiếm" })}
        onChange={(event) => setSearch(event.target.value)}
        className="mb-2"
      />
      <div className="max-h-52 overflow-y-auto">
        {filtered.length === 0 ? (
          <p className="m-0 py-2 text-center text-xs text-text-muted">{t("common.notFound", { fallback: "Không tìm thấy" })}</p>
        ) : (
          filtered.map((option) => (
            <label
              key={String(option.value)}
              className="flex cursor-pointer items-start gap-2 rounded px-1 py-1.5 hover:bg-surface-muted"
            >
              <Checkbox checked={value.includes(option.value)} onChange={() => toggle(option.value)} />
              <span className="min-w-0 flex-1 text-xs leading-snug">{option.label}</span>
            </label>
          ))
        )}
      </div>
    </div>
  )

  return (
    <Popover
      open={open}
      onOpenChange={setOpen}
      trigger="click"
      placement="bottomLeft"
      content={panel}
      arrow={false}
      getPopupContainer={(node) => node.parentElement?.closest(".ant-table-wrapper") ?? document.body}
    >
      <div
        role="button"
        tabIndex={0}
        className="flex h-8 min-h-8 max-h-8 w-full min-w-0 cursor-pointer items-stretch overflow-hidden rounded-md border border-border bg-surface-muted"
        onMouseDown={(event) => event.stopPropagation()}
        onClick={(event) => {
          event.stopPropagation()
          setOpen(true)
        }}
        onKeyDown={(event) => {
          if (event.key === "Enter" || event.key === " ") {
            event.preventDefault()
            setOpen(true)
          }
        }}
      >
        <div
          ref={stripRef}
          className={CHIP_SCROLL}
          onWheel={scrollChips}
          onClick={(event) => event.stopPropagation()}
        >
          {value.length === 0 ? (
            <span className="truncate text-xs text-text-muted">{placeholder}</span>
          ) : (
            value.map((id) => (
              <Tag
                key={String(id)}
                className="!m-0 inline-flex h-5 max-w-28 shrink-0 items-center truncate border border-border bg-surface text-[11px]"
                title={labelOf(id)}
                closable
                onMouseDown={(event) => event.stopPropagation()}
                onClose={(event) => {
                  event.preventDefault()
                  event.stopPropagation()
                  onChange(value.filter((item) => item !== id))
                }}
              >
                <span className="truncate">{labelOf(id)}</span>
              </Tag>
            ))
          )}
        </div>
        <span className="pointer-events-none flex w-6 shrink-0 items-center justify-center border-l border-border text-text-muted">
          <DownOutlined className="text-[10px]" aria-hidden />
        </span>
      </div>
    </Popover>
  )
}

function DateFilterCell({
  from,
  to,
  baselineFrom,
  baselineTo,
  autoOpen,
  onChange,
}: {
  from: string
  to: string
  baselineFrom: string
  baselineTo: string
  autoOpen?: boolean
  onChange: (from: string, to: string) => void
}) {
  const active = from !== baselineFrom || to !== baselineTo
  const [open, setOpen] = useState(false)

  useEffect(() => {
    setOpen(Boolean(autoOpen))
  }, [autoOpen])

  return (
    <DatePicker.RangePicker
      size="small"
      variant="outlined"
      open={open}
      onOpenChange={setOpen}
      allowClear={active}
      format="DD/MM"
      className="h-8 w-full !bg-surface-muted"
      value={[dayjs(from, DAY), dayjs(to, DAY)] as [Dayjs, Dayjs]}
      disabledDate={(day) => day.isAfter(dayjs(), "day")}
      getPopupContainer={(node) => node.parentElement ?? document.body}
      onMouseDown={(event) => event.stopPropagation()}
      onClick={(event) => event.stopPropagation()}
      onChange={(days) => {
        if (!days?.[0] || !days[1]) {
          onChange(baselineFrom, baselineTo)
          return
        }
        onChange(days[0].format(DAY), days[1].format(DAY))
      }}
    />
  )
}

/** Keep the window where it is while the table reloads after a filter change. */
function useKeepWindowScroll(deps: unknown[]) {
  const scrollY = useRef(0)
  useEffect(() => {
    const onScroll = () => {
      scrollY.current = window.scrollY
    }
    onScroll()
    window.addEventListener("scroll", onScroll, { passive: true })
    return () => window.removeEventListener("scroll", onScroll)
  }, [])
  useLayoutEffect(() => {
    window.scrollTo({ top: scrollY.current, left: window.scrollX })
    // eslint-disable-next-line react-hooks/exhaustive-deps -- restore after the listed UI updates only
  }, deps)
}

function ResizableHeaderCell({
  width,
  onResize,
  children,
  ...rest
}: {
  width?: number
  onResize?: (next: number) => void
  children?: ReactNode
} & React.ThHTMLAttributes<HTMLTableCellElement>) {
  const startX = useRef(0)
  const startWidth = useRef(0)

  return (
    <th {...rest} style={{ ...rest.style, width, position: "relative", overflow: "visible", verticalAlign: "top" }}>
      {children}
      {onResize ? (
        <span
          role="separator"
          aria-orientation="vertical"
          className="absolute top-0 right-0 z-10 h-full w-1.5 cursor-col-resize touch-none select-none hover:bg-primary/30"
          onClick={(event) => event.stopPropagation()}
          onMouseDown={(event) => {
            event.preventDefault()
            event.stopPropagation()
            startX.current = event.clientX
            startWidth.current = width ?? MIN_COL_WIDTH
            const onMove = (move: MouseEvent) => {
              onResize(Math.max(MIN_COL_WIDTH, startWidth.current + move.clientX - startX.current))
            }
            const onUp = () => {
              document.removeEventListener("mousemove", onMove)
              document.removeEventListener("mouseup", onUp)
            }
            document.addEventListener("mousemove", onMove)
            document.addEventListener("mouseup", onUp)
          }}
        />
      ) : null}
    </th>
  )
}

/** The tap list: filter row opens from column filter icons; tags scroll horizontally (UNI-89 SPECS 4.11). */
export function TapEventsTab({ query }: { query: StaffAnalyticsQuery }) {
  const { t } = useTranslation()
  const parentKey = JSON.stringify(query)
  const [filter, setFilter] = useState<TapListFilter>(() => fromParent(query))
  const [widths, setWidths] = useState(DEFAULT_WIDTHS)
  const [page, setPage] = useState(0)
  const [rows, setRows] = useState<StaffTapEvent[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [exporting, setExporting] = useState(false)
  const [routes, setRoutes] = useState<RouteDto[]>([])
  const [stops, setStops] = useState<StopDto[]>([])
  const [devices, setDevices] = useState<AfcDeviceDto[]>([])
  /** Shared Ignite-style filter row: appears for every column after any filter icon is clicked. */
  const [filterRowOpen, setFilterRowOpen] = useState(false)
  /** Which column's editor should open when the filter row appears. */
  const [focusFilterKey, setFocusFilterKey] = useState<ColKey | null>(null)

  // Parent dashboard Apply resets the tab filters to the shared period / routes / stop.
  const [prevParentKey, setPrevParentKey] = useState(parentKey)
  if (parentKey !== prevParentKey) {
    setPrevParentKey(parentKey)
    setFilter(fromParent(JSON.parse(parentKey) as StaffAnalyticsQuery))
    setPage(0)
    setFilterRowOpen(false)
    setFocusFilterKey(null)
  }

  const filterKey = JSON.stringify(filter)
  const [prevFilterKey, setPrevFilterKey] = useState(filterKey)
  if (filterKey !== prevFilterKey) {
    setPrevFilterKey(filterKey)
    setPage(0)
  }

  useEffect(() => {
    let cancelled = false
    Promise.all([listRoutes(), listStops(), listDevices()])
      .then(([routeList, stopList, deviceList]) => {
        if (cancelled) return
        setRoutes(routeList)
        setStops(stopList)
        setDevices(deviceList)
      })
      .catch(() => {
        if (!cancelled) {
          setRoutes([])
          setStops([])
          setDevices([])
        }
      })
    return () => {
      cancelled = true
    }
  }, [])

  const message = (err: unknown) => (err instanceof ApiError && err.message ? err.message : t("dashboard.stats.loadError", { fallback: "Không tải được dữ liệu. Hãy thử lại." }))

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const parent = JSON.parse(parentKey) as StaffAnalyticsQuery
        const local = JSON.parse(filterKey) as TapListFilter
        const data = await listStaffTapEvents(
          toQuery(parent, local),
          local.types.length > 0 ? local.types : undefined,
          local.results.length > 0 ? local.results : undefined,
          page,
          PAGE_SIZE,
        )
        if (cancelled) return
        setRows(data.items)
        setTotal(data.totalElements)
      } catch (err) {
        if (!cancelled) setError(message(err))
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps -- `message` only reads the translate function
  }, [parentKey, filterKey, page])

  const exportCsv = async () => {
    setExporting(true)
    try {
      const parent = JSON.parse(parentKey) as StaffAnalyticsQuery
      const local = JSON.parse(filterKey) as TapListFilter
      const all: StaffTapEvent[] = []
      for (let next = 0; next < EXPORT_MAX_PAGES; next += 1) {
        const data = await listStaffTapEvents(
          toQuery(parent, local),
          local.types.length > 0 ? local.types : undefined,
          local.results.length > 0 ? local.results : undefined,
          next,
          EXPORT_PAGE_SIZE,
        )
        all.push(...data.items)
        if (all.length >= data.totalElements || data.items.length === 0) break
      }
      downloadCsv(
        "unipass-taps.csv",
        toCsv(
          ["tapEventId", "type", "tappedAt", "route", "stop", "device", "result", "denyReason", "offline"],
          all.map((r) => [r.tapEventId, r.tapType, r.tappedAt, r.routeCode, r.stopName, r.deviceSerial, r.resultCode, r.denyReason, r.offline ? "yes" : "no"]),
        ),
      )
    } catch (err) {
      setError(message(err))
    } finally {
      setExporting(false)
    }
  }

  const parent = useMemo(() => JSON.parse(parentKey) as StaffAnalyticsQuery, [parentKey])
  const baseline = useMemo(() => fromParent(parent), [parent])
  const dateActive = filter.from !== baseline.from || filter.to !== baseline.to

  const routeOptions = useMemo(
    () =>
      routes
        .filter((route) => parent.mode === "ALL" || parent.mode == null || (parent.mode === "METRO") === (route.modeId === 2))
        .map((route) => ({ value: route.routeId, label: `${route.routeCode} · ${route.routeName}` })),
    [routes, parent.mode],
  )
  const stopOptions = useMemo(
    () => stops.map((stop) => ({ value: stop.stopId, label: `${stop.stopCode} · ${stop.stopName}` })),
    [stops],
  )
  const deviceOptions = useMemo(
    () => devices.map((device) => ({ value: device.deviceId, label: device.deviceSerial })),
    [devices],
  )
  const typeOptions = useMemo(
    () => [
      { value: "IN" as const, label: t("dashboard.stats.tapIn", { fallback: "Quẹt lên" }) },
      { value: "OUT" as const, label: t("dashboard.stats.tapOut", { fallback: "Quẹt xuống" }) },
    ],
    [t],
  )
  const resultOptions = useMemo(
    () => [
      { value: "ALLOW" as const, label: t("dashboard.stats.accepted", { fallback: "Chấp nhận" }) },
      { value: "DENIED" as const, label: t("dashboard.stats.refused", { fallback: "Từ chối" }) },
    ],
    [t],
  )

  useKeepWindowScroll([filterKey, page, loading, filterRowOpen])

  const patchFilter = (patch: Partial<TapListFilter>) => {
    setFilter((prev) => {
      const next = { ...prev, ...patch }
      return sameFilter(prev, next) ? prev : next
    })
  }

  const openFilterRow = (key: ColKey) => {
    setFilterRowOpen(true)
    setFocusFilterKey(key)
  }

  const setWidth = (key: ColKey) => (next: number) => setWidths((prev) => ({ ...prev, [key]: next }))

  const resizable = (key: ColKey) => ({
    width: widths[key],
    onHeaderCell: () => ({
      width: widths[key],
      onResize: setWidth(key),
    }),
  })

  const onTableChange: TableProps<StaffTapEvent>["onChange"] = (pagination, _filters, _sorter, extra) => {
    if (extra.action !== "paginate") return
    const next = (pagination.current ?? 1) - 1
    setPage((prev) => (prev === next ? prev : next))
  }

  return (
    <div className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center justify-end gap-2">
        <span className="text-sm text-text-muted">{t("dashboard.stats.count", { count: total.toLocaleString("vi-VN"), fallback: "{{count}} kết quả" })}</span>
        {total > EXPORT_PAGE_SIZE * EXPORT_MAX_PAGES ? (
          <span className="text-xs text-text-muted">{t("dashboard.stats.exportCap", { count: (EXPORT_PAGE_SIZE * EXPORT_MAX_PAGES).toLocaleString("vi-VN"), fallback: "CSV lấy tối đa {{count}} dòng mới nhất" })}</span>
        ) : null}
        <Button size="small" icon={<DownloadOutlined aria-hidden />} loading={exporting} disabled={total === 0} onClick={() => void exportCsv()}>
          {t("dashboard.stats.exportCsv", { fallback: "Xuất CSV" })}
        </Button>
      </div>
      {error ? <Alert type="error" showIcon title={error} /> : null}
      <Table<StaffTapEvent>
        size="small"
        rowKey={(row) => `${row.source}-${row.tapEventId}`}
        loading={loading}
        dataSource={rows}
        tableLayout="fixed"
        scroll={{ x: Object.values(widths).reduce((sum, w) => sum + w, 0) }}
        components={{ header: { cell: ResizableHeaderCell } }}
        locale={{ emptyText: <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} /> }}
        pagination={{ current: page + 1, pageSize: PAGE_SIZE, total, showSizeChanger: false }}
        onChange={onTableChange}
        columns={[
          {
            title: (
              <ColumnHead
                label={t("dashboard.stats.col.time", { fallback: "Thời gian" })}
                active={dateActive}
                showFilterRow={filterRowOpen}
                onOpenFilter={() => openFilterRow("tappedAt")}
                filterRow={
                  <DateFilterCell
                    from={filter.from}
                    to={filter.to}
                    baselineFrom={baseline.from}
                    baselineTo={baseline.to}
                    autoOpen={focusFilterKey === "tappedAt"}
                    onChange={(from, to) => patchFilter({ from, to })}
                  />
                }
              />
            ),
            dataIndex: "tappedAt",
            key: "tappedAt",
            ellipsis: true,
            ...resizable("tappedAt"),
            render: (value: string) => (
              <span className="line-clamp-2 break-words" title={formatWhen(value)}>
                {formatWhen(value)}
              </span>
            ),
          },
          {
            title: (
              <ColumnHead
                label={t("dashboard.stats.col.type", { fallback: "Loại" })}
                active={filter.types.length > 0}
                showFilterRow={filterRowOpen}
                onOpenFilter={() => openFilterRow("tapType")}
                filterRow={
                  <MultiFilterSelect
                    value={filter.types}
                    options={typeOptions}
                    placeholder={t("dashboard.stats.col.type", { fallback: "Loại" })}
                    autoOpen={focusFilterKey === "tapType"}
                    onChange={(types) => patchFilter({ types })}
                  />
                }
              />
            ),
            dataIndex: "tapType",
            key: "tapType",
            ellipsis: true,
            ...resizable("tapType"),
            render: (value: TypeFilter) => typeOptions.find((option) => option.value === value)?.label ?? value,
          },
          {
            title: (
              <ColumnHead
                label={t("dashboard.stats.col.route", { fallback: "Tuyến" })}
                active={filter.routeIds.length > 0}
                showFilterRow={filterRowOpen}
                onOpenFilter={() => openFilterRow("routeIds")}
                filterRow={
                  <MultiFilterSelect
                    value={filter.routeIds}
                    options={routeOptions}
                    placeholder={t("dashboard.stats.col.route", { fallback: "Tuyến" })}
                    autoOpen={focusFilterKey === "routeIds"}
                    onChange={(routeIds) => patchFilter({ routeIds })}
                  />
                }
              />
            ),
            dataIndex: "routeCode",
            key: "routeIds",
            ellipsis: true,
            ...resizable("routeIds"),
            render: (value: string | null) => (
              <span className="line-clamp-2 break-words" title={value ?? undefined}>
                {value ?? "—"}
              </span>
            ),
          },
          {
            title: (
              <ColumnHead
                label={t("dashboard.stats.col.stop", { fallback: "Ga / điểm dừng" })}
                active={filter.stopIds.length > 0}
                showFilterRow={filterRowOpen}
                onOpenFilter={() => openFilterRow("stopIds")}
                filterRow={
                  <MultiFilterSelect
                    value={filter.stopIds}
                    options={stopOptions}
                    placeholder={t("dashboard.stats.col.stop", { fallback: "Ga / điểm dừng" })}
                    autoOpen={focusFilterKey === "stopIds"}
                    onChange={(stopIds) => patchFilter({ stopIds })}
                  />
                }
              />
            ),
            dataIndex: "stopName",
            key: "stopIds",
            ellipsis: true,
            ...resizable("stopIds"),
            render: (value: string | null) => (
              <span className="line-clamp-2 break-words" title={value ?? undefined}>
                {value ?? "—"}
              </span>
            ),
          },
          {
            title: (
              <ColumnHead
                label={t("dashboard.stats.col.device", { fallback: "Thiết bị" })}
                active={filter.deviceIds.length > 0}
                showFilterRow={filterRowOpen}
                onOpenFilter={() => openFilterRow("deviceIds")}
                filterRow={
                  <MultiFilterSelect
                    value={filter.deviceIds}
                    options={deviceOptions}
                    placeholder={t("dashboard.stats.col.device", { fallback: "Thiết bị" })}
                    autoOpen={focusFilterKey === "deviceIds"}
                    onChange={(deviceIds) => patchFilter({ deviceIds })}
                  />
                }
              />
            ),
            dataIndex: "deviceSerial",
            key: "deviceIds",
            ellipsis: true,
            ...resizable("deviceIds"),
            render: (value: string | null) => (
              <span className="line-clamp-2 break-words" title={value ?? undefined}>
                {value ?? "—"}
              </span>
            ),
          },
          {
            title: (
              <ColumnHead
                label={t("dashboard.stats.col.result", { fallback: "Kết quả" })}
                active={filter.results.length > 0}
                showFilterRow={filterRowOpen}
                onOpenFilter={() => openFilterRow("resultCode")}
                filterRow={
                  <MultiFilterSelect
                    value={filter.results}
                    options={resultOptions}
                    placeholder={t("dashboard.stats.col.result", { fallback: "Kết quả" })}
                    autoOpen={focusFilterKey === "resultCode"}
                    onChange={(results) => patchFilter({ results })}
                  />
                }
              />
            ),
            dataIndex: "resultCode",
            key: "resultCode",
            ellipsis: true,
            ...resizable("resultCode"),
            render: (_, r) =>
              r.resultCode === "ALLOW" ? (
                <Tag color="success">{t("dashboard.stats.accepted", { fallback: "Chấp nhận" })}</Tag>
              ) : (
                <Tag color="error" className="max-w-full whitespace-normal break-words" title={r.denyReason ?? r.resultCode}>
                  <span className="line-clamp-2 break-words">{r.denyReason ?? r.resultCode}</span>
                </Tag>
              ),
          },
          {
            title: (
              <ColumnHead
                label={t("dashboard.stats.col.sync", { fallback: "Đồng bộ" })}
                showFilterRow={filterRowOpen}
              />
            ),
            ellipsis: true,
            ...resizable("sync"),
            render: (_, r) =>
              r.source === "ATTEMPT" ? "—" : r.offline ? t("dashboard.stats.offline", { fallback: "gửi muộn" }) : t("dashboard.stats.online", { fallback: "trực tiếp" }),
          },
        ]}
      />
    </div>
  )
}
