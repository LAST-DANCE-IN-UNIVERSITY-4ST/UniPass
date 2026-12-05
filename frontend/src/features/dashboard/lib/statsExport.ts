import type { Translate } from "../../../lib/i18n/i18nContext"
import type {
  StaffAnalytics,
  StaffException,
  StaffExceptionKind,
  StaffRouteShare,
  StaffJourney,
  StaffTapEvent,
} from "../../../types/dashboard"
import type { OperatorStatementSummary, SettlementRunDetail } from "../../../types/clearing"
import type { DashboardFilter } from "./dashboardFilter"
import { downloadCsv, toCsv } from "./csv"
import { exportDocument, exportTable, type DocumentExportPayload, type TableExportPayload } from "./tableExport"
import { formatWhen } from "./dashboardFormat"
import { formatVnd } from "../../gate/lib/formatVnd"
import { faultyJourneyCount, intermodalPairRides, intermodalPercent, passengerCount } from "./statsMetrics"

const EXCEPTION_KIND_FALLBACK: Record<StaffExceptionKind, string> = {
  TAP_DENIED: "Quẹt bị từ chối",
  RIDE_OVERDUE: "Quá hạn chưa quẹt xuống",
  RIDE_EXIT_INFERRED: "Hệ thống tự đóng chuyến",
  FRAUD_ALERT: "Cảnh báo gian lận",
}

type ExportPeriod = { readonly from: string; readonly to: string }

function periodSlug(period: ExportPeriod): string {
  return `${period.from}_${period.to}`
}

function exceptionKindLabel(kind: StaffExceptionKind, t: Translate): string {
  return t(`dashboard.stats.kind.${kind}`, { fallback: EXCEPTION_KIND_FALLBACK[kind] })
}

export function buildExceptionsExport(items: readonly StaffException[], filter: DashboardFilter, t: Translate): TableExportPayload {
  const headers = [
    t("dashboard.stats.col.exceptionKind", { fallback: "Loại" }),
    t("dashboard.stats.col.time", { fallback: "Thời gian" }),
    t("dashboard.stats.col.route", { fallback: "Tuyến" }),
    t("dashboard.stats.col.stop", { fallback: "Ga" }),
    t("dashboard.stats.col.detail", { fallback: "Chi tiết" }),
  ]
  const rows = items.map((item) => [
    exceptionKindLabel(item.kind, t),
    formatWhen(item.occurredAt),
    item.routeCode ?? "",
    item.stopName ?? "",
    item.detail ?? "",
  ])
  return {
    baseName: `ngoai-le_${periodSlug(filter)}`,
    title: t("dashboard.stats.exceptionsTableTitle", { fallback: "Chi tiết cần xử lý" }),
    headers,
    rows,
  }
}

export async function exportExceptionsTable(
  items: readonly StaffException[],
  filter: DashboardFilter,
  t: Translate,
  format: Parameters<typeof exportTable>[1],
): Promise<void> {
  await exportTable(buildExceptionsExport(items, filter, t), format)
}

export function buildRoutesExport(routes: readonly StaffRouteShare[], filter: DashboardFilter, t: Translate): TableExportPayload {
  const headers = [
    t("dashboard.stats.col.mode", { fallback: "Phương tiện" }),
    t("dashboard.stats.col.routeCode", { fallback: "Mã tuyến" }),
    t("dashboard.stats.col.routeName", { fallback: "Tên tuyến" }),
    t("dashboard.stats.col.rides", { fallback: "Lượt khách" }),
    t("dashboard.stats.col.fare", { fallback: "Doanh thu" }),
  ]
  const rows = routes.map((route) => [route.modeCode, route.routeCode, route.routeName, route.rides, formatVnd(route.fareVnd)])
  return {
    baseName: `tuyen_${periodSlug(filter)}`,
    title: t("dashboard.stats.routesTableTitle", { fallback: "Lượt khách và doanh thu theo tuyến" }),
    headers,
    rows,
  }
}

export async function exportRoutesTable(
  routes: readonly StaffRouteShare[],
  filter: DashboardFilter,
  t: Translate,
  format: Parameters<typeof exportTable>[1],
): Promise<void> {
  await exportTable(buildRoutesExport(routes, filter, t), format)
}

