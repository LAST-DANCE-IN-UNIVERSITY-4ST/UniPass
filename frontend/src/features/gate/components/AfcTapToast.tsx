"use client"

import { useEffect, useState } from "react"
import {
  CheckCircleFilled,
  CloseCircleFilled,
  CloseOutlined,
  InfoCircleOutlined,
  WarningFilled,
} from "@ant-design/icons"
import { Button, Tag } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { TapOutcomeView } from "../lib/tapOutcome"

type AfcTapToastProps = {
  view: TapOutcomeView | null
  seq: number
  durationMs: number
  onClose: () => void
}

const ACCENT: Record<
  TapOutcomeView["tone"],
  {
    border: string
    headerBg: string
    detailBox: string
    icon: string
    bar: string
    tagColor: string
    Icon: typeof CheckCircleFilled
  }
> = {
  success: {
    border: "border-primary-border",
    headerBg: "bg-success-soft",
    detailBox: "border-border bg-surface-muted text-text",
    icon: "text-success",
    bar: "bg-success",
    tagColor: "success",
    Icon: CheckCircleFilled,
  },
  warning: {
    border: "border-warning",
    headerBg: "bg-warning-soft",
    detailBox: "border-warning bg-warning-soft text-text",
    icon: "text-warning",
    bar: "bg-warning",
    tagColor: "warning",
    Icon: WarningFilled,
  },
  denied: {
    border: "border-danger",
    headerBg: "bg-danger-soft",
    detailBox: "border-danger bg-danger-soft text-danger",
    icon: "text-danger",
    bar: "bg-danger",
    tagColor: "error",
    Icon: CloseCircleFilled,
  },
}

/**
 * Floating AFC validator toast / receipt shown right on the gate screen after a scan.
 * Stays visible for `durationMs` (from `NEXT_PUBLIC_AFC_TOAST_SECONDS`, 5–10s) with a live countdown bar,
 * then auto-dismisses so the scanner is immediately ready for the next passenger.
 */
export function AfcTapToast({ view, seq, durationMs, onClose }: AfcTapToastProps) {
  const { t } = useTranslation()
  const [remainingMs, setRemainingMs] = useState(durationMs)

  useEffect(() => {
    if (!view) return
    const startedAt = Date.now()
    setRemainingMs(durationMs)
    const tick = window.setInterval(() => {
      const elapsed = Date.now() - startedAt
      setRemainingMs(Math.max(0, durationMs - elapsed))
    }, 100)
    return () => window.clearInterval(tick)
  }, [view, seq, durationMs])

  if (!view) return null

  const style = ACCENT[view.tone]
  const Icon = style.Icon
  const secondsLeft = Math.max(1, Math.ceil(remainingMs / 1_000))
  const progressPct = durationMs > 0 ? Math.max(0, Math.min(100, (remainingMs / durationMs) * 100)) : 0
  const detailRows = view.heroLabel ? view.rows.filter((r) => !r.strong) : view.rows

  return (
    <div
      role="status"
      aria-live="assertive"
      className="pointer-events-none fixed inset-x-0 top-14 z-[1050] flex justify-center px-4 sm:top-16"
    >
      <div
        className={`pointer-events-auto w-full max-w-lg overflow-hidden rounded-2xl border-2 bg-surface shadow-card ${style.border}`}
      >
        <div className={`flex items-start justify-between gap-3 px-4 py-3.5 sm:px-5 ${style.headerBg}`}>
          <div className="flex min-w-0 items-start gap-3">
            <Icon className={`mt-0.5 shrink-0 text-3xl ${style.icon}`} aria-hidden />
            <div className="min-w-0">
              <div className="flex flex-wrap items-center gap-2">
                {view.subtitle ? (
                  <span className="text-xs font-bold uppercase tracking-wider text-text-muted">
                    {view.subtitle}
                  </span>
                ) : null}
                {view.ticketBadge ? (
                  <Tag color={style.tagColor} className="m-0 text-sm font-semibold">
                    {view.ticketBadge}
                  </Tag>
                ) : null}
              </div>
              <p className="m-0 mt-0.5 text-lg font-bold leading-snug text-text sm:text-xl">{view.title}</p>
            </div>
          </div>

          <div className="flex shrink-0 items-center gap-1.5">
            <span className="rounded-full bg-surface px-2.5 py-0.5 text-xs font-bold tabular-nums text-text-muted">
              {secondsLeft}s
            </span>
            <Button
              type="text"
              size="small"
              icon={<CloseOutlined />}
              aria-label={t("common.close", { fallback: "Đóng" })}
              onClick={onClose}
            />
          </div>
        </div>

        <div className="flex flex-col gap-3 px-4 py-3.5 sm:px-5 sm:py-4">
          {view.heroLabel && view.heroValue ? (
            <div className="flex items-baseline justify-between gap-3 rounded-xl border border-border bg-surface-muted px-4 py-3">
              <span className="text-sm font-semibold uppercase tracking-wide text-text-muted">
                {view.heroLabel}
              </span>
              <span className="text-xl font-extrabold tabular-nums text-primary sm:text-2xl">
                {view.heroValue}
              </span>
            </div>
          ) : null}

          {view.detail ? (
            <div className={`rounded-xl border px-3.5 py-2.5 text-sm font-semibold leading-relaxed sm:text-base ${style.detailBox}`}>
              {view.detail}
            </div>
          ) : null}

          {detailRows.length > 0 ? (
            <dl
              className={`m-0 space-y-2 text-sm ${
                view.kind === "receipt" ? "border-t border-dashed border-border pt-3" : ""
              }`}
            >
              {view.receiptCode ? (
                <div className="flex items-baseline justify-between gap-3">
                  <dt className="shrink-0 font-medium text-text-muted">
                    {t("card.receiptNumber", { fallback: "Số biên lai" })}
                  </dt>
                  <dd className="m-0 font-mono text-sm font-bold text-text sm:text-base">{view.receiptCode}</dd>
                </div>
              ) : null}
              {detailRows.map((row) => (
                <div key={row.label} className="flex items-baseline justify-between gap-3">
                  <dt className="shrink-0 font-medium text-text-muted">{row.label}</dt>
                  <dd className="m-0 min-w-0 break-words text-right text-sm font-semibold tabular-nums text-text sm:text-base">
                    {row.value}
                  </dd>
                </div>
              ))}
            </dl>
          ) : null}

          {view.footerNote ? (
            <div className="flex items-start gap-2 rounded-xl border border-primary-border bg-primary-soft px-3.5 py-2.5 text-sm font-semibold leading-snug text-text">
              <InfoCircleOutlined className="mt-0.5 shrink-0 text-base text-primary" aria-hidden />
              <span>{view.footerNote}</span>
            </div>
          ) : null}
        </div>

        <div className="h-1.5 w-full bg-surface-muted" aria-hidden>
          <div
            className={`h-full transition-[width] duration-100 ease-linear ${style.bar}`}
            style={{ width: `${progressPct}%` }}
          />
        </div>
      </div>
    </div>
  )
}
