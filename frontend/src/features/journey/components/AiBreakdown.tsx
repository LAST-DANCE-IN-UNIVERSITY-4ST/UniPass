"use client"

import { RobotOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { Journey } from "../types"

const FACTORS = ["in_vehicle", "wait", "walk", "transfer", "cost"] as const

type AiBreakdownProps = { journey: Journey }

/**
 * How the AI model scored a journey: the probability it picks it among the suggested ones, and one bar per factor (time on the
 * vehicle, waiting, walking, transfers, fare). Bars are shares of the penalty; nothing here is money. UNI-91 SPECS 1.34.
 */
export function AiBreakdown({ journey }: AiBreakdownProps) {
  const { t } = useTranslation()
  if (journey.choiceProbability === undefined) {
    return null
  }
  // Only the logit model gives a split by factor; a tree or a forest gives the probability alone (SPECS 1.42).
  const contrib = journey.contrib ?? {}
  const hasSplit = Object.keys(contrib).length > 0
  const penalties = FACTORS.map((key) => ({ key, value: Math.abs(contrib[key] ?? 0) }))
  const largest = Math.max(...penalties.map((p) => p.value), 0)

  return (
    <section className="flex flex-col gap-3 rounded-2xl border border-border bg-surface p-4 shadow-card">
      <h2 className="m-0 flex items-center gap-2 text-base font-semibold text-text">
        <RobotOutlined aria-hidden className="text-primary" />
        {t("journey.aiBreakdownTitle", { fallback: "AI chấm hành trình này" })}
      </h2>
      <p className="m-0 text-sm text-text">
        {t("journey.aiProbability", {
          fallback: "Xác suất mô hình chọn hành trình này: {{p}}%",
          p: Math.round(journey.choiceProbability * 100),
        })}
      </p>
      {hasSplit ? (
      <ul className="m-0 flex list-none flex-col gap-2 p-0">
        {penalties.map(({ key, value }) => (
          <li key={key} className="grid grid-cols-[7.5rem_1fr] items-center gap-2 text-sm">
            <span className="text-text-muted">{t(`journey.factor.${key}`, { fallback: key })}</span>
            <span className="h-2 w-full overflow-hidden rounded-full bg-border" aria-hidden>
              <span className="block h-full rounded-full bg-primary" style={{ width: largest > 0 ? `${Math.round((value / largest) * 100)}%` : "0%" }} />
            </span>
          </li>
        ))}
      </ul>
      ) : null}
      {hasSplit ? (
        <p className="m-0 text-xs text-text-muted">{t("journey.aiBreakdownHint", { fallback: "Thanh càng dài, yếu tố đó càng làm hành trình này kém hấp dẫn." })}</p>
      ) : null}
    </section>
  )
}
