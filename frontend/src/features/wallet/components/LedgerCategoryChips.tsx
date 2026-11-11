"use client"

import { Segmented } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { LedgerCategory } from "../../../types/wallet"

export type LedgerChip = "" | LedgerCategory

export interface LedgerCategoryChipsProps {
  value: LedgerChip
  onChange: (value: LedgerChip) => void
}

/** The statement chips: all, top-ups, spending and refunds (UNI-80 Q7). The server groups each card, not this screen. */
export function LedgerCategoryChips({ value, onChange }: LedgerCategoryChipsProps) {
  const { t } = useTranslation()
  return (
    <Segmented<LedgerChip>
      aria-label={t("wallet.filterType", { fallback: "Loại giao dịch" })}
      value={value}
      onChange={onChange}
      options={[
        { value: "", label: t("wallet.filterAll", { fallback: "Tất cả" }) },
        { value: "TOPUP", label: t("wallet.chipTopup", { fallback: "Nạp" }) },
        { value: "SPEND", label: t("wallet.chipSpend", { fallback: "Chi tiêu" }) },
        { value: "REFUND", label: t("wallet.chipRefund", { fallback: "Hoàn" }) },
      ]}
    />
  )
}
