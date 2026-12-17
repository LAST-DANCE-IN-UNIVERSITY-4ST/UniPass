"use client"

import { useEffect, useMemo, useState, type ReactNode } from "react"
import { Alert, Button, Empty, Form, Input, Modal, Segmented, Skeleton } from "antd"
import { CheckCircleFilled, CheckOutlined, ClockCircleFilled, CloseCircleFilled, CloseOutlined, FileSearchOutlined, SearchOutlined, WarningOutlined } from "@ant-design/icons"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { ReviewStatusTag } from "./ReviewStatusTag"

/** What the list and the header of the detail pane show for one application. */
export type ReviewItem = {
  id: string
  title: string
  subtitle: string
  /** Short line under the subtitle, e.g. when it was submitted. */
  meta: string
  status: string
  /** When set, the approve button is off and this sentence says what is missing. */
  approveBlockedReason?: string
}

type StatusFilter = "PENDING" | "APPROVED" | "REJECTED" | "ALL"

type Props<T> = {
  rows: T[]
  loading: boolean
  /** A kind sentence when the list could not load, never a server message. */
  loadError: string | null
  describe: (row: T) => ReviewItem
  /** Everything under the header of the detail pane: the details and the evidence. */
  renderDetail: (row: T) => ReactNode
  /** One line of help under the title: who reaches this screen and why. */
  hint?: string
  /** Text under the reject reason box, e.g. who will read it. */
  rejectHint: string
  onApprove: (row: T) => Promise<void>
  onReject: (row: T, reason: string) => Promise<void>
  /** When set, a pending application shows this decision area instead of the two buttons and the reason box. */
  renderFooter?: (row: T, item: ReviewItem) => ReactNode
}

function initialOf(title: string): string {
  const trimmed = title.trim()
  return trimmed ? trimmed.charAt(0).toUpperCase() : "?"
}

/**
 * The staff review screen for identity and fare concession applications: four counters, a status filter with a search box, the list
 * on the left and the chosen application on the right with its details, evidence and the two decisions. One layout for both
 * screens keeps them alike. Counters count the loaded rows; the filter and the search only narrow the list (UNI-90).
 */
