"use client"

import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { JourneyModelCard } from "../../../types/aiModel"
import { factorRows } from "../lib/modelView"

type FactorBarsProps = { card: JourneyModelCard }

/** What the AI weighs most, as bars: minutes on the vehicle a factor is worth (logit) or the share of importance (trees). UNI-91 SPECS 1.35. */
export function FactorBars({ card }: FactorBarsProps) {
  const { t } = useTranslation()
  const rows = factorRows(card)
  const largest = Math.max(...rows.map((r) => r.value), 0)
  if (rows.length === 0) {
    return null
  }
  return (
    <ul className="m-0 flex list-none flex-col gap-3 p-0">
      {rows.map(({ key, value, unit }) => (
        <li key={key} className="grid grid-cols-[minmax(7rem,10rem)_1fr_5.5rem] items-center gap-3 text-sm sm:grid-cols-[12rem_1fr_6rem]">
          <span className="text-text">{t(`aiModels.care.${key}`, { fallback: key })}</span>
          <span className="h-3 w-full overflow-hidden rounded-full bg-border" aria-hidden>
            <span className="block h-full rounded-full bg-primary" style={{ width: largest > 0 ? `${Math.round((value / largest) * 100)}%` : "0%" }} />
          </span>
          <span className="text-right tabular-nums text-text-muted">
            {unit === "minutes"
              ? t("aiModels.careMinutes", { fallback: "≈ {{n}} phút", n: Math.round(value * 10) / 10 })
              : t("aiModels.carePercent", { fallback: "{{n}}%", n: Math.round(value) })}
          </span>
        </li>
      ))}
    </ul>
  )
}
