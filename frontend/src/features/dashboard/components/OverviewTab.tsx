"use client"

import { Empty, Table, Tag } from "antd"
import type { ColumnsType } from "antd/es/table"
import { useMemo, useState } from "react"
import { CartesianGrid, Cell, Legend, Line, LineChart, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { StaffAnalytics } from "../../../types/dashboard"
import type { StaffAnalyticsQuery } from "../../../services/dashboardService"
import { resizableColumnProps, useResizableColumnWidths } from "../lib/resizableTable"
import { JourneyDrillModal } from "./JourneyDrillModal"
import { StatsPanel } from "./StatsPanel"

type OverviewModeDetailRow = { modeName: string; modeCode: string; rides: number; ridePct: number }
type OverviewPassengerGroupRow = { groupCode: string; label: string; rides: number; ridePct: number }

const MODE_COLORS: Record<string, string> = {
  BUS: "var(--color-bus)",
  METRO: "var(--color-metro)",
  BRT: "var(--color-bus)",
}

const PASSENGER_GROUP_COLORS: Record<string, string> = {
  REGULAR: "var(--color-text-muted)",
  FREE_POOR: "var(--color-primary)",
  FREE_ELDERLY: "var(--color-metro)",
  FREE_DISABLED: "var(--color-danger)",
  FREE_MERIT: "var(--color-primary)",
  PRIORITY_STUDENT: "var(--color-info)",
  PRIORITY_IZ_WORKER: "var(--color-bus)",
}

function bucketLabel(bucket: string, granularity: StaffAnalytics["granularity"]): string {
  return granularity === "HOUR" ? `${bucket.slice(11)}h` : `${bucket.slice(8, 10)}/${bucket.slice(5, 7)}`
}

function pieTooltipWithShare(value: number, total: number): string {
  const pct = total > 0 ? Math.round((value * 1000) / total) / 10 : 0
  return `${value.toLocaleString("vi-VN")} (${pct.toLocaleString("vi-VN")}%)`
}

type DrillState =
  | { kind: "group"; groupCode: string; label: string; rides: number }
  | { kind: "route"; routeId: number; routeCode: string; routeName: string; modeCode: string; rides: number }
  | null

type Props = {
  data: StaffAnalytics
  query: StaffAnalyticsQuery
  selectedRideId: number | null
  onOpenRide: (rideId: number) => void
  onCloseDrill?: () => void
}

export function OverviewTab({ data, query, selectedRideId, onOpenRide, onCloseDrill }: Props) {
  const { t } = useTranslation()
  const [drill, setDrill] = useState<DrillState>(null)

  const modeWidths = useResizableColumnWidths({ mode: 180, rides: 120, share: 120 })
  const groupWidths = useResizableColumnWidths({ ordinal: 56, group: 220, rides: 120, share: 120 })
  const routeWidths = useResizableColumnWidths({ ordinal: 56, route: 280, rides: 112 })

  const trend = useMemo(
    () =>
      data.trend.map((point) => ({
        key: point.bucket,
        label: bucketLabel(point.bucket, data.granularity),
        tapIn: point.tapIn,
        tapOut: point.tapOut,
      })),
    [data.granularity, data.trend],
  )

  const showModeShare = data.modeFilterAllowed
  const modeShare = showModeShare
    ? data.byMode.map((row) => ({ name: row.modeName, code: row.modeCode, value: row.rides }))
    : []
  const totalRides = data.byMode.reduce((sum, row) => sum + row.rides, 0)

  const modeDetails = useMemo((): OverviewModeDetailRow[] => {
    if (!showModeShare) return []
    return data.byMode.map((row) => ({
      modeName: row.modeName,
      modeCode: row.modeCode,
      rides: row.rides,
      ridePct: totalRides > 0 ? Math.round((row.rides * 1000) / totalRides) / 10 : 0,
    }))
  }, [data.byMode, showModeShare, totalRides])

  const passengerGroups = (data.byPassengerGroup ?? []).map((row) => ({
    code: row.groupCode,
    name: t(`dashboard.stats.passengerGroup.${row.groupCode}`, { fallback: row.groupName }),
    value: row.rides,
  }))
  const totalGroupRides = (data.byPassengerGroup ?? []).reduce((sum, row) => sum + row.rides, 0)

  const passengerGroupDetails = useMemo((): OverviewPassengerGroupRow[] => {
    return [...(data.byPassengerGroup ?? [])]
      .sort((a, b) => b.rides - a.rides || a.groupCode.localeCompare(b.groupCode))
      .map((row) => ({
        groupCode: row.groupCode,
        label: t(`dashboard.stats.passengerGroup.${row.groupCode}`, { fallback: row.groupName }),
        rides: row.rides,
        ridePct: totalGroupRides > 0 ? Math.round((row.rides * 1000) / totalGroupRides) / 10 : 0,
      }))
  }, [data.byPassengerGroup, t, totalGroupRides])

  const modeCodeFilters = useMemo(
    () => [...new Set(modeDetails.map((r) => r.modeCode))].sort().map((code) => ({ text: code, value: code })),
    [modeDetails],
  )
  const groupCodeFilters = useMemo(
    () =>
      passengerGroupDetails.map((r) => ({
        text: r.label,
        value: r.groupCode,
      })),
    [passengerGroupDetails],
  )
  const routeModeFilters = useMemo(
    () => [...new Set(data.topRoutes.map((r) => r.modeCode))].sort().map((code) => ({ text: code, value: code })),
    [data.topRoutes],
  )
  const routeCodeFilters = useMemo(
    () => [...new Set(data.topRoutes.map((r) => r.routeCode))].sort().map((code) => ({ text: code, value: code })),
    [data.topRoutes],
  )

  const filterSearchPlaceholder = t("dashboard.stats.filterSearch", { fallback: "Tìm trong danh sách" })

  const drillQuery: StaffAnalyticsQuery = useMemo(() => {
    if (drill?.kind === "route") {
      return { ...query, routeIds: [drill.routeId], passengerGroup: undefined }
    }
    if (drill?.kind === "group") {
      return { ...query, passengerGroup: drill.groupCode, routeIds: undefined }
    }
    return query
  }, [drill, query])

  const drillTitle =
    drill?.kind === "group"
      ? t("dashboard.stats.passengerGroupJourneysTitle", { group: drill.label, fallback: "Chuyến đi — {{group}}" })
      : drill?.kind === "route"
        ? t("dashboard.stats.routeJourneysTitle", { route: drill.routeCode, fallback: "Chuyến đi — {{route}}" })
        : ""

  const drillSubtitle =
    drill == null
      ? null
      : t("dashboard.stats.drillJourneyHint", {
          count: drill.rides.toLocaleString("vi-VN"),
          fallback: "{{count}} chuyến đã xong trong kỳ. Chọn một dòng để xem chi tiết quẹt và cước.",
        })

  const modeColumns: ColumnsType<OverviewModeDetailRow> = useMemo(
    () => [
      {
        title: t("dashboard.stats.col.mode", { fallback: "Phương tiện" }),
        key: "modeCode",
        filters: modeCodeFilters,
        filterMultiple: true,
        filterSearch: true,
        onFilter: (value, row) => row.modeCode === value,
        sorter: (a, b) => a.modeName.localeCompare(b.modeName, "vi"),
        ...resizableColumnProps(modeWidths.widths.mode, modeWidths.setWidth("mode")),
        render: (_, row) => (
          <span className="inline-flex items-center gap-2">
            <span
              className="h-2.5 w-2.5 shrink-0 rounded-full"
              style={{ backgroundColor: MODE_COLORS[row.modeCode] ?? "var(--color-primary)" }}
              aria-hidden
            />
            {row.modeName}
          </span>
        ),
      },
      {
        title: t("dashboard.stats.col.rides", { fallback: "Chuyến đã xong" }),
        dataIndex: "rides",
        key: "rides",
        align: "right",
        sorter: (a, b) => a.rides - b.rides,
        render: (v: number) => v.toLocaleString("vi-VN"),
        ...resizableColumnProps(modeWidths.widths.rides, modeWidths.setWidth("rides")),
      },
      {
        title: t("dashboard.stats.modeShareColRideShare", { fallback: "Tỷ trọng chuyến" }),
        dataIndex: "ridePct",
        key: "ridePct",
        align: "right",
        sorter: (a, b) => a.ridePct - b.ridePct,
        render: (v: number) => `${v.toLocaleString("vi-VN")}%`,
        ...resizableColumnProps(modeWidths.widths.share, modeWidths.setWidth("share")),
      },
    ],
    [modeCodeFilters, modeWidths, t],
  )

  const groupColumns: ColumnsType<OverviewPassengerGroupRow> = useMemo(
    () => [
      {
        title: t("dashboard.stats.col.ordinal", { fallback: "TT" }),
        key: "ordinal",
        width: groupWidths.widths.ordinal,
        render: (_, __, index) => (index + 1).toLocaleString("vi-VN"),
      },
      {
        title: t("dashboard.stats.col.passengerGroup", { fallback: "Nhóm" }),
        key: "groupCode",
        filters: groupCodeFilters,
        filterMultiple: true,
        filterSearch: true,
        onFilter: (value, row) => row.groupCode === value,
        sorter: (a, b) => a.label.localeCompare(b.label, "vi"),
        ...resizableColumnProps(groupWidths.widths.group, groupWidths.setWidth("group")),
        render: (_, row) => (
          <span className="inline-flex items-center gap-2">
            <span
              className="h-2.5 w-2.5 shrink-0 rounded-full"
              style={{ backgroundColor: PASSENGER_GROUP_COLORS[row.groupCode] ?? "var(--color-primary)" }}
              aria-hidden
            />
            {row.label}
          </span>
        ),
      },
      {
        title: t("dashboard.stats.col.rides", { fallback: "Chuyến đã xong" }),
        dataIndex: "rides",
        key: "rides",
        align: "right",
        sorter: (a, b) => a.rides - b.rides,
        render: (v: number) => v.toLocaleString("vi-VN"),
        ...resizableColumnProps(groupWidths.widths.rides, groupWidths.setWidth("rides")),
      },
      {
        title: t("dashboard.stats.modeShareColRideShare", { fallback: "Tỷ trọng chuyến" }),
        dataIndex: "ridePct",
        key: "ridePct",
        align: "right",
        sorter: (a, b) => a.ridePct - b.ridePct,
        render: (v: number) => `${v.toLocaleString("vi-VN")}%`,
        ...resizableColumnProps(groupWidths.widths.share, groupWidths.setWidth("share")),
      },
    ],
    [groupCodeFilters, groupWidths, t],
  )

  const routeColumns: ColumnsType<StaffAnalytics["topRoutes"][number]> = useMemo(
    () => [
      {
        title: t("dashboard.stats.col.ordinal", { fallback: "TT" }),
        key: "ordinal",
        width: routeWidths.widths.ordinal,
        render: (_, __, index) => (index + 1).toLocaleString("vi-VN"),
      },
      {
        title: t("dashboard.stats.col.route", { fallback: "Tuyến" }),
        key: "route",
        filters: [...routeModeFilters, ...routeCodeFilters],
        filterMultiple: true,
        filterSearch: true,
        onFilter: (value, row) => row.modeCode === value || row.routeCode === value,
        sorter: (a, b) => a.routeCode.localeCompare(b.routeCode, "vi"),
        ...resizableColumnProps(routeWidths.widths.route, routeWidths.setWidth("route")),
        render: (_, row) => (
          <span>
            <Tag color={row.modeCode === "METRO" ? "green" : "gold"} className="mr-1">
              {row.modeCode}
            </Tag>
            {row.routeCode}
            <span className="ml-1 text-text-muted">{row.routeName}</span>
          </span>
        ),
      },
      {
        title: t("dashboard.stats.col.rides", { fallback: "Số chuyến" }),
        dataIndex: "rides",
        key: "rides",
        align: "right",
        sorter: (a, b) => a.rides - b.rides,
        render: (v: number) => v.toLocaleString("vi-VN"),
        ...resizableColumnProps(routeWidths.widths.rides, routeWidths.setWidth("rides")),
      },
    ],
    [routeCodeFilters, routeModeFilters, routeWidths, t],
  )

  const tableLocale = {
    emptyText: <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />,
    filterSearchPlaceholder,
  }

  return (
    <div className="flex flex-col gap-4">
      <StatsPanel
        title={t("dashboard.stats.trendPassengers", { fallback: "Lượt khách theo thời gian" })}
        hint={
          data.granularity === "HOUR"
            ? t("dashboard.stats.trendHour", { fallback: "Theo giờ trong ngày, lượt lên và lượt xuống được chấp nhận" })
            : t("dashboard.stats.trendDay", { fallback: "Theo ngày, lượt lên và lượt xuống được chấp nhận" })
        }
      >
        {trend.length === 0 ? (
          <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
        ) : (
          <div className="h-64 w-full" role="img" aria-label={t("dashboard.stats.trendPassengers", { fallback: "Lượt khách theo thời gian" })}>
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={trend}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="label" tick={{ fontSize: 11 }} interval="preserveStartEnd" />
                <YAxis tick={{ fontSize: 11 }} width={48} allowDecimals={false} />
                <Tooltip itemSorter="dataKey" />
                <Legend itemSorter="dataKey" iconType="plainline" iconSize={22} />
                <Line
                  type="monotone"
                  dataKey="tapIn"
                  name={t("dashboard.stats.kpi.passengers", { fallback: "Lượt khách (quẹt lên)" })}
                  stroke="var(--color-primary)"
                  strokeWidth={2}
                  dot={trend.length === 1 ? { r: 5, fill: "var(--color-primary)" } : false}
                  activeDot={{ r: 6 }}
                />
                <Line
                  type="monotone"
                  dataKey="tapOut"
                  name={t("dashboard.stats.kpi.alightings", { fallback: "Lượt khách (quẹt xuống)" })}
                  stroke="var(--color-info)"
                  strokeWidth={2}
                  strokeDasharray="6 3"
                  dot={trend.length === 1 ? { r: 3, fill: "var(--color-info)", stroke: "var(--color-surface)" } : false}
                  activeDot={{ r: 3, strokeWidth: 1 }}
                />
              </LineChart>
            </ResponsiveContainer>
          </div>
        )}
      </StatsPanel>

      <StatsPanel
        title={
          showModeShare
            ? t("dashboard.stats.modeShareTitle", { fallback: "Tỷ trọng lượt khách theo phương tiện" })
            : t("dashboard.stats.kpi.completed", { fallback: "Chuyến hoàn tất" })
        }
        hint={showModeShare ? t("dashboard.stats.byModeHint", { fallback: "Số chuyến hoàn tất theo phương tiện" }) : undefined}
      >
        {totalRides === 0 ? (
          <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
        ) : (
          <div className="flex flex-col gap-4">
            <div className={showModeShare ? "grid grid-cols-1 gap-4 lg:grid-cols-2" : undefined}>
              {showModeShare ? (
                <div className="flex min-w-0 flex-col">
                  <p className="m-0 mb-2 text-center text-xs font-semibold text-text-muted sm:text-left">
                    {t("dashboard.stats.modeShareRidesChart", { fallback: "Tỷ trọng chuyến hoàn tất" })}
                  </p>
                  <div className="h-56 w-full" role="img" aria-label={t("dashboard.stats.modeShareRidesChart", { fallback: "Tỷ trọng chuyến hoàn tất" })}>
                    <ResponsiveContainer width="100%" height="100%">
                      <PieChart>
                        <Pie data={modeShare} dataKey="value" nameKey="name" innerRadius={48} outerRadius={76} paddingAngle={2}>
                          {modeShare.map((entry) => (
                            <Cell key={entry.code} fill={MODE_COLORS[entry.code] ?? "var(--color-primary)"} />
                          ))}
                        </Pie>
                        <Tooltip formatter={(value) => pieTooltipWithShare(Number(value), totalRides)} />
                        <Legend />
                      </PieChart>
                    </ResponsiveContainer>
                  </div>
                </div>
              ) : null}

              <div className="flex min-w-0 flex-col">
                <p className="m-0 mb-2 text-center text-xs font-semibold text-text-muted sm:text-left">
                  {t("dashboard.stats.passengerGroupChart", { fallback: "Tỷ trọng theo đối tượng hành khách" })}
                </p>
                {passengerGroups.length === 0 || totalGroupRides === 0 ? (
                  <Empty className="my-6" description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
                ) : (
                  <div className="h-56 w-full" role="img" aria-label={t("dashboard.stats.passengerGroupChart", { fallback: "Tỷ trọng theo đối tượng hành khách" })}>
                    <ResponsiveContainer width="100%" height="100%">
                      <PieChart>
                        <Pie data={passengerGroups} dataKey="value" nameKey="name" innerRadius={48} outerRadius={76} paddingAngle={2}>
                          {passengerGroups.map((entry) => (
                            <Cell key={entry.code} fill={PASSENGER_GROUP_COLORS[entry.code] ?? "var(--color-primary)"} />
                          ))}
                        </Pie>
                        <Tooltip formatter={(value) => pieTooltipWithShare(Number(value), totalGroupRides)} />
                        <Legend />
                      </PieChart>
                    </ResponsiveContainer>
                  </div>
                )}
              </div>
            </div>

            {showModeShare ? (
              <section aria-labelledby="mode-share-detail-heading">
                <h4 id="mode-share-detail-heading" className="m-0 mb-2 text-xs font-semibold text-text-muted">
                  {t("dashboard.stats.modeShareDetailTitle", { fallback: "Chi tiết theo phương tiện" })}
                </h4>
                <Table
                  size="small"
                  rowKey="modeCode"
                  pagination={false}
                  dataSource={modeDetails}
                  columns={modeColumns}
                  locale={tableLocale}
                  scroll={{ x: modeWidths.scrollX }}
                  summary={() =>
                    modeDetails.length > 0 ? (
                      <Table.Summary.Row>
                        <Table.Summary.Cell index={0}>{t("dashboard.stats.revenueTrendTotal", { fallback: "Tổng" })}</Table.Summary.Cell>
                        <Table.Summary.Cell index={1} align="right">
                          {totalRides.toLocaleString("vi-VN")}
                        </Table.Summary.Cell>
                        <Table.Summary.Cell index={2} align="right">
                          100%
                        </Table.Summary.Cell>
                      </Table.Summary.Row>
                    ) : null
                  }
                  {...modeWidths.tableLayout}
                />
              </section>
            ) : null}

            {passengerGroupDetails.length > 0 && totalGroupRides > 0 ? (
              <section aria-labelledby="passenger-group-detail-heading">
                <h4 id="passenger-group-detail-heading" className="m-0 mb-2 text-xs font-semibold text-text-muted">
                  {t("dashboard.stats.passengerGroupDetailTitle", { fallback: "Chi tiết theo đối tượng hành khách" })}
                </h4>
                <p className="m-0 mb-2 text-xs text-text-muted">
                  {t("dashboard.stats.passengerGroupHint", {
                    fallback:
                      "Chỉ đối tượng hành khách (ưu tiên/miễn đã duyệt, hoặc từ đủ 60 tuổi theo ngày sinh). Còn lại gộp Khách thường.",
                  })}
                </p>
                <p className="m-0 mb-2 text-xs text-text-muted">
                  {t("dashboard.stats.passengerGroupDrillHint", {
                    fallback: "Chọn một nhóm để xem danh sách chuyến, rồi chọn chuyến để xem quẹt và cước.",
                  })}
                </p>
                <Table
                  size="small"
                  rowKey="groupCode"
                  pagination={false}
                  dataSource={passengerGroupDetails}
                  columns={groupColumns}
                  locale={tableLocale}
                  scroll={{ x: groupWidths.scrollX }}
                  onRow={(row) => ({
                    className: "cursor-pointer",
                    onClick: () => setDrill({ kind: "group", groupCode: row.groupCode, label: row.label, rides: row.rides }),
                  })}
                  summary={() =>
                    passengerGroupDetails.length > 0 ? (
                      <Table.Summary.Row>
                        <Table.Summary.Cell index={0} />
                        <Table.Summary.Cell index={1}>{t("dashboard.stats.revenueTrendTotal", { fallback: "Tổng" })}</Table.Summary.Cell>
                        <Table.Summary.Cell index={2} align="right">
                          {totalGroupRides.toLocaleString("vi-VN")}
                        </Table.Summary.Cell>
                        <Table.Summary.Cell index={3} align="right">
                          100%
                        </Table.Summary.Cell>
                      </Table.Summary.Row>
                    ) : null
                  }
                  {...groupWidths.tableLayout}
                />
              </section>
            ) : null}
          </div>
        )}
      </StatsPanel>

      <StatsPanel
        title={t("dashboard.stats.byRoute", { fallback: "Tuyến đông khách nhất" })}
        hint={t("dashboard.stats.routeDrillHint", { fallback: "Chọn một tuyến để xem từng chuyến trong kỳ." })}
      >
        <Table
          size="small"
          rowKey="routeId"
          pagination={false}
          dataSource={data.topRoutes}
          columns={routeColumns}
          locale={tableLocale}
          scroll={{ x: routeWidths.scrollX }}
          onRow={(row) => ({
            className: "cursor-pointer",
            onClick: () =>
              setDrill({
                kind: "route",
                routeId: row.routeId,
                routeCode: row.routeCode,
                routeName: row.routeName,
                modeCode: row.modeCode,
                rides: row.rides,
              }),
          })}
          {...routeWidths.tableLayout}
        />
      </StatsPanel>

      <JourneyDrillModal
        open={drill != null}
        title={drillTitle}
        subtitle={drillSubtitle}
        query={drillQuery}
        passengerGroup={drill?.kind === "group" ? drill.groupCode : undefined}
        routeFilterLocked={drill?.kind === "route"}
        selectedRideId={selectedRideId}
        onClose={() => {
          setDrill(null)
          onCloseDrill?.()
        }}
        onOpenRide={onOpenRide}
      />
    </div>
  )
}
