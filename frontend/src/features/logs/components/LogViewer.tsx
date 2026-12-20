"use client"

import { useCallback, useEffect, useState } from "react"
import { EyeOutlined, FileTextOutlined, ReloadOutlined } from "@ant-design/icons"
import { Alert, Button, DatePicker, Input, Switch, Table, Tooltip } from "antd"
import type { TableColumnsType } from "antd"
import dayjs, { type Dayjs } from "dayjs"
import timezone from "dayjs/plugin/timezone"
import utc from "dayjs/plugin/utc"
import { LanguageSwitcher } from "../../../components/LanguageSwitcher"
import { ScenicHero } from "../../../components/layout/ScenicHero"
import { SessionGate } from "../../auth/components/SessionGate"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listSystemLogs } from "../../../services/systemLogService"
import { logout } from "../../../services/authService"
import { useAuthStore } from "../../../stores/authStore"
import type { PageResponse } from "../../../types/page"
import { LOG_FEATURES, LOG_LEVELS, type SystemLogRow } from "../../../types/systemLog"
import { useRouter } from "next/navigation"
import { parseLogMessage } from "../logMessage"
import { LogDetailDrawer } from "./LogDetailDrawer"

dayjs.extend(utc)
dayjs.extend(timezone)

const PAGE_SIZE_OPTIONS = [20, 50, 100]

function hanoiIso(value: Dayjs | null): string | undefined {
  if (!value) return undefined
  return value.tz("Asia/Ho_Chi_Minh", true).format("YYYY-MM-DDTHH:mm:ssZ")
}

function formatHanoi(iso: string): string {
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return iso
  return date.toLocaleString("vi-VN", {
    timeZone: "Asia/Ho_Chi_Minh",
    hour12: false,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
  })
}

function levelClass(level: string): string {
  if (level === "ERROR") return "bg-danger-soft text-danger"
  if (level === "WARN") return "bg-warning-soft text-warning"
  return "bg-info-soft text-info"
}

