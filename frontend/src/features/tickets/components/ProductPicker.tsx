"use client"

import type { ComponentType } from "react"
import {
  ArrowRightOutlined,
  CalendarOutlined,
  CheckCircleFilled,
  ClockCircleOutlined,
  ScheduleOutlined,
} from "@ant-design/icons"
import { Button } from "antd"
import { useMemo, useState } from "react"
import { generateUUID } from "../../../lib/util/uuid"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { PRODUCT_CODES as ALL_PRODUCT_CODES, productHint, productLabel } from "../lib/productLabel"

export type ProductCode = "MULTI_DAY" | "MULTI_WEEK" | "MULTI_MONTH"
const PRODUCT_CODES = ALL_PRODUCT_CODES as ProductCode[]

const PRODUCT_ICON: Record<ProductCode, ComponentType<{ className?: string }>> = {
  MULTI_DAY: ClockCircleOutlined,
  MULTI_WEEK: CalendarOutlined,
  MULTI_MONTH: ScheduleOutlined,
}

const PASS_FACE: Record<ProductCode, { span: string; unitKey: string; unitFallback: string }> = {
  MULTI_DAY: { span: "1", unitKey: "ticket.passUnitDay", unitFallback: "ngày" },
  MULTI_WEEK: { span: "7", unitKey: "ticket.passUnitDay", unitFallback: "ngày" },
  MULTI_MONTH: { span: "1", unitKey: "ticket.passUnitMonth", unitFallback: "tháng" },
}

export interface ProductPickerProps {
  loading: boolean
  onContinue: (productCode: ProductCode, idempotencyKey: string) => void
}

/**
 * Step 1 of mua vé: three catalog cards (UNI-38 Q4, one product per order). Layout follows `assets/image.png`.
 * Native radio stays in the label for keyboard and tests; the card is the visible control.
 */
export function ProductPicker({ loading, onContinue }: ProductPickerProps) {
  const { t } = useTranslation()
  const [selected, setSelected] = useState<ProductCode>("MULTI_MONTH")
  const idempotencyKey = useMemo(() => `${selected}-${generateUUID()}`, [selected])

  return (
    <div className="mx-auto flex w-full max-w-4xl flex-col items-center gap-6">
      <div className="grid w-full grid-cols-1 gap-4 md:grid-cols-3" role="radiogroup" aria-label={t("ticket.shopTitle", { fallback: "Chọn thẻ vé" })}>
        {PRODUCT_CODES.map((code) => {
          const isSelected = selected === code
          const face = PASS_FACE[code]
          const Icon = PRODUCT_ICON[code]
          return (
            <label
              key={code}
              className={`relative flex cursor-pointer flex-col overflow-hidden rounded-2xl border-2 bg-surface text-center shadow-card transition-all ${
                isSelected ? "border-primary shadow-popover" : "border-border hover:border-primary-border"
              }`}
            >
              <input
                type="radio"
                name="product-code"
                value={code}
                checked={isSelected}
                onChange={() => setSelected(code)}
                className="sr-only"
              />
              {code === "MULTI_MONTH" ? (
                <span className="absolute right-3 top-3 rounded-full bg-warning-soft px-2.5 py-0.5 text-xs font-semibold text-text">
                  {t("ticket.usualChoice", { fallback: "Hay dùng" })}
                </span>
              ) : null}
              <span className={`flex flex-col items-center gap-1 px-4 pb-5 pt-8 text-text-inverse ${isSelected ? "bg-primary" : "bg-primary-dark"}`}>
                <Icon className="text-2xl" aria-hidden />
                <span className="mt-2 text-6xl font-bold leading-none tabular-nums">{face.span}</span>
                <span className="text-sm font-semibold uppercase tracking-wide">{t(face.unitKey, { fallback: face.unitFallback })}</span>
              </span>
              <span className="flex flex-1 flex-col items-center gap-2 px-4 py-5">
                <span className="text-xs font-bold uppercase tracking-wide text-primary-dark">
                  {t("ticket.passScope", { fallback: "Buýt + Metro" })}
                </span>
                <span className="text-lg font-bold leading-snug text-text">{productLabel(t, code)}</span>
                <span className="text-sm leading-snug text-text-muted">{productHint(t, code)}</span>
                <span className="mt-auto pt-3">
                  {isSelected ? (
                    <CheckCircleFilled className="text-2xl text-primary" aria-hidden />
                  ) : (
                    <span className="inline-block h-6 w-6 rounded-full border-2 border-border" aria-hidden />
                  )}
                </span>
              </span>
            </label>
          )
        })}
      </div>

      <Button
        type="primary"
        size="large"
        loading={loading}
        aria-label={t("ticket.continue", { fallback: "Xem giá và tiếp tục" })}
        onClick={() => onContinue(selected, idempotencyKey)}
        className="h-12 min-w-64 rounded-full px-8 font-semibold"
      >
        <ArrowRightOutlined aria-hidden />
        {t("ticket.continue", { fallback: "Xem giá và tiếp tục" })}
      </Button>
    </div>
  )
}
