"use client"

import { CheckCircleFilled, CloseCircleFilled, WarningFilled } from "@ant-design/icons"
import { Button, Typography } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export type TapResultBannerItem = {
  label: string
  value: string
}

export type TapResultBannerTone = "success" | "warning" | "error"

type TapResultBannerProps = {
  tone: TapResultBannerTone
  title: string
  subtitle?: string
  items: TapResultBannerItem[]
  onDismiss?: () => void
}

const TONE_CLASS: Record<
  TapResultBannerTone,
  { shell: string; icon: string; chip: string; Icon: typeof CheckCircleFilled }
> = {
  success: {
    shell: "border-primary-border bg-success-soft",
    icon: "text-success",
    chip: "border-primary-border bg-surface",
    Icon: CheckCircleFilled,
  },
  warning: {
    shell: "border-border bg-warning-soft",
    icon: "text-warning",
    chip: "border-border bg-surface",
    Icon: WarningFilled,
  },
  error: {
    shell: "border-border bg-danger-soft",
    icon: "text-danger",
    chip: "border-border bg-surface",
    Icon: CloseCircleFilled,
  },
}

/** Professional tap outcome strip for gate / passenger QR. Tokens only (design system). */
export function TapResultBanner({ tone, title, subtitle, items, onDismiss }: TapResultBannerProps) {
  const { t } = useTranslation()
  const style = TONE_CLASS[tone]
  const Icon = style.Icon

  return (
    <section
      role="status"
      aria-live="polite"
      className={`rounded-lg border shadow-card ${style.shell} px-4 py-3 sm:px-5 sm:py-4`}
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="flex min-w-0 items-start gap-3">
          <Icon className={`mt-0.5 text-2xl ${style.icon}`} aria-hidden />
          <div className="min-w-0">
            <Typography.Title level={5} className="!m-0 !text-text">
              {title}
            </Typography.Title>
            {subtitle ? (
              <Typography.Text type="secondary" className="mt-0.5 block text-sm">
                {subtitle}
              </Typography.Text>
            ) : null}
          </div>
        </div>
        {onDismiss ? (
          <Button type="text" size="small" onClick={onDismiss}>
            {t("common.close", { fallback: "Đóng" })}
          </Button>
        ) : null}
      </div>

      {items.length > 0 ? (
        <ul className="m-0 mt-3 grid list-none grid-cols-1 gap-2 p-0 sm:grid-cols-2">
          {items.map((item) => (
            <li
              key={`${item.label}:${item.value}`}
              className={`rounded-md border px-3 py-2 ${style.chip}`}
            >
              <p className="m-0 text-xs font-medium text-text-muted">{item.label}</p>
              <p className="m-0 mt-0.5 text-sm font-semibold tabular-nums text-text">{item.value}</p>
            </li>
          ))}
        </ul>
      ) : null}
    </section>
  )
}
