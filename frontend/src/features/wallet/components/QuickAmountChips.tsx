"use client"

import { Button } from "antd"
import { formatVnd } from "../lib/ledgerLabel"

/** Preset top-up amounts. Each is within 10,000–20,000,000 and a multiple of 1,000 (UNI-75 Q10, UNI-80 Q6). */
export const QUICK_TOP_UP_AMOUNTS_VND: readonly number[] = [50_000, 100_000, 200_000, 500_000]

export interface QuickAmountChipsProps {
  selected: number | null | undefined
  onPick: (amountVnd: number) => void
}

/** One-tap amounts above the free input. They only fill the field; the PIN step still confirms. */
export function QuickAmountChips({ selected, onPick }: QuickAmountChipsProps) {
  return (
    <div className="grid grid-cols-4 gap-2" role="group">
      {QUICK_TOP_UP_AMOUNTS_VND.map((amount) => (
        <Button
          key={amount}
          size="middle"
          type={selected === amount ? "primary" : "default"}
          aria-pressed={selected === amount}
          onClick={() => onPick(amount)}
          className="h-10 w-full rounded-full px-0 tabular-nums"
        >
          {formatVnd(amount)}
        </Button>
      ))}
    </div>
  )
}