export function buildJourneysExport(journeys: readonly StaffJourney[], period: ExportPeriod, t: Translate): TableExportPayload {
  const headers = [
    t("dashboard.stats.col.route", { fallback: "Tuyến" }),
    t("dashboard.stats.col.passenger", { fallback: "Hành khách" }),
    t("dashboard.stats.col.trip", { fallback: "Lên → Xuống" }),
    t("dashboard.stats.col.boarded", { fallback: "Giờ lên" }),
    t("dashboard.stats.col.duration", { fallback: "Thời lượng" }),
    t("dashboard.stats.col.fare", { fallback: "Doanh thu" }),
    t("dashboard.stats.col.status", { fallback: "Trạng thái" }),
  ]
  const rows = journeys.map((j) => [
    `${j.routeCode} · ${j.routeName}`,
    j.passengerMask ?? "",
    `${j.originStopName ?? "—"} → ${j.destinationStopName ?? "—"}`,
    formatWhen(j.boardedAt),
    j.durationMinutes == null ? "" : `${j.durationMinutes}`,
    j.fareAmountVnd == null ? "" : formatVnd(j.fareAmountVnd),
    t(`dashboard.stats.status.${j.journeyStatus}`, { fallback: j.journeyStatus }),
  ])
  return {
    baseName: `chuyen-di_${periodSlug(period)}`,
    title: t("dashboard.stats.tab.journeys", { fallback: "Chuyến đi" }),
    headers,
    rows,
  }
}

export async function exportJourneysTable(
  journeys: readonly StaffJourney[],
  period: ExportPeriod,
  t: Translate,
  format: Parameters<typeof exportTable>[1],
): Promise<void> {
  await exportTable(buildJourneysExport(journeys, period, t), format)
}

export function buildTapEventsExport(events: readonly StaffTapEvent[], period: ExportPeriod, t: Translate): TableExportPayload {
  const headers = [
    t("dashboard.stats.col.time", { fallback: "Thời gian" }),
    t("dashboard.stats.col.type", { fallback: "Loại" }),
    t("dashboard.stats.col.route", { fallback: "Tuyến" }),
    t("dashboard.stats.col.stop", { fallback: "Ga / điểm dừng" }),
    t("dashboard.stats.col.device", { fallback: "Thiết bị" }),
    t("dashboard.stats.col.result", { fallback: "Kết quả" }),
    t("dashboard.stats.col.sync", { fallback: "Đồng bộ" }),
  ]
  const rows = events.map((r) => [
    formatWhen(r.tappedAt),
    r.tapType === "IN" ? t("dashboard.stats.tapIn", { fallback: "Quẹt lên" }) : t("dashboard.stats.tapOut", { fallback: "Quẹt xuống" }),
    r.routeCode ?? "",
    r.stopName ?? "",
    r.deviceSerial ?? "",
    r.resultCode,
    r.offline ? t("dashboard.stats.offline", { fallback: "gửi muộn" }) : t("dashboard.stats.online", { fallback: "trực tiếp" }),
  ])
  return {
    baseName: `giao-dich-quet_${periodSlug(period)}`,
    title: t("dashboard.stats.tab.taps", { fallback: "Giao dịch quẹt" }),
    headers,
    rows,
  }
}

export async function exportTapEventsTable(
  events: readonly StaffTapEvent[],
  period: ExportPeriod,
  t: Translate,
  format: Parameters<typeof exportTable>[1],
): Promise<void> {
  await exportTable(buildTapEventsExport(events, period, t), format)
}

function overviewBucketLabel(bucket: string, granularity: StaffAnalytics["granularity"]): string {
  return granularity === "HOUR" ? `${bucket.slice(11)}:00` : bucket
}

/** True when the overview response has something worth exporting (same idea as other tabs’ non-zero total). */
export function overviewHasExportData(data: StaffAnalytics): boolean {
  return (
    data.totals.tapIn > 0 ||
    data.totals.totalFareVnd > 0 ||
    data.totals.ridesCompleted > 0 ||
    data.trend.length > 0 ||
    data.byMode.length > 0 ||
    (data.fareTrend?.length ?? 0) > 0 ||
    data.topRoutes.length > 0 ||
    data.topPairs.length > 0
  )
}

