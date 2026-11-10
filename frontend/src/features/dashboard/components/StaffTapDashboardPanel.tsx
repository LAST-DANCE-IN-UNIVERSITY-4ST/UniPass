"use client"

import { useCallback, useEffect, useMemo, useState } from "react"
import {
  ArrowDownOutlined,
  ArrowUpOutlined,
  BarChartOutlined,
  ClockCircleOutlined,
  FireOutlined,
  RiseOutlined,
  SearchOutlined,
  StopOutlined,
} from "@ant-design/icons"
import { Alert, Button, Card, Col, DatePicker, Empty, Row, Segmented, Space, Spin, Statistic, Tag } from "antd"
import type { Dayjs } from "dayjs"
import dayjs from "dayjs"
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { useAuthStore } from "../../../stores/authStore"
import { resolveGateNetwork } from "../../gate/lib/routesForStaffOrg"
import { getStaffTapStats, type StaffTapModeFilter } from "../../../services/dashboardService"
import type { StaffTapDashboard } from "../../../types/dashboard"

function initialModeForUser(user: {
  organizationType?: string | null
  organizationCode?: string | null
  email?: string | null
} | null): StaffTapModeFilter {
  const network = resolveGateNetwork(user)
  if (network === "BUS") return "BUS"
  if (network === "METRO") return "METRO"
  return "ALL"
}

const { RangePicker } = DatePicker

const CHART_GREEN = "#07965f"
const CHART_BLUE = "#1686d9"
const CHART_AMBER = "#d97706"
const CHART_TEAL = "#0d9488"
const MODE_COLORS = [CHART_GREEN, CHART_BLUE, CHART_AMBER, CHART_TEAL, "#64748b"]

type PresetKey = "today" | "7" | "14" | "30" | "month" | "custom"

function formatDayLabel(iso: string) {
  const d = new Date(`${iso}T00:00:00`)
  return d.toLocaleDateString("vi-VN", { day: "2-digit", month: "2-digit" })
}

function formatRangeLabel(from: string, to: string) {
  return `${formatDayLabel(from)} – ${formatDayLabel(to)}`
}

function rangeForPreset(preset: Exclude<PresetKey, "custom">): [Dayjs, Dayjs] {
  const today = dayjs().startOf("day")
  switch (preset) {
    case "today":
      return [today, today]
    case "7":
      return [today.subtract(6, "day"), today]
    case "14":
      return [today.subtract(13, "day"), today]
    case "30":
      return [today.subtract(29, "day"), today]
    case "month":
      return [today.startOf("month"), today]
    default:
      return [today.subtract(13, "day"), today]
  }
}

