"use client"

import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { JourneyModelCard, RankerKey } from "../../../types/aiModel"
import { hitRows } from "../lib/modelView"

const BAR_COLOR: Record<RankerKey, string> = {
  learnedModel: "bg-primary",
  handWeights: "bg-text-muted",
  alwaysFastest: "bg-info",
  alwaysCheapest: "bg-warning",
}

type HitBarsProps = { card: JourneyModelCard }

/** The four ways of ordering journeys as horizontal bars out of 100: how often each puts the passenger's choice first. UNI-91 SPECS 1.35. */
export function HitBars({ card }: HitBarsProps) {
  const { t } = useTranslation()
  const label = (key: RankerKey): string =>
    t(`aiModels.ranker.${key}`, {
      fallback: { learnedModel: "AI (mô hình học)", handWeights: "Trọng số đặt tay", alwaysFastest: "Luôn chọn nhanh nhất", alwaysCheapest: "Luôn chọn rẻ nhất" }[key],
    })
  return (
    <ul className="m-0 flex list-none flex-col gap-3 p-0" aria-label={t("aiModels.hitsTitle", { fallback: "AI chọn đúng bao nhiêu lần trong 100?" })}>
      {hitRows(card).map(({ key, value }) => (
        <li key={key} className="grid grid-cols-[minmax(7rem,10rem)_1fr_3.5rem] items-center gap-3 text-sm sm:grid-cols-[12rem_1fr_4rem]">
          <span className={key === "learnedModel" ? "font-semibold text-text" : "text-text-muted"}>{label(key)}</span>
          <span className="h-3 w-full overflow-hidden rounded-full bg-border" aria-hidden>
            <span className={`block h-full rounded-full ${BAR_COLOR[key]}`} style={{ width: `${value}%` }} />
          </span>
          <span className={`text-right tabular-nums ${key === "learnedModel" ? "font-semibold text-text" : "text-text-muted"}`}>
            {t("aiModels.outOf", { fallback: "{{n}}/100", n: value })}
          </span>
        </li>
      ))}
    </ul>
  )
}
