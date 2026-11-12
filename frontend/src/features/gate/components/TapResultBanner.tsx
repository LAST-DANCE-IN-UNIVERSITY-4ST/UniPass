"use client"

import { CheckCircleFilled, CloseCircleFilled, WarningFilled, WalletOutlined } from "@ant-design/icons"
import { Button, Typography } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { formatVnd } from "../lib/formatVnd"
import type { InsufficientBalanceData } from "../lib/insufficientBalance"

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
  /** When set on an error banner, shows balance / hold / top-up shortfall. */
  insufficient?: InsufficientBalanceData | null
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
export function TapResultBanner({
  tone,
  title,
  subtitle,
  items,
  insufficient = null,
  onDismiss,
}: TapResultBannerProps) {
  const { t } = useTranslation()
  const style = TONE_CLASS[tone]
  const Icon = style.Icon
  const errorStacked = tone === "error" && Boolean(subtitle)
  const coverRatio =
    insufficient && insufficient.requiredAmountVnd > 0
      ? Math.max(0, Math.min(100, Math.round((insufficient.balanceVnd / insufficient.requiredAmountVnd) * 100)))
      : 0

  return (
    <section
      role="status"
      aria-live="polite"
      className={`rounded-lg border shadow-card ${style.shell} px-4 py-3 sm:px-5 sm:py-4`}
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        {errorStacked ? (
          <div className="min-w-0 flex-1 space-y-2">
            <Typography.Title level={5} className="!m-0 !text-text">
              {title}
            </Typography.Title>
            <div className="flex min-w-0 items-start gap-3">
              <Icon className={`mt-0.5 text-2xl ${style.icon}`} aria-hidden />
              <Typography.Text className="block text-sm font-medium text-danger">{subtitle}</Typography.Text>
            </div>
          </div>
        ) : (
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
        )}
        {onDismiss ? (
          <Button type="text" size="small" onClick={onDismiss}>
            {t("common.close", { fallback: "Đóng" })}
          </Button>
        ) : null}
      </div>

      {insufficient ? (
        <div className="mt-4 space-y-3 rounded-lg border border-border bg-surface p-3 sm:p-4">
          <div className="flex items-center gap-2 text-text">
            <span className="flex h-8 w-8 items-center justify-center rounded-full bg-danger-soft text-danger">
              <WalletOutlined aria-hidden />
            </span>
            <div className="min-w-0">
              <p className="m-0 text-xs font-medium uppercase tracking-wide text-text-muted">
                {t("gate.insufficientWalletTitle", { fallback: "Chi tiết ví" })}
              </p>
              <p className="m-0 text-sm text-text">
                {t("gate.insufficientWalletHint", {
                  fallback: "Cần giữ đến cuối tuyến trước khi cho lên xe.",
                })}
              </p>
            </div>
          </div>

          <div
            className="h-2 overflow-hidden rounded-full bg-border"
            role="progressbar"
            aria-valuemin={0}
            aria-valuemax={100}
            aria-valuenow={coverRatio}
            aria-label={t("gate.balanceCoverRatio", { fallback: "Tỷ lệ số dư so với số tiền cần giữ" })}
          >
            <div className="h-full rounded-full bg-danger transition-[width]" style={{ width: `${coverRatio}%` }} />
          </div>

          <ul className="m-0 grid list-none grid-cols-1 gap-2 p-0 sm:grid-cols-3">
            <li className="rounded-md border border-border bg-surface-muted/40 px-3 py-2.5">
              <p className="m-0 text-xs font-medium text-text-muted">
                {t("gate.balance", { fallback: "Số dư ví" })}
              </p>
              <p className="m-0 mt-1 text-lg font-semibold tabular-nums text-text">
                {formatVnd(insufficient.balanceVnd)}
              </p>
            </li>
            <li className="rounded-md border border-border bg-surface-muted/40 px-3 py-2.5">
              <p className="m-0 text-xs font-medium text-text-muted">
                {t("gate.requiredHold", { fallback: "Cần giữ (đến cuối tuyến)" })}
              </p>
              <p className="m-0 mt-1 text-lg font-semibold tabular-nums text-text">
                {formatVnd(insufficient.requiredAmountVnd)}
              </p>
            </li>
            <li className="rounded-md border border-danger/30 bg-danger-soft px-3 py-2.5">
              <p className="m-0 text-xs font-medium text-danger">
                {t("gate.topUpShortfall", { fallback: "Cần nạp thêm" })}
              </p>
              <p className="m-0 mt-1 text-lg font-bold tabular-nums text-danger">
                {t("gate.topUpShortfallAmount", {
                  amount: formatVnd(insufficient.shortfallVnd),
                  fallback: "≥ {{amount}}",
                })}
              </p>
            </li>
          </ul>
        </div>
      ) : null}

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
