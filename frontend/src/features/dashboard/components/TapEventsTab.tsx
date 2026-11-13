"use client"

import { useEffect, useState } from "react"
import { Alert, Button, Empty, Segmented, Table, Tag } from "antd"
import { DownloadOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { listStaffTapEvents, type StaffAnalyticsQuery } from "../../../services/dashboardService"
import type { StaffTapEvent } from "../../../types/dashboard"
import { downloadCsv, toCsv } from "../lib/csv"
import { formatWhen } from "../lib/dashboardFormat"

const PAGE_SIZE = 10
const EXPORT_PAGE_SIZE = 100
const EXPORT_MAX_PAGES = 20

type TypeFilter = "ALL" | "IN" | "OUT"
type ResultFilter = "ALL" | "ALLOW" | "DENIED"

/** The tap list: type and result filters, a table of every tap with its device and result, and CSV export (UNI-89 SPECS 4.11). */
export function TapEventsTab({ query }: { query: StaffAnalyticsQuery }) {
  const { t } = useTranslation()
  const queryKey = JSON.stringify(query)
  const [type, setType] = useState<TypeFilter>("ALL")
  const [result, setResult] = useState<ResultFilter>("ALL")
  const [page, setPage] = useState(0)
  const [rows, setRows] = useState<StaffTapEvent[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [exporting, setExporting] = useState(false)

  const resetKey = `${queryKey}|${type}|${result}`
  const [prevResetKey, setPrevResetKey] = useState(resetKey)
  if (resetKey !== prevResetKey) {
    setPrevResetKey(resetKey)
    setPage(0)
  }

  const message = (err: unknown) => (err instanceof ApiError && err.message ? err.message : t("dashboard.stats.loadError", { fallback: "Không tải được dữ liệu. Hãy thử lại." }))

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const data = await listStaffTapEvents(JSON.parse(queryKey) as StaffAnalyticsQuery, type === "ALL" ? undefined : type, result === "ALL" ? undefined : result, page, PAGE_SIZE)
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
  }, [queryKey, type, result, page])

  const exportCsv = async () => {
    setExporting(true)
    try {
      const all: StaffTapEvent[] = []
      for (let next = 0; next < EXPORT_MAX_PAGES; next += 1) {
        const data = await listStaffTapEvents(JSON.parse(queryKey) as StaffAnalyticsQuery, type === "ALL" ? undefined : type, result === "ALL" ? undefined : result, next, EXPORT_PAGE_SIZE)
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

  return (
    <div className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-2">
          <Segmented
            value={type}
            onChange={(next) => setType(next as TypeFilter)}
            options={[
              { value: "ALL", label: t("dashboard.stats.status.ALL", { fallback: "Tất cả" }) },
              { value: "IN", label: t("dashboard.stats.tapIn", { fallback: "Quẹt lên" }) },
              { value: "OUT", label: t("dashboard.stats.tapOut", { fallback: "Quẹt xuống" }) },
            ]}
          />
          <Segmented
            value={result}
            onChange={(next) => setResult(next as ResultFilter)}
            options={[
              { value: "ALL", label: t("dashboard.stats.status.ALL", { fallback: "Tất cả" }) },
              { value: "ALLOW", label: t("dashboard.stats.accepted", { fallback: "Chấp nhận" }) },
              { value: "DENIED", label: t("dashboard.stats.refused", { fallback: "Từ chối" }) },
            ]}
          />
        </div>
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
      <Table<StaffTapEvent>
        size="small"
        rowKey={(row) => `${row.source}-${row.tapEventId}`}
        loading={loading}
        dataSource={rows}
        scroll={{ x: true }}
        locale={{ emptyText: <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} /> }}
        pagination={{ current: page + 1, pageSize: PAGE_SIZE, total, showSizeChanger: false, onChange: (next) => setPage(next - 1) }}
        columns={[
          { title: t("dashboard.stats.col.time", { fallback: "Thời gian" }), dataIndex: "tappedAt", render: (value: string) => formatWhen(value) },
          {
            title: t("dashboard.stats.col.type", { fallback: "Loại" }),
            dataIndex: "tapType",
            render: (value: "IN" | "OUT") => (value === "IN" ? t("dashboard.stats.tapIn", { fallback: "Quẹt lên" }) : t("dashboard.stats.tapOut", { fallback: "Quẹt xuống" })),
          },
          { title: t("dashboard.stats.col.route", { fallback: "Tuyến" }), dataIndex: "routeCode", render: (value: string | null) => value ?? "—" },
          { title: t("dashboard.stats.col.stop", { fallback: "Ga / điểm dừng" }), dataIndex: "stopName", render: (value: string | null) => value ?? "—" },
          { title: t("dashboard.stats.col.device", { fallback: "Thiết bị" }), dataIndex: "deviceSerial", render: (value: string | null) => value ?? "—" },
          {
            title: t("dashboard.stats.col.result", { fallback: "Kết quả" }),
            render: (_, r) =>
              r.resultCode === "ALLOW" ? (
                <Tag color="success">{t("dashboard.stats.accepted", { fallback: "Chấp nhận" })}</Tag>
              ) : (
                <Tag color="error">{r.denyReason ?? r.resultCode}</Tag>
              ),
          },
          {
            title: t("dashboard.stats.col.sync", { fallback: "Đồng bộ" }),
            render: (_, r) =>
              r.source === "ATTEMPT" ? "—" : r.offline ? t("dashboard.stats.offline", { fallback: "gửi muộn" }) : t("dashboard.stats.online", { fallback: "trực tiếp" }),
          },
        ]}
      />
    </div>
  )
}