export function StaffTapDashboardPanel() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const [preset, setPreset] = useState<PresetKey>("14")
  const [modeFilter, setModeFilter] = useState<StaffTapModeFilter>(() => initialModeForUser(user))
  const [modeFilterAllowed, setModeFilterAllowed] = useState(() => initialModeForUser(user) === "ALL")
  const [draftRange, setDraftRange] = useState<[Dayjs, Dayjs] | null>(() => rangeForPreset("14"))
  const [appliedFrom, setAppliedFrom] = useState(() => rangeForPreset("14")[0].format("YYYY-MM-DD"))
  const [appliedTo, setAppliedTo] = useState(() => rangeForPreset("14")[1].format("YYYY-MM-DD"))
  const [data, setData] = useState<StaffTapDashboard | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [forbidden, setForbidden] = useState(false)
  const [filterError, setFilterError] = useState<string | null>(null)

  const loadStats = useCallback(
    async (from: string, to: string, mode: StaffTapModeFilter) => {
      setLoading(true)
      setError(null)
      setForbidden(false)
      try {
        const next = await getStaffTapStats({ from, to, mode })
        setData(next)
        setModeFilterAllowed(Boolean(next.modeFilterAllowed))
        if (!next.modeFilterAllowed && (next.scopeCode === "BUS" || next.scopeCode === "METRO")) {
          setModeFilter(next.scopeCode)
        }
        setAppliedFrom(next.fromDate ?? from)
        setAppliedTo(next.toDate ?? to)
      } catch (err) {
        if (err instanceof ApiError && err.status === 403) {
          setForbidden(true)
          setData(null)
          return
        }
        setError(
          err instanceof ApiError
            ? err.message
            : t("dashboard.statsLoadError", { fallback: "Không tải được thống kê quẹt thẻ." }),
        )
      } finally {
        setLoading(false)
      }
    },
    [t],
  )

  useEffect(() => {
    void loadStats(appliedFrom, appliedTo, modeFilter)
    // initial load only
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const applyRange = (from: Dayjs, to: Dayjs, mode: StaffTapModeFilter = modeFilter) => {
    if (to.isBefore(from, "day")) {
      setFilterError(t("dashboard.filterInvalidRange", { fallback: "Ngày kết thúc phải sau hoặc bằng ngày bắt đầu." }))
      return
    }
    if (to.diff(from, "day") + 1 > 90) {
      setFilterError(t("dashboard.filterMaxDays", { fallback: "Khoảng lọc tối đa 90 ngày." }))
      return
    }
    if (to.isAfter(dayjs(), "day")) {
      setFilterError(t("dashboard.filterFuture", { fallback: "Không chọn ngày trong tương lai." }))
      return
    }
    setFilterError(null)
    const fromIso = from.format("YYYY-MM-DD")
    const toIso = to.format("YYYY-MM-DD")
    setAppliedFrom(fromIso)
    setAppliedTo(toIso)
    void loadStats(fromIso, toIso, mode)
  }

  const onModeChange = (value: string | number) => {
    const next = String(value) as StaffTapModeFilter
    setModeFilter(next)
    const range = draftRange ?? rangeForPreset(preset === "custom" ? "14" : preset)
    applyRange(range[0], range[1], next)
  }

  const onPresetChange = (value: string | number) => {
    const key = String(value) as PresetKey
    setPreset(key)
    if (key === "custom") {
      return
    }
    const next = rangeForPreset(key)
    setDraftRange(next)
    applyRange(next[0], next[1])
  }

  const dailyChart = useMemo(
    () =>
      (data?.daily ?? []).map((row) => ({
        ...row,
        label: formatDayLabel(row.date),
      })),
    [data],
  )

  const hourlyChart = useMemo(
    () =>
      (data?.hourly ?? []).map((row) => ({
        ...row,
        label: `${String(row.hour).padStart(2, "0")}h`,
      })),
    [data],
  )

  const routeChart = useMemo(
    () =>
      (data?.topRoutes ?? []).map((row) => ({
        ...row,
        label: row.routeCode,
      })),
    [data],
  )

  const modeChart = useMemo(
    () =>
      (data?.byMode ?? []).map((row) => ({
        name: row.modeName || row.modeCode,
        value: row.rideCount,
      })),
    [data],
  )

  const periodLabel = data
    ? formatRangeLabel(data.fromDate ?? appliedFrom, data.toDate ?? appliedTo)
    : formatRangeLabel(appliedFrom, appliedTo)

  if (forbidden) {
    return null
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex flex-wrap items-center gap-2">
            <h3 className="m-0 text-sm font-bold text-text">
              {t("dashboard.statsTitle", { fallback: "Theo dõi quẹt thẻ hành khách" })}
            </h3>
            {data?.scopeLabel ? (
              <Tag color={data.scopeCode === "METRO" ? "blue" : data.scopeCode === "BUS" ? "green" : "default"}>
                {data.scopeLabel}
              </Tag>
            ) : null}
          </div>
          <p className="m-0 mt-1 text-xs text-text-muted">
            {data?.scopeCode === "BUS" || (!modeFilterAllowed && modeFilter === "BUS")
              ? t("dashboard.statsSubtitleBus", {
                  fallback: "Chỉ số liệu xe buýt (tổ chức của bạn). Không gồm metro.",
                })
              : data?.scopeCode === "METRO" || (!modeFilterAllowed && modeFilter === "METRO")
                ? t("dashboard.statsSubtitleMetro", {
                    fallback: "Chỉ số liệu metro (tổ chức của bạn). Không gồm xe buýt.",
                  })
                : t("dashboard.statsSubtitle", {
                    fallback: "Tap-in / tap-out, chuyến mở, tuyến và khung giờ đông khách (bus + metro).",
                  })}
          </p>
        </div>
      </div>

      <Card className="border-border shadow-sm" size="small">
        <div className="flex flex-col gap-3">
          {modeFilterAllowed ? (
            <>
              <div className="text-xs font-semibold text-text">
                {t("dashboard.filterModeTitle", { fallback: "Loại phương tiện" })}
              </div>
              <Segmented
                value={modeFilter}
                onChange={onModeChange}
                options={[
                  { value: "ALL", label: t("dashboard.modeAll", { fallback: "Cả hai" }) },
                  { value: "BUS", label: t("dashboard.modeBus", { fallback: "Xe buýt" }) },
                  { value: "METRO", label: t("dashboard.modeMetro", { fallback: "Metro" }) },
                ]}
              />
            </>
          ) : null}
          <div className="text-xs font-semibold text-text">
            {t("dashboard.filterTitle", { fallback: "Bộ lọc thời gian cho biểu đồ" })}
          </div>
          <Segmented
            value={preset}
            onChange={onPresetChange}
            options={[
              { value: "today", label: t("dashboard.presetToday", { fallback: "Hôm nay" }) },
              { value: "7", label: t("dashboard.days7", { fallback: "7 ngày" }) },
              { value: "14", label: t("dashboard.days14", { fallback: "14 ngày" }) },
              { value: "30", label: t("dashboard.days30", { fallback: "30 ngày" }) },
              { value: "month", label: t("dashboard.presetMonth", { fallback: "Tháng này" }) },
              { value: "custom", label: t("dashboard.presetCustom", { fallback: "Tùy chọn" }) },
            ]}
          />
          <Space wrap size="middle" className="w-full">
            <RangePicker
              value={draftRange}
              allowClear={false}
              format="DD/MM/YYYY"
              disabledDate={(current) => Boolean(current && current.isAfter(dayjs(), "day"))}
              onChange={(values) => {
                setPreset("custom")
                if (values?.[0] && values?.[1]) {
                  setDraftRange([values[0].startOf("day"), values[1].startOf("day")])
                }
              }}
              className="min-w-[260px]"
            />
            <Button
              type="primary"
              icon={<SearchOutlined />}
              loading={loading}
              onClick={() => {
                if (!draftRange?.[0] || !draftRange?.[1]) {
                  setFilterError(t("dashboard.filterRequired", { fallback: "Chọn khoảng ngày để xem biểu đồ." }))
                  return
                }
                applyRange(draftRange[0], draftRange[1])
              }}
            >
              {t("dashboard.filterApply", { fallback: "Áp dụng" })}
            </Button>
            <Tag className="!m-0">
              {t("dashboard.filterApplied", {
                range: periodLabel,
                fallback: "Đang xem: {{range}}",
              })}
            </Tag>
          </Space>
          {filterError ? <Alert type="warning" showIcon message={filterError} /> : null}
        </div>
      </Card>

      {error ? <Alert type="error" showIcon message={error} /> : null}

      <Spin spinning={loading}>
        {!data && !loading && !error ? (
          <Empty description={t("dashboard.statsEmpty", { fallback: "Chưa có dữ liệu quẹt thẻ." })} />
        ) : null}

        {data ? (
          <div className="space-y-4">
            <Row gutter={[12, 12]}>
              <Col xs={12} sm={8} lg={4}>
                <Card className="border-border shadow-sm" size="small">
                  <Statistic
                    title={t("dashboard.kpiTapInPeriod", { fallback: "Tap-in trong kỳ" })}
                    value={data.today.tapIn}
                    prefix={<ArrowDownOutlined className="text-emerald-600" />}
                    valueStyle={{ color: CHART_GREEN, fontSize: 22 }}
                  />
                </Card>
              </Col>
              <Col xs={12} sm={8} lg={4}>
                <Card className="border-border shadow-sm" size="small">
                  <Statistic
                    title={t("dashboard.kpiTapOutPeriod", { fallback: "Tap-out trong kỳ" })}
                    value={data.today.tapOut}
                    prefix={<ArrowUpOutlined className="text-sky-600" />}
                    valueStyle={{ color: CHART_BLUE, fontSize: 22 }}
                  />
                </Card>
              </Col>
              <Col xs={12} sm={8} lg={4}>
                <Card className="border-border shadow-sm" size="small">
                  <Statistic
                    title={t("dashboard.kpiOpenPeriod", { fallback: "Chuyến đang mở" })}
                    value={data.today.ridesOpen}
                    prefix={<RiseOutlined className="text-amber-600" />}
                    valueStyle={{ color: CHART_AMBER, fontSize: 22 }}
                  />
                </Card>
              </Col>
              <Col xs={12} sm={8} lg={4}>
                <Card className="border-border shadow-sm" size="small">
                  <Statistic
                    title={t("dashboard.kpiCompletedPeriod", { fallback: "Chuyến hoàn tất" })}
                    value={data.today.ridesCompleted}
                    valueStyle={{ fontSize: 22 }}
                  />
                </Card>
              </Col>
              <Col xs={12} sm={8} lg={4}>
                <Card className="border-border shadow-sm" size="small">
                  <Statistic
                    title={t("dashboard.kpiDeniedPeriod", { fallback: "Từ chối quẹt" })}
                    value={data.today.tapDenied}
                    prefix={<StopOutlined className="text-rose-500" />}
                    valueStyle={{ color: "#e11d48", fontSize: 22 }}
                  />
                </Card>
              </Col>
              <Col xs={12} sm={8} lg={4}>
                <Card className="border-border shadow-sm" size="small">
                  <Statistic
                    title={t("dashboard.kpiRidesPeriod", { fallback: "Tổng chuyến trong kỳ" })}
                    value={data.today.ridesTotal}
                    valueStyle={{ fontSize: 22 }}
                  />
                </Card>
              </Col>
            </Row>

            <Row gutter={[12, 12]}>
              <Col xs={24} md={8}>
                <Card className="h-full border-border shadow-sm" size="small">
                  <div className="mb-2 flex items-center gap-2 text-xs font-semibold text-text-muted">
                    <FireOutlined className="text-amber-500" />
                    {t("dashboard.highlightBusiestDay", { fallback: "Ngày đông nhất" })}
                  </div>
                  <div className="text-lg font-bold text-text">
                    {data.highlights.busiestDay ? formatDayLabel(data.highlights.busiestDay) : "—"}
                  </div>
                  <div className="text-xs text-text-muted">
                    {t("dashboard.highlightRides", {
                      count: data.highlights.busiestDayRides,
                      fallback: "{{count}} chuyến",
                    })}
                  </div>
                </Card>
              </Col>
              <Col xs={24} md={8}>
                <Card className="h-full border-border shadow-sm" size="small">
                  <div className="mb-2 flex items-center gap-2 text-xs font-semibold text-text-muted">
                    <BarChartOutlined className="text-emerald-600" />
                    {t("dashboard.highlightBusiestRoute", { fallback: "Tuyến đi nhiều nhất" })}
                  </div>
                  <div className="text-lg font-bold text-text">{data.highlights.busiestRouteCode ?? "—"}</div>
                  <div className="truncate text-xs text-text-muted">
                    {data.highlights.busiestRouteName ?? ""}
                    {data.highlights.busiestRouteRides > 0
                      ? ` · ${data.highlights.busiestRouteRides} ${t("dashboard.ridesUnit", { fallback: "chuyến" })}`
                      : ""}
                  </div>
                </Card>
              </Col>
              <Col xs={24} md={8}>
                <Card className="h-full border-border shadow-sm" size="small">
                  <div className="mb-2 flex items-center gap-2 text-xs font-semibold text-text-muted">
                    <ClockCircleOutlined className="text-sky-600" />
                    {t("dashboard.highlightPeakHourPeriod", { fallback: "Giờ cao điểm trong kỳ" })}
                  </div>
                  <div className="text-lg font-bold text-text">
                    {data.highlights.peakHour != null
                      ? `${String(data.highlights.peakHour).padStart(2, "0")}:00`
                      : "—"}
                  </div>
                  <div className="text-xs text-text-muted">
                    {t("dashboard.highlightTaps", {
                      count: data.highlights.peakHourTaps,
                      fallback: "{{count}} lượt quẹt",
                    })}
                  </div>
                </Card>
              </Col>
            </Row>

            <Row gutter={[12, 12]}>
              <Col xs={24} xl={14}>
                <Card
                  className="border-border shadow-sm"
                  size="small"
                  title={t("dashboard.chartDailyRange", {
                    range: periodLabel,
                    fallback: "Tap-in / tap-out · {{range}}",
                  })}
                >
                  {dailyChart.every((d) => d.tapIn === 0 && d.tapOut === 0 && d.rides === 0) ? (
                    <Empty
                      image={Empty.PRESENTED_IMAGE_SIMPLE}
                      description={t("dashboard.statsEmpty", { fallback: "Chưa có dữ liệu quẹt thẻ." })}
                    />
                  ) : (
                    <div className="h-72 w-full">
                      <ResponsiveContainer width="100%" height="100%">
                        <AreaChart data={dailyChart} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
                          <defs>
                            <linearGradient id="tapInFill" x1="0" y1="0" x2="0" y2="1">
                              <stop offset="5%" stopColor={CHART_GREEN} stopOpacity={0.35} />
                              <stop offset="95%" stopColor={CHART_GREEN} stopOpacity={0.02} />
                            </linearGradient>
                            <linearGradient id="tapOutFill" x1="0" y1="0" x2="0" y2="1">
                              <stop offset="5%" stopColor={CHART_BLUE} stopOpacity={0.3} />
                              <stop offset="95%" stopColor={CHART_BLUE} stopOpacity={0.02} />
                            </linearGradient>
                          </defs>
                          <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                          <XAxis dataKey="label" tick={{ fontSize: 11 }} />
                          <YAxis allowDecimals={false} tick={{ fontSize: 11 }} width={36} />
                          <Tooltip />
                          <Legend />
                          <Area
                            type="monotone"
                            dataKey="tapIn"
                            name={t("dashboard.seriesTapIn", { fallback: "Tap-in" })}
                            stroke={CHART_GREEN}
                            fill="url(#tapInFill)"
                            strokeWidth={2}
                          />
                          <Area
                            type="monotone"
                            dataKey="tapOut"
                            name={t("dashboard.seriesTapOut", { fallback: "Tap-out" })}
                            stroke={CHART_BLUE}
                            fill="url(#tapOutFill)"
                            strokeWidth={2}
                          />
                          <Area
                            type="monotone"
                            dataKey="rides"
                            name={t("dashboard.seriesRides", { fallback: "Chuyến" })}
                            stroke={CHART_AMBER}
                            fill="transparent"
                            strokeWidth={2}
                            strokeDasharray="4 4"
                          />
                        </AreaChart>
                      </ResponsiveContainer>
                    </div>
                  )}
                </Card>
              </Col>
              <Col xs={24} xl={10}>
                <Card
                  className="border-border shadow-sm"
                  size="small"
                  title={t("dashboard.chartHourlyRange", {
                    range: periodLabel,
                    fallback: "Phân bố quẹt theo giờ · {{range}}",
                  })}
                >
                  <div className="h-72 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={hourlyChart} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
                        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                        <XAxis dataKey="label" interval={2} tick={{ fontSize: 10 }} />
                        <YAxis allowDecimals={false} tick={{ fontSize: 11 }} width={32} />
                        <Tooltip />
                        <Bar
                          dataKey="tapCount"
                          name={t("dashboard.seriesTaps", { fallback: "Lượt quẹt" })}
                          fill={CHART_TEAL}
                          radius={[4, 4, 0, 0]}
                        />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                </Card>
              </Col>
            </Row>

            <Row gutter={[12, 12]}>
              <Col xs={24} lg={14}>
                <Card
                  className="border-border shadow-sm"
                  size="small"
                  title={t("dashboard.chartTopRoutesRange", {
                    range: periodLabel,
                    fallback: "Top tuyến theo số chuyến · {{range}}",
                  })}
                >
                  {routeChart.length === 0 ? (
                    <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} />
                  ) : (
                    <div className="h-80 w-full">
                      <ResponsiveContainer width="100%" height="100%">
                        <BarChart
                          layout="vertical"
                          data={routeChart}
                          margin={{ top: 8, right: 16, left: 8, bottom: 8 }}
                        >
                          <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                          <XAxis type="number" allowDecimals={false} tick={{ fontSize: 11 }} />
                          <YAxis type="category" dataKey="label" width={72} tick={{ fontSize: 11 }} />
                          <Tooltip
                            formatter={(value) => [value, t("dashboard.seriesRides", { fallback: "Chuyến" })]}
                            labelFormatter={(_, payload) => {
                              const row = payload?.[0]?.payload as
                                | { routeName?: string; routeCode?: string }
                                | undefined
                              return row ? `${row.routeCode} — ${row.routeName}` : ""
                            }}
                          />
                          <Bar dataKey="rideCount" fill={CHART_GREEN} radius={[0, 4, 4, 0]} />
                        </BarChart>
                      </ResponsiveContainer>
                    </div>
                  )}
                </Card>
              </Col>
              <Col xs={24} lg={10}>
                <Card
                  className="border-border shadow-sm"
                  size="small"
                  title={t("dashboard.chartByModeRange", {
                    range: periodLabel,
                    fallback: "Tỷ lệ chuyến theo loại hình · {{range}}",
                  })}
                >
                  {modeChart.length === 0 || modeChart.every((m) => m.value === 0) ? (
                    <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} />
                  ) : (
                    <div className="flex h-80 flex-col items-center justify-center gap-3">
                      <div className="h-56 w-full">
                        <ResponsiveContainer width="100%" height="100%">
                          <PieChart>
                            <Pie
                              data={modeChart}
                              dataKey="value"
                              nameKey="name"
                              innerRadius={55}
                              outerRadius={85}
                              paddingAngle={2}
                            >
                              {modeChart.map((entry, index) => (
                                <Cell key={entry.name} fill={MODE_COLORS[index % MODE_COLORS.length]} />
                              ))}
                            </Pie>
                            <Tooltip />
                            <Legend />
                          </PieChart>
                        </ResponsiveContainer>
                      </div>
                      <div className="flex flex-wrap justify-center gap-2">
                        {data.byMode.map((mode, index) => (
                          <Tag
                            key={mode.modeCode}
                            color={MODE_COLORS[index % MODE_COLORS.length]}
                            className="!m-0"
                          >
                            {mode.modeName}: {mode.rideCount}
                          </Tag>
                        ))}
                      </div>
                    </div>
                  )}
                </Card>
              </Col>
            </Row>
          </div>
        ) : null}
      </Spin>
    </div>
  )
}
