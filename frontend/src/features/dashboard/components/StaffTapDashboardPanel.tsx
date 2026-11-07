"use client"

import { useEffect, useMemo, useState } from "react"
import {
  ArrowDownOutlined,
  ArrowUpOutlined,
  BarChartOutlined,
  ClockCircleOutlined,
  FireOutlined,
  RiseOutlined,
  StopOutlined,
} from "@ant-design/icons"
import { Alert, Card, Col, Empty, Row, Select, Spin, Statistic, Tag } from "antd"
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
import { getStaffTapStats } from "../../../services/dashboardService"
import type { StaffTapDashboard } from "../../../types/dashboard"

const CHART_GREEN = "#07965f"
const CHART_BLUE = "#1686d9"
const CHART_AMBER = "#d97706"
const CHART_TEAL = "#0d9488"
const MODE_COLORS = [CHART_GREEN, CHART_BLUE, CHART_AMBER, CHART_TEAL, "#64748b"]

function formatDayLabel(iso: string) {
  const d = new Date(`${iso}T00:00:00`)
  return d.toLocaleDateString("vi-VN", { day: "2-digit", month: "2-digit" })
}

export function StaffTapDashboardPanel() {
  const { t } = useTranslation()
  const [days, setDays] = useState(14)
  const [data, setData] = useState<StaffTapDashboard | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [forbidden, setForbidden] = useState(false)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      setForbidden(false)
      try {
        const next = await getStaffTapStats(days)
        if (!cancelled) setData(next)
      } catch (err) {
        if (cancelled) return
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
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [days, t])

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

  if (forbidden) {
    return null
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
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
            {data?.scopeCode === "BUS"
              ? t("dashboard.statsSubtitleBus", {
                  fallback: "Chỉ số liệu xe buýt (tổ chức của bạn). Không gồm metro.",
                })
              : data?.scopeCode === "METRO"
                ? t("dashboard.statsSubtitleMetro", {
                    fallback: "Chỉ số liệu metro (tổ chức của bạn). Không gồm xe buýt.",
                  })
                : t("dashboard.statsSubtitle", {
                    fallback: "Tap-in / tap-out, chuyến mở, tuyến và khung giờ đông khách (toàn mạng).",
                  })}
          </p>
        </div>
        <Select
          value={days}
          onChange={setDays}
          className="min-w-[9rem]"
          options={[
            { value: 7, label: t("dashboard.days7", { fallback: "7 ngày" }) },
            { value: 14, label: t("dashboard.days14", { fallback: "14 ngày" }) },
            { value: 30, label: t("dashboard.days30", { fallback: "30 ngày" }) },
          ]}
        />
      </div>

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
                    title={t("dashboard.kpiTapIn", { fallback: "Tap-in hôm nay" })}
                    value={data.today.tapIn}
                    prefix={<ArrowDownOutlined className="text-emerald-600" />}
                    valueStyle={{ color: CHART_GREEN, fontSize: 22 }}
                  />
                </Card>
              </Col>
              <Col xs={12} sm={8} lg={4}>
                <Card className="border-border shadow-sm" size="small">
                  <Statistic
                    title={t("dashboard.kpiTapOut", { fallback: "Tap-out hôm nay" })}
                    value={data.today.tapOut}
                    prefix={<ArrowUpOutlined className="text-sky-600" />}
                    valueStyle={{ color: CHART_BLUE, fontSize: 22 }}
                  />
                </Card>
              </Col>
              <Col xs={12} sm={8} lg={4}>
                <Card className="border-border shadow-sm" size="small">
                  <Statistic
                    title={t("dashboard.kpiOpen", { fallback: "Chuyến đang mở" })}
                    value={data.today.ridesOpen}
                    prefix={<RiseOutlined className="text-amber-600" />}
                    valueStyle={{ color: CHART_AMBER, fontSize: 22 }}
                  />
                </Card>
              </Col>
              <Col xs={12} sm={8} lg={4}>
                <Card className="border-border shadow-sm" size="small">
                  <Statistic
                    title={t("dashboard.kpiCompleted", { fallback: "Chuyến hoàn tất" })}
                    value={data.today.ridesCompleted}
                    valueStyle={{ fontSize: 22 }}
                  />
                </Card>
              </Col>
              <Col xs={12} sm={8} lg={4}>
                <Card className="border-border shadow-sm" size="small">
                  <Statistic
                    title={t("dashboard.kpiDenied", { fallback: "Từ chối quẹt" })}
                    value={data.today.tapDenied}
                    prefix={<StopOutlined className="text-rose-500" />}
                    valueStyle={{ color: "#e11d48", fontSize: 22 }}
                  />
                </Card>
              </Col>
              <Col xs={12} sm={8} lg={4}>
                <Card className="border-border shadow-sm" size="small">
                  <Statistic
                    title={t("dashboard.kpiRides", { fallback: "Tổng chuyến hôm nay" })}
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
                    {data.highlights.busiestDay
                      ? formatDayLabel(data.highlights.busiestDay)
                      : "—"}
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
                  <div className="text-lg font-bold text-text">
                    {data.highlights.busiestRouteCode ?? "—"}
                  </div>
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
                    {t("dashboard.highlightPeakHour", { fallback: "Giờ cao điểm hôm nay" })}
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
                  title={t("dashboard.chartDaily", {
                    days: data.days,
                    fallback: "Tap-in / tap-out {{days}} ngày gần nhất",
                  })}
                >
                  {dailyChart.every((d) => d.tapIn === 0 && d.tapOut === 0 && d.rides === 0) ? (
                    <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={t("dashboard.statsEmpty", { fallback: "Chưa có dữ liệu quẹt thẻ." })} />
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
                  title={t("dashboard.chartHourly", { fallback: "Phân bố quẹt theo giờ (hôm nay)" })}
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
                  title={t("dashboard.chartTopRoutes", {
                    days: data.days,
                    fallback: "Top tuyến theo số chuyến ({{days}} ngày)",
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
                              const row = payload?.[0]?.payload as { routeName?: string; routeCode?: string } | undefined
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
                  title={t("dashboard.chartByMode", {
                    days: data.days,
                    fallback: "Tỷ lệ chuyến theo loại hình ({{days}} ngày)",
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