function LogScreen() {
  const { t } = useTranslation()
  const router = useRouter()
  const user = useAuthStore((s) => s.user)
  const anonymous = useAuthStore((s) => s.anonymous)
  const [feature, setFeature] = useState("")
  const [levels, setLevels] = useState<string[]>([...LOG_LEVELS])
  const [from, setFrom] = useState<Dayjs | null>(null)
  const [to, setTo] = useState<Dayjs | null>(null)
  const [q, setQ] = useState("")
  const [debouncedQ, setDebouncedQ] = useState("")
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(50)
  const [rows, setRows] = useState<SystemLogRow[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [auto, setAuto] = useState(true)
  const [loggingOut, setLoggingOut] = useState(false)
  const [detail, setDetail] = useState<SystemLogRow | null>(null)

  useEffect(() => {
    const id = setTimeout(() => setDebouncedQ(q.trim()), 400)
    return () => clearTimeout(id)
  }, [q])

  const load = useCallback(async (quiet = false) => {
    if (user?.userType !== "STAFF") return
    if (!quiet) setLoading(true)
    try {
      const result: PageResponse<SystemLogRow> = await listSystemLogs({
        feature: feature || undefined,
        levels,
        from: hanoiIso(from),
        to: hanoiIso(to),
        q: debouncedQ || undefined,
        page,
        size: pageSize,
      })
      setRows(result.items)
      setTotal(result.totalElements)
      setError(null)
    } catch (err) {
      const message = err instanceof ApiError && err.message
        ? err.message
        : t("logs.loadError", { fallback: "Không tải được nhật ký." })
      setError(message)
    } finally {
      setLoading(false)
    }
  }, [user?.userType, feature, levels, from, to, debouncedQ, page, pageSize, t])

  useEffect(() => {
    void load(false)
  }, [load])

  useEffect(() => {
    if (!auto) return
    const id = setInterval(() => { void load(true) }, 15000)
    return () => clearInterval(id)
  }, [auto, load])

  const toggleLevel = (level: string) => {
    setLevels((current) => {
      if (current.includes(level)) {
        return current.length === 1 ? current : current.filter((item) => item !== level)
      }
      return [...current, level]
    })
    setPage(0)
  }

  const clearFilters = () => {
    setFeature("")
    setLevels([...LOG_LEVELS])
    setFrom(null)
    setTo(null)
    setQ("")
    setDebouncedQ("")
    setPage(0)
  }

  const handleLogout = async () => {
    try {
      setLoggingOut(true)
      await logout()
      anonymous(true)
      router.replace("/login")
    } catch {
      setError(t("layout.logoutError", { fallback: "Đăng xuất thất bại. Vui lòng thử lại." }))
    } finally {
      setLoggingOut(false)
    }
  }

  const columns: TableColumnsType<SystemLogRow> = [
    {
      title: t("logs.time", { fallback: "Giờ" }),
      dataIndex: "createdAt",
      width: 190,
      render: (value: string) => <span className="whitespace-nowrap tabular-nums">{formatHanoi(value)}</span>,
    },
    {
      title: t("logs.levelLabel", { fallback: "Mức" }),
      dataIndex: "logLevel",
      width: 100,
      render: (value: string) => (
        <span className={`inline-flex rounded-full px-2 py-0.5 text-xs font-semibold ${levelClass(value)}`}>
          {value}
        </span>
      ),
    },
    {
      title: t("logs.featureLabel", { fallback: "Tính năng" }),
      dataIndex: "feature",
      width: 170,
      render: (value: string, row) => (
        <div className="min-w-0">
          <div className="font-medium">{t(`logs.features.${value}`, { fallback: value })}</div>
          <div className="truncate text-xs text-text-muted">{row.serviceName}</div>
        </div>
      ),
    },
    {
      title: t("logs.method", { fallback: "Hàm" }),
      dataIndex: "methodName",
      width: 180,
      render: (value: string) => <span className="font-mono text-xs">{value}</span>,
    },
    {
      title: t("logs.message", { fallback: "Nội dung" }),
      dataIndex: "message",
      render: (value: string) => {
        const parsed = parseLogMessage(value)
        const matchedInDetail = debouncedQ.length > 0
          && value.toLowerCase().includes(debouncedQ.toLowerCase())
          && !parsed.summary.toLowerCase().includes(debouncedQ.toLowerCase())
        return (
          <div className="min-w-0">
            <p className="truncate text-sm text-text" title={parsed.summary}>{parsed.summary}</p>
            {parsed.hint ? <p className="truncate text-xs text-text-muted">{parsed.hint}</p> : null}
            {matchedInDetail ? (
              <p className="truncate text-xs text-primary">{t("logs.matchInDetail", { fallback: "Khớp trong chi tiết" })}</p>
            ) : null}
          </div>
        )
      },
    },
    {
      title: "",
      key: "detail",
      width: 64,
      fixed: "right",
      render: (_value: unknown, row) => (
        <Tooltip title={t("logs.viewDetail", { fallback: "Xem chi tiết" })}>
          <Button
            type="text"
            className="text-primary"
            aria-label={t("logs.viewDetail", { fallback: "Xem chi tiết" })}
            icon={<EyeOutlined />}
            onClick={() => setDetail(row)}
          />
        </Tooltip>
      ),
    },
  ]

  if (user && user.userType !== "STAFF") {
    return (
      <div className="mx-auto flex w-full max-w-lg flex-col gap-4 px-4 py-8">
        <Alert type="warning" showIcon title={t("logs.staffOnly", { fallback: "Chỉ nhân viên đăng nhập mới xem được nhật ký." })} />
        <Button onClick={() => void handleLogout()} loading={loggingOut}>
          {t("auth.logout", { fallback: "Đăng xuất" })}
        </Button>
      </div>
    )
  }

  return (
    <div className="mx-auto flex w-full max-w-[1400px] flex-col gap-4 px-4 py-4 pb-[max(1rem,env(safe-area-inset-bottom))] sm:px-6">
      <ScenicHero
        title={t("logs.title", { fallback: "Nhật ký hệ thống" })}
        subtitle={t("logs.subtitle", {
          fallback: "Chỉ xem. Lọc theo tính năng, mức, thời gian và nội dung. Giờ hiển thị theo Hà Nội.",
        })}
        icon={FileTextOutlined}
        badge={
          <span className="inline-flex rounded-full bg-surface/20 px-2.5 py-0.5 text-xs font-medium text-text-inverse">
            {t("logs.viewOnly", { fallback: "Không xóa log" })}
          </span>
        }
      />
      <div className="flex items-center justify-end gap-2">
        <LanguageSwitcher />
        <Button onClick={() => void handleLogout()} loading={loggingOut}>
          {t("auth.logout", { fallback: "Đăng xuất" })}
        </Button>
      </div>

      <div className="flex flex-col gap-4 lg:flex-row lg:items-start">
        <aside className="w-full shrink-0 rounded-2xl border border-border bg-surface p-4 shadow-card lg:w-72">
          <div className="flex flex-col gap-4">
            <div>
              <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-text-muted">
                {t("logs.featureLabel", { fallback: "Tính năng" })}
              </p>
              <div className="flex flex-wrap gap-2">
                <FilterChip active={feature === ""} onClick={() => { setFeature(""); setPage(0) }}>
                  {t("logs.all", { fallback: "Tất cả" })}
                </FilterChip>
                {LOG_FEATURES.map((code) => (
                  <FilterChip
                    key={code}
                    active={feature === code}
                    onClick={() => { setFeature(code); setPage(0) }}
                  >
                    {t(`logs.features.${code}`, { fallback: code })}
                  </FilterChip>
                ))}
              </div>
            </div>

            <div>
              <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-text-muted">
                {t("logs.levelLabel", { fallback: "Mức" })}
              </p>
              <div className="flex flex-wrap gap-2">
                {LOG_LEVELS.map((level) => (
                  <FilterChip key={level} active={levels.includes(level)} onClick={() => toggleLevel(level)}>
                    {level}
                  </FilterChip>
                ))}
              </div>
            </div>

            <label className="flex flex-col gap-1 text-xs font-semibold uppercase tracking-wide text-text-muted">
              {t("logs.from", { fallback: "Từ" })}
              <DatePicker
                showTime={{ format: "HH:mm" }}
                format="DD/MM/YYYY HH:mm"
                value={from}
                onChange={(value) => { setFrom(value); setPage(0) }}
                style={{ width: "100%" }}
              />
            </label>
            <label className="flex flex-col gap-1 text-xs font-semibold uppercase tracking-wide text-text-muted">
              {t("logs.to", { fallback: "Đến" })}
              <DatePicker
                showTime={{ format: "HH:mm" }}
                format="DD/MM/YYYY HH:mm"
                value={to}
                onChange={(value) => { setTo(value); setPage(0) }}
                style={{ width: "100%" }}
              />
            </label>

            <label className="flex flex-col gap-1 text-xs font-semibold uppercase tracking-wide text-text-muted">
              {t("logs.query", { fallback: "Nội dung" })}
              <Input
                allowClear
                value={q}
                placeholder={t("logs.queryPlaceholder", { fallback: "Tìm trong nội dung" })}
                onChange={(event) => { setQ(event.target.value); setPage(0) }}
              />
            </label>

            <div className="flex items-center justify-between gap-2">
              <span className="text-sm text-text">{t("logs.autoRefresh", { fallback: "Tự làm mới" })}</span>
              <Switch checked={auto} onChange={setAuto} />
            </div>
            <div className="flex gap-2">
              <Button icon={<ReloadOutlined />} onClick={() => void load()}>
                {t("common.refresh", { fallback: "Tải lại" })}
              </Button>
              <Button onClick={clearFilters}>{t("logs.clear", { fallback: "Xóa lọc" })}</Button>
            </div>
          </div>
        </aside>

        <section className="min-w-0 flex-1 overflow-hidden rounded-2xl border border-border bg-surface shadow-card">
          {error ? <Alert className="m-4" type="error" showIcon title={error} /> : null}
          <Table<SystemLogRow>
            rowKey="logId"
            columns={columns}
            dataSource={rows}
            loading={loading}
            scroll={{ x: 960 }}
            locale={{ emptyText: t("logs.empty", { fallback: "Không có dòng log nào khớp bộ lọc." }) }}
            pagination={{
              current: page + 1,
              pageSize,
              total,
              showSizeChanger: true,
              pageSizeOptions: PAGE_SIZE_OPTIONS,
              onChange: (nextPage, nextSize) => {
                setPage(nextSize === pageSize ? nextPage - 1 : 0)
                setPageSize(nextSize)
              },
            }}
          />
        </section>
      </div>
      <LogDetailDrawer
        row={detail}
        timeLabel={detail ? formatHanoi(detail.createdAt) : ""}
        onClose={() => setDetail(null)}
      />
    </div>
  )
}

function FilterChip({
  active,
  onClick,
  children,
}: {
  active: boolean
  onClick: () => void
  children: string
}) {
  return (
    <button
      type="button"
      aria-pressed={active}
      onClick={onClick}
      className={
        active
          ? "rounded-full bg-primary px-3 py-1 text-sm font-medium text-text-inverse"
          : "rounded-full bg-surface-muted px-3 py-1 text-sm font-medium text-text"
      }
    >
      {children}
    </button>
  )
}

/** Staff log viewer: filters on the left, rows on the right. This host has no app sidebar. */
export function LogViewer() {
  if (process.env.NEXT_PUBLIC_APP_MODE !== "logview") return null
  return (
    <main className="min-h-dvh bg-page">
      <SessionGate mode="signedIn">
        <LogScreen />
      </SessionGate>
    </main>
  )
}