export function ReviewWorkbench<T>({ rows, loading, loadError, describe, renderDetail, hint, rejectHint, onApprove, onReject, renderFooter }: Props<T>) {
  const { t } = useTranslation()
  const [filter, setFilter] = useState<StatusFilter>("PENDING")
  const [query, setQuery] = useState("")
  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [acting, setActing] = useState(false)
  const [rejecting, setRejecting] = useState(false)
  const [form] = Form.useForm<{ reason: string }>()

  const items = useMemo(() => rows.map((row) => ({ row, item: describe(row) })), [rows, describe])
  const count = (status: string) => items.filter((entry) => entry.item.status === status).length
  const visible = useMemo(() => {
    const needle = query.trim().toLowerCase()
    return items.filter(({ item }) => {
      if (filter !== "ALL" && item.status !== filter) return false
      return !needle || `${item.title} ${item.subtitle}`.toLowerCase().includes(needle)
    })
  }, [items, filter, query])

  useEffect(() => {
    if (visible.length === 0) {
      setSelectedId(null)
    } else if (!visible.some((entry) => entry.item.id === selectedId)) {
      setSelectedId(visible[0].item.id)
    }
  }, [visible, selectedId])

  const selected = visible.find((entry) => entry.item.id === selectedId) ?? null

  const approve = async () => {
    if (!selected) return
    setActing(true)
    try {
      await onApprove(selected.row)
    } finally {
      setActing(false)
    }
  }

  const submitReject = async () => {
    if (!selected) return
    try {
      const { reason } = await form.validateFields()
      setActing(true)
      await onReject(selected.row, reason.trim())
      setRejecting(false)
    } catch (err) {
      if (err && typeof err === "object" && "errorFields" in err) return
    } finally {
      setActing(false)
    }
  }

  const counters = [
    { key: "PENDING", icon: ClockCircleFilled, tone: "bg-info-soft text-info", label: t("review.kpiPending", { fallback: "Chờ duyệt" }), value: count("PENDING") },
    { key: "APPROVED", icon: CheckCircleFilled, tone: "bg-success-soft text-success", label: t("review.kpiApproved", { fallback: "Đã duyệt" }), value: count("APPROVED") },
    { key: "REJECTED", icon: CloseCircleFilled, tone: "bg-danger-soft text-danger", label: t("review.kpiRejected", { fallback: "Đã từ chối" }), value: count("REJECTED") },
    { key: "ALL", icon: FileSearchOutlined, tone: "bg-primary-soft text-primary", label: t("review.kpiTotal", { fallback: "Tổng hồ sơ" }), value: items.length },
  ]

  return (
    <div className="flex flex-col gap-4">
      {hint ? <p className="m-0 text-sm text-text-muted">{hint}</p> : null}

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {counters.map(({ key, icon: Icon, tone, label, value }) => (
          <button
            key={key}
            type="button"
            onClick={() => setFilter(key as StatusFilter)}
            className={`flex items-center gap-3 rounded-xl border bg-surface p-3 text-left shadow-card transition-colors ${
              filter === key ? "border-primary" : "border-border hover:border-primary-border"
            }`}
          >
            <span className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-lg text-lg ${tone}`}>
              <Icon aria-hidden />
            </span>
            <span className="min-w-0">
              <span className="block text-2xl font-bold leading-none tabular-nums text-text">{value}</span>
              <span className="mt-1 block truncate text-xs text-text-muted">{label}</span>
            </span>
          </button>
        ))}
      </div>

      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <Segmented<StatusFilter>
          value={filter}
          onChange={setFilter}
          options={[
            { value: "PENDING", label: `${t("review.tabPending", { fallback: "Chờ duyệt" })} (${count("PENDING")})` },
            { value: "APPROVED", label: t("review.tabApproved", { fallback: "Đã duyệt" }) },
            { value: "REJECTED", label: t("review.tabRejected", { fallback: "Đã từ chối" }) },
            { value: "ALL", label: t("review.tabAll", { fallback: "Tất cả" }) },
          ]}
        />
        <Input
          allowClear
          prefix={<SearchOutlined aria-hidden />}
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder={t("review.searchPlaceholder", { fallback: "Tìm theo tên hoặc số giấy tờ" })}
          className="sm:max-w-xs"
        />
      </div>

      {loadError ? <Alert type="error" showIcon title={loadError} /> : null}

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-[22rem_minmax(0,1fr)]">
        <section aria-label={t("review.listTitle", { fallback: "Danh sách hồ sơ" })} className="flex max-h-[70vh] flex-col gap-2 overflow-y-auto pr-1">
          {loading ? (
            <Skeleton active paragraph={{ rows: 6 }} />
          ) : visible.length === 0 ? (
            <div className="rounded-xl border border-dashed border-border bg-surface py-10">
              <Empty description={t("review.emptyList", { fallback: "Không có hồ sơ nào" })} />
            </div>
          ) : (
            visible.map(({ item }) => (
              <button
                key={item.id}
                type="button"
                onClick={() => setSelectedId(item.id)}
                aria-pressed={item.id === selectedId}
                className={`flex items-center gap-3 rounded-xl border p-3 text-left transition-colors ${
                  item.id === selectedId ? "border-primary bg-primary-soft" : "border-border bg-surface hover:border-primary-border"
                }`}
              >
                <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-primary text-sm font-bold text-text-inverse">
                  {initialOf(item.title)}
                </span>
                <span className="min-w-0 flex-1">
                  <span className="block truncate text-sm font-semibold text-text">{item.title}</span>
                  <span className="block truncate text-xs text-text-muted">{item.subtitle}</span>
                  <span className="block truncate text-xs text-text-muted">{item.meta}</span>
                </span>
                <ReviewStatusTag status={item.status} />
              </button>
            ))
          )}
        </section>

        <section aria-label={t("review.detailTitle", { fallback: "Chi tiết hồ sơ" })} className="min-w-0 rounded-2xl border border-border bg-surface shadow-card">
          {selected ? (
            <>
              <header className="flex items-center gap-3 border-b border-border p-4 sm:p-5">
                <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-primary text-lg font-bold text-text-inverse">
                  {initialOf(selected.item.title)}
                </span>
                <div className="min-w-0 flex-1">
                  <h3 className="m-0 truncate text-base font-bold text-text sm:text-lg">{selected.item.title}</h3>
                  <p className="m-0 truncate text-sm text-text-muted">{selected.item.subtitle}</p>
                </div>
                <ReviewStatusTag status={selected.item.status} />
              </header>
              <div className="flex flex-col gap-5 p-4 sm:p-5">{renderDetail(selected.row)}</div>
              {selected.item.status === "PENDING" && renderFooter ? (
                <div className="border-t border-border bg-surface-muted p-4 sm:px-5">{renderFooter(selected.row, selected.item)}</div>
              ) : selected.item.status === "PENDING" ? (
                <footer className="flex flex-wrap justify-end gap-3 border-t border-border bg-surface-muted p-4 sm:px-5">
                  <Button
                    danger
                    size="large"
                    icon={<CloseOutlined aria-hidden />}
                    disabled={acting}
                    onClick={() => {
                      form.resetFields()
                      setRejecting(true)
                    }}
                  >
                    {t("review.reject", { fallback: "Từ chối" })}
                  </Button>
                  {selected.item.approveBlockedReason ? (
                    <p className="m-0 mr-auto flex items-center gap-2 text-sm font-semibold text-warning">
                      <WarningOutlined aria-hidden />
                      {selected.item.approveBlockedReason}
                    </p>
                  ) : null}
                  <Button
                    type="primary"
                    size="large"
                    icon={<CheckOutlined aria-hidden />}
                    loading={acting && !rejecting}
                    disabled={Boolean(selected.item.approveBlockedReason)}
                    onClick={() => void approve()}
                  >
                    {t("review.approve", { fallback: "Duyệt hồ sơ" })}
                  </Button>
                </footer>
              ) : null}
            </>
          ) : (
            <div className="flex min-h-64 items-center justify-center p-6">
              <Empty description={t("review.pickOne", { fallback: "Chọn một hồ sơ ở danh sách bên trái để xem chi tiết" })} />
            </div>
          )}
        </section>
      </div>

      <Modal
        open={rejecting}
        title={t("review.rejectTitle", { fallback: "Từ chối hồ sơ" })}
        okText={t("review.reject", { fallback: "Từ chối" })}
        cancelText={t("common.cancel", { fallback: "Hủy" })}
        okButtonProps={{ danger: true, loading: acting }}
        onOk={() => void submitReject()}
        onCancel={() => setRejecting(false)}
        destroyOnHidden
      >
        <Form form={form} layout="vertical" className="mt-2">
          <Form.Item
            name="reason"
            label={t("review.rejectReasonLabel", { fallback: "Lý do từ chối" })}
            extra={rejectHint}
            rules={[{ required: true, whitespace: true, message: t("review.rejectReasonRequired", { fallback: "Nhập lý do từ chối." }) }]}
          >
            <Input.TextArea rows={4} maxLength={300} showCount />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}
