"use client"

import { Button, Radio } from "antd"
import { useMemo, useState } from "react"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { PRODUCT_CODES as ALL_PRODUCT_CODES, productLabel } from "../lib/productLabel"

export type ProductCode = "MULTI_DAY" | "MULTI_WEEK" | "MULTI_MONTH"
const PRODUCT_CODES = ALL_PRODUCT_CODES as ProductCode[]

export interface ProductPickerProps {
  loading: boolean
  onContinue: (productCode: ProductCode, idempotencyKey: string) => void
}

/** T16a step 1: pick one of the three products, then see its price (UNI-38 Q4: one product per order). */
export function ProductPicker({ loading, onContinue }: ProductPickerProps) {
  const { t } = useTranslation()
  const [selected, setSelected] = useState<ProductCode>("MULTI_MONTH")
  // One key per selected product, stable across retries of the same selection; a new product gets a new key
  // (auto-review round 1 R1) — the server treats the same key with different lines as a conflict, not a replay.
  // The product code is namespaced into the key itself so the value is genuinely a function of `selected`.
  const idempotencyKey = useMemo(() => `${selected}-${crypto.randomUUID()}`, [selected])

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-xl font-bold text-text">{t("ticket.buyTitle", { fallback: "Mua vé" })}</h1>
      <Radio.Group
        value={selected}
        onChange={(e) => setSelected(e.target.value as ProductCode)}
        className="flex flex-col gap-3"
      >
        {PRODUCT_CODES.map((code) => (
          <label
            key={code}
            className="flex items-center gap-3 rounded-xl border border-border bg-surface px-4 py-3 cursor-pointer"
          >
            <Radio value={code} />
            <span className="text-text font-medium">{productLabel(t, code)}</span>
          </label>
        ))}
      </Radio.Group>
      <Button type="primary" size="large" loading={loading} onClick={() => onContinue(selected, idempotencyKey)}>
        {t("ticket.continue", { fallback: "Xem giá" })}
      </Button>
    </div>
  )
}