export function buildOverviewExport(data: StaffAnalytics, filter: DashboardFilter, t: Translate): DocumentExportPayload {
  const pct = intermodalPercent(data)
  const meta: DocumentExportPayload["meta"] = [
    [t("dashboard.stats.exportOverview.meta.period", { fallback: "Kỳ báo cáo" }), `${data.from} – ${data.to}`],
    [t("dashboard.stats.exportOverview.meta.scope", { fallback: "Phạm vi" }), data.scopeLabel],
    [
      t("dashboard.stats.exportOverview.meta.granularity", { fallback: "Độ chi tiết thời gian" }),
      data.granularity === "HOUR"
        ? t("dashboard.stats.exportOverview.granularityHour", { fallback: "Theo giờ (một ngày)" })
        : t("dashboard.stats.exportOverview.granularityDay", { fallback: "Theo ngày" }),
    ],
    [t("dashboard.stats.exportOverview.meta.generated", { fallback: "Dữ liệu lúc" }), formatWhen(data.generatedAt)],
  ]

  const kpiHeaders = [
    t("dashboard.stats.exportOverview.col.metric", { fallback: "Chỉ số" }),
    t("dashboard.stats.exportOverview.col.value", { fallback: "Giá trị" }),
  ]
  const intermodalNote =
    pct == null
      ? ""
      : t("dashboard.stats.kpi.intermodalPct", {
          pct: pct.toLocaleString("vi-VN"),
          fallback: "{{pct}}% trên chuyến hoàn tất",
        })
  const kpiRows: DocumentExportPayload["sections"][number]["rows"] = [
    [t("dashboard.stats.kpi.passengers", { fallback: "Lượt khách (quẹt lên)" }), passengerCount(data).toLocaleString("vi-VN")],
    [t("dashboard.stats.kpi.fare", { fallback: "Doanh thu ghi nhận" }), formatVnd(data.totals.totalFareVnd)],
    [
      t("dashboard.stats.kpi.intermodal", { fallback: "Lượt liên thông (ước lượng)" }),
      `${intermodalPairRides(data).toLocaleString("vi-VN")}${intermodalNote ? ` (${intermodalNote})` : ""}`,
    ],
    [t("dashboard.stats.kpi.faulty", { fallback: "Hành trình lỗi" }), faultyJourneyCount(data).toLocaleString("vi-VN")],
    [t("dashboard.stats.kpi.tapIn", { fallback: "Lượt quẹt lên" }), data.totals.tapIn.toLocaleString("vi-VN")],
    [t("dashboard.stats.kpi.tapOut", { fallback: "Lượt quẹt xuống" }), data.totals.tapOut.toLocaleString("vi-VN")],
    [t("dashboard.stats.kpi.denied", { fallback: "Quẹt bị từ chối" }), data.totals.tapDenied.toLocaleString("vi-VN")],
    [t("dashboard.stats.kpi.completed", { fallback: "Chuyến hoàn tất" }), data.totals.ridesCompleted.toLocaleString("vi-VN")],
    [t("dashboard.stats.kpi.inProgress", { fallback: "Chuyến đang đi" }), data.totals.ridesInProgress.toLocaleString("vi-VN")],
    [t("dashboard.stats.kpi.overdue", { fallback: "Quá hạn chưa quẹt xuống" }), data.totals.ridesOverdue.toLocaleString("vi-VN")],
    [
      t("dashboard.stats.exportOverview.metric.inferred", { fallback: "Chuyến hệ thống tự đóng" }),
      data.totals.ridesInferred.toLocaleString("vi-VN"),
    ],
  ]

  const trendHeaders = [
    t("dashboard.stats.exportOverview.col.bucket", { fallback: "Mốc thời gian" }),
    t("dashboard.stats.exportOverview.col.bucketLabel", { fallback: "Nhãn hiển thị" }),
    t("dashboard.stats.tapIn", { fallback: "Quẹt lên" }),
    t("dashboard.stats.tapOut", { fallback: "Quẹt xuống" }),
  ]
  const trendRows = data.trend.map((point) => [
    point.bucket,
    overviewBucketLabel(point.bucket, data.granularity),
    point.tapIn,
    point.tapOut,
  ])

  const modeHeaders = [
    t("dashboard.stats.col.mode", { fallback: "Phương tiện" }),
    t("dashboard.stats.exportOverview.col.modeCode", { fallback: "Mã" }),
    t("dashboard.stats.col.rides", { fallback: "Chuyến đã xong" }),
    t("dashboard.stats.col.fare", { fallback: "Cước ghi nhận" }),
  ]
  const modeRows = data.byMode.map((row) => [row.modeName, row.modeCode, row.rides, formatVnd(row.fareVnd)])

  const fareTrendHeaders = [
    t("dashboard.stats.exportOverview.col.bucket", { fallback: "Mốc thời gian" }),
    t("dashboard.stats.exportOverview.col.modeCode", { fallback: "Mã" }),
    t("dashboard.stats.col.mode", { fallback: "Phương tiện" }),
    t("dashboard.stats.col.fare", { fallback: "Cước ghi nhận" }),
  ]
  const fareTrendRows = (data.fareTrend ?? []).map((row) => [
    row.bucket,
    row.modeCode,
    row.modeName,
    formatVnd(row.fareVnd),
  ])

  const routeHeaders = [
    t("dashboard.stats.col.mode", { fallback: "Phương tiện" }),
    t("dashboard.stats.col.routeCode", { fallback: "Mã tuyến" }),
    t("dashboard.stats.col.routeName", { fallback: "Tên tuyến" }),
    t("dashboard.stats.col.rides", { fallback: "Chuyến đã xong" }),
    t("dashboard.stats.col.fare", { fallback: "Cước ghi nhận" }),
  ]
  const routeRows = data.topRoutes.map((route) => [route.modeCode, route.routeCode, route.routeName, route.rides, formatVnd(route.fareVnd)])

  const pairHeaders = [
    t("dashboard.stats.col.origin", { fallback: "Điểm lên" }),
    t("dashboard.stats.col.destination", { fallback: "Điểm xuống" }),
    t("dashboard.stats.col.rides", { fallback: "Chuyến đã xong" }),
  ]
  const pairRows = data.topPairs.map((pair) => [pair.originName, pair.destinationName, pair.rides])

  return {
    baseName: `tong-quan_${periodSlug(filter)}`,
    title: t("dashboard.stats.tab.overview", { fallback: "Tổng quan" }),
    metaColumnLabels: [
      t("dashboard.stats.exportOverview.col.field", { fallback: "Trường" }),
      t("dashboard.stats.exportOverview.col.value", { fallback: "Giá trị" }),
    ],
    meta,
    sections: [
      {
        title: t("dashboard.stats.exportOverview.section.kpi", { fallback: "Chỉ tiêu chính" }),
        headers: kpiHeaders,
        rows: kpiRows,
      },
      {
        title: t("dashboard.stats.trendPassengers", { fallback: "Lượt khách theo thời gian" }),
        headers: trendHeaders,
        rows: trendRows,
      },
      {
        title: t("dashboard.stats.modeShareTitle", { fallback: "Tỷ trọng lượt khách theo phương tiện" }),
        headers: modeHeaders,
        rows: modeRows,
      },
      {
        title: t("dashboard.stats.revenueTrendTitle", { fallback: "Doanh thu ghi nhận theo thời gian" }),
        headers: fareTrendHeaders,
        rows: fareTrendRows,
      },
      {
        title: t("dashboard.stats.byRoute", { fallback: "Tuyến đông khách nhất" }),
        headers: routeHeaders,
        rows: routeRows,
      },
      {
        title: t("dashboard.stats.pairs", { fallback: "Cặp ga đi - đến phổ biến" }),
        headers: pairHeaders,
        rows: pairRows,
      },
    ],
  }
}

