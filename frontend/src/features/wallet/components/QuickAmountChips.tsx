"use client"

import { Button } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { formatVnd } from "../lib/ledgerLabel"

/** Preset top-up amounts. Each is within 10,000–20,000,000 and a multiple of 1,000 (UNI-75 Q10, UNI-80 Q6). */
export const QUICK_TOP_UP_AMOUNTS_VND: readonly number[] = [20_000, 50_000, 100_000, 200_000, 500_000]

export interface QuickAmountChipsProps {
  selected: number | null | undefined
  onPick: (amountVnd: number) => void
  /** "Số khác": the free field stays the source of the amount. */
  onCustom: () => void
}

/** One-tap amounts above the free input. They only fill the field; the PIN step still confirms. */
export function QuickAmountChips({ selected, onPick, onCustom }: QuickAmountChipsProps) {
  const { t } = useTranslation()
  const preset = typeof selected === "number" && QUICK_TOP_UP_AMOUNTS_VND.includes(selected)
  const customOn = typeof selected === "number" && !preset

  return (
    <div className="grid grid-cols-2 gap-2 min-[400px]:grid-cols-3" role="group" aria-label={t("wallet.amountLabel", { fallback: "Số tiền" })}>
      {QUICK_TOP_UP_AMOUNTS_VND.map((amount) => (
        <Button
          key={amount}
          size="large"
          type={selected === amount ? "primary" : "default"}
          aria-pressed={selected === amount}
          onClick={() => onPick(amount)}
          className="h-12 w-full min-w-0 rounded-xl px-1 text-sm tabular-nums"
        >
          {formatVnd(amount)}
        </Button>
      ))}
      <Button
        size="large"
        type={customOn ? "primary" : "default"}
        aria-pressed={customOn}
        onClick={onCustom}
        className="h-12 w-full min-w-0 rounded-xl px-1 text-sm"
      >
        {t("wallet.customAmount", { fallback: "Số khác" })}
      </Button>
    </div>
  )
}
