"use client"

import { useEffect, useState } from "react"
import { CheckCircleFilled, CloseCircleFilled, CloseOutlined, WarningFilled } from "@ant-design/icons"
import { Button, Tag } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { apiBasePath } from "../../../lib/api/apiClient"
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
    halo: string
    icon: string
    bar: string
    callout: string
    tagColor: string
    Icon: typeof CheckCircleFilled
    pulse: boolean
  }
> = {
  success: {
    border: "border-success",
    headerBg: "bg-success-soft",
    halo: "bg-success/20",
    icon: "text-success",
    bar: "bg-success",
    callout: "border-success bg-success-soft text-text",
    tagColor: "success",
    Icon: CheckCircleFilled,
    pulse: false,
  },
  warning: {
    border: "border-warning",
    headerBg: "bg-warning-soft",
    halo: "bg-warning/25",
    icon: "text-warning",
    bar: "bg-warning",
    callout: "border-warning bg-warning-soft text-text",
    tagColor: "warning",
    Icon: WarningFilled,
    pulse: true,
  },
  denied: {
    border: "border-danger",
    headerBg: "bg-danger-soft",
    halo: "bg-danger/20",
    icon: "text-danger",
    bar: "bg-danger",
    callout: "border-danger bg-danger-soft text-danger",
    tagColor: "error",
    Icon: CloseCircleFilled,
    pulse: true,
  },
}

/**
 * Floating AFC validator card shown on the gate screen after a scan: a tone-coloured header with a haloed icon and a big title, the
 * amount in a centred block, one message line when something needs the staff's eye, the facts as a clean list, and a bar that counts
 * down until the card hides so the reader is ready for the next passenger (`NEXT_PUBLIC_AFC_TOAST_SECONDS`, 5-10 s).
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
        className={`pointer-events-auto w-full max-w-lg overflow-hidden rounded-3xl border-2 bg-surface shadow-popover ${style.border}`}
      >
        <div className={`relative flex items-center gap-4 px-5 py-4 sm:px-6 sm:py-5 ${style.headerBg}`}>
          <span className="relative flex h-14 w-14 shrink-0 items-center justify-center sm:h-16 sm:w-16">
            <span aria-hidden className={`absolute inset-0 rounded-full ${style.halo} ${style.pulse ? "animate-ping" : ""}`} />
            <span aria-hidden className={`absolute inset-1 rounded-full ${style.halo}`} />
            <Icon className={`relative text-4xl sm:text-5xl ${style.icon}`} aria-hidden />
          </span>
          <div className="min-w-0 flex-1">
            {view.subtitle ? (
              <p className="m-0 text-xs font-bold uppercase tracking-wider text-text-muted">{view.subtitle}</p>
            ) : null}
            <p className="m-0 text-xl font-extrabold leading-tight text-text sm:text-2xl">{view.title}</p>
            {view.ticketBadge ? (
              <Tag color={style.tagColor} className="m-0 mt-1.5 rounded-full px-3 text-sm font-semibold">
                {view.ticketBadge}
              </Tag>
            ) : null}
          </div>
          <div className="flex shrink-0 flex-col items-end gap-1">
            <Button
              type="text"
              size="small"
              shape="circle"
              icon={<CloseOutlined />}
              aria-label={t("common.close", { fallback: "Đóng" })}
              onClick={onClose}
            />
            <span className="rounded-full bg-surface px-2.5 py-0.5 text-xs font-bold tabular-nums text-text-muted">{secondsLeft}s</span>
          </div>
        </div>

        <div className="flex flex-col gap-3 px-5 py-4 sm:px-6 sm:py-5">
          {view.heroLabel && view.heroValue ? (
            <div className="flex flex-col items-center gap-0.5 rounded-2xl border border-border bg-surface-muted px-4 py-3 text-center">
              <span className="text-xs font-bold uppercase tracking-wider text-text-muted">{view.heroLabel}</span>
              <span className="text-3xl font-extrabold tabular-nums text-primary sm:text-4xl">{view.heroValue}</span>
            </div>
          ) : null}

          {view.detail ? (
            <div className={`flex items-start gap-2.5 rounded-2xl border px-4 py-3 text-sm font-semibold leading-relaxed sm:text-base ${style.callout}`}>
              <Icon className="mt-0.5 shrink-0 text-lg" aria-hidden />
              <span>{view.detail}</span>
            </div>
          ) : null}

          {view.portraitPath ? (
            <div className="flex items-center gap-3 rounded-2xl border border-border bg-surface-muted p-3">
              {/* eslint-disable-next-line @next/next/no-img-element -- the API route needs the session cookie */}
              <img
                src={`${apiBasePath()}${view.portraitPath}`}
                alt={t("gate.portraitAlt", { fallback: "Ảnh khuôn mặt của khách miễn giảm" })}
                className="h-28 w-24 shrink-0 rounded-xl border border-border object-cover shadow-card"
              />
              <p className="m-0 text-sm font-semibold leading-snug text-text">
                {t("gate.portraitHint", { fallback: "Đối chiếu khuôn mặt người quẹt với ảnh này." })}
              </p>
            </div>
          ) : null}

          {detailRows.length > 0 || view.receiptCode ? (
            <dl className="m-0 divide-y divide-dashed divide-border text-sm">
              {view.receiptCode ? (
                <div className="flex items-baseline justify-between gap-3 py-2 first:pt-0">
                  <dt className="shrink-0 font-medium text-text-muted">{t("card.receiptNumber", { fallback: "Số biên lai" })}</dt>
                  <dd className="m-0 font-mono text-sm font-bold text-text sm:text-base">{view.receiptCode}</dd>
                </div>
              ) : null}
              {detailRows.map((row) => (
                <div key={row.label} className="flex items-baseline justify-between gap-3 py-2 first:pt-0 last:pb-0">
                  <dt className="shrink-0 font-medium text-text-muted">{row.label}</dt>
                  <dd className="m-0 min-w-0 break-words text-right text-sm font-semibold tabular-nums text-text sm:text-base">{row.value}</dd>
                </div>
              ))}
            </dl>
          ) : null}
        </div>

        <div className="h-1.5 w-full bg-surface-muted" aria-hidden>
          <div className={`h-full transition-[width] duration-100 ease-linear ${style.bar}`} style={{ width: `${progressPct}%` }} />
        </div>
      </div>
    </div>
  )
}