export async function exportOverviewReport(
  data: StaffAnalytics,
  filter: DashboardFilter,
  t: Translate,
  format: Parameters<typeof exportDocument>[1],
): Promise<void> {
  await exportDocument(buildOverviewExport(data, filter, t), format)
}

/** Legacy CSV-only helpers for revenue tab. */
export function exportRevenueCsv(
  statements: readonly OperatorStatementSummary[],
  run: SettlementRunDetail | null,
  filter: DashboardFilter,
  t: Translate,
): void {
  const headers = [
    t("dashboard.stats.col.operator", { fallback: "Đơn vị" }),
    t("dashboard.stats.col.collected", { fallback: "Thu được" }),
    t("dashboard.stats.col.revenueCol.allocated", { fallback: "Phân bổ" }),
    t("dashboard.stats.col.net", { fallback: "Số thanh toán ròng" }),
    t("dashboard.stats.col.periodStatus", { fallback: "Trạng thái kỳ" }),
  ]
  const status = run?.status ?? "—"
  const rows = statements.map((row) => {
    const allocated = row.grossRevenueVnd - (row.netPayableVnd ?? row.grossRevenueVnd)
    return [row.organizationName, row.grossRevenueVnd, allocated, row.netPayableVnd ?? 0, status]
  })
  downloadCsv(`bu-tru_${periodSlug(filter)}.csv`, toCsv(headers, rows))
}