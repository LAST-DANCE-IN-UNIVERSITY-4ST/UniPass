"use client"

import { Button } from "antd"
import { useMemo, useState } from "react"
import { FormPanel, FormPanelActions } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { PRODUCT_CODES as ALL_PRODUCT_CODES, productLabel } from "../lib/productLabel"

export type ProductCode = "MULTI_DAY" | "MULTI_WEEK" | "MULTI_MONTH"
const PRODUCT_CODES = ALL_PRODUCT_CODES as ProductCode[]

export interface ProductPickerProps {
  loading: boolean
  onContinue: (productCode: ProductCode, idempotencyKey: string) => void
}

/**
 * T16a step 1: pick one of the three products, then see its price (UNI-38 Q4: one product per order).
 * "Cổng dịch vụ công" layout (chosen over the banking-app-card and stepper mockups during UI review, UNI-72
 * Q9/Q10): a bordered form panel, a label-then-stacked-options row, and a divider before the action — not a
 * floating card. Native `<input type="radio">`, not Ant Design's `Radio`, so rendering never depends on that
 * component's own styling (the earlier "text not visible" report was inside a `Radio`-wrapped label).
 */
export function ProductPicker({ loading, onContinue }: ProductPickerProps) {
  const { t } = useTranslation()
  const [selected, setSelected] = useState<ProductCode>("MULTI_MONTH")
  // One key per selected product, stable across retries of the same selection; a new product gets a new key
  // (auto-review round 1 R1) — the server treats the same key with different lines as a conflict, not a replay.
  // The product code is namespaced into the key itself so the value is genuinely a function of `selected`.
  const idempotencyKey = useMemo(() => `${selected}-${crypto.randomUUID()}`, [selected])

  return (
    <FormPanel>
      <div className="flex flex-col gap-3 p-4 sm:flex-row sm:gap-6 sm:p-5">
        <div className="shrink-0 text-sm font-semibold sm:w-32 sm:pt-1" style={{ color: "var(--color-text)" }}>
          {t("ticket.chooseProduct", { fallback: "Loại vé" })}
        </div>
        <div className="flex flex-1 flex-col gap-2.5" role="radiogroup">
          {PRODUCT_CODES.map((code) => {
            const isSelected = selected === code
            return (
              <label
                key={code}
                className="flex cursor-pointer items-center gap-2.5 py-0.5"
              >
                <input
                  type="radio"
                  name="product-code"
                  value={code}
                  checked={isSelected}
                  onChange={() => setSelected(code)}
                  className="h-4 w-4 shrink-0 accent-primary"
                  style={{ accentColor: "var(--color-primary)" }}
                />
                <span className="text-sm sm:text-base" style={{ color: "var(--color-text)", fontWeight: isSelected ? 600 : 400 }}>
                  {productLabel(t, code)}
                </span>
              </label>
            )
          })}
        </div>
      </div>

      <FormPanelActions>
        <Button type="primary" size="large" loading={loading} onClick={() => onContinue(selected, idempotencyKey)} className="w-full sm:w-auto sm:px-10">
          {t("ticket.continue", { fallback: "Xem giá và tiếp tục" })}
        </Button>
      </FormPanelActions>
    </FormPanel>
  )
}
