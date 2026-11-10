"use client"

import type { ComponentType } from "react"
import {
  ArrowRightOutlined,
  CalendarOutlined,
  CarOutlined,
  CheckCircleFilled,
  InfoCircleOutlined,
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
  MULTI_DAY: CarOutlined,
  MULTI_WEEK: CalendarOutlined,
  MULTI_MONTH: ScheduleOutlined,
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
    <div className="flex flex-col gap-5">
      <div className="flex items-start gap-3">
        <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-primary-soft text-lg text-primary">
          <ScheduleOutlined aria-hidden />
        </span>
        <div className="min-w-0">
          <h2 className="m-0 text-base font-bold text-text sm:text-lg">
            {t("ticket.chooseProduct", { fallback: "Loại vé" })}
          </h2>
          <p className="m-0 mt-0.5 text-sm text-text-muted">
            {t("ticket.chooseHint", { fallback: "Vui lòng chọn loại vé phù hợp với nhu cầu của bạn" })}
          </p>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-3 md:grid-cols-3" role="radiogroup" aria-label={t("ticket.chooseProduct", { fallback: "Loại vé" })}>
        {PRODUCT_CODES.map((code) => {
          const isSelected = selected === code
          const Icon = PRODUCT_ICON[code]
          return (
            <label
              key={code}
              className={`relative flex min-h-[148px] cursor-pointer flex-col gap-3 rounded-xl border-2 p-4 transition-colors ${
                isSelected ? "border-primary bg-primary-soft" : "border-border bg-surface hover:border-primary"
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
              {isSelected ? (
                <span className="absolute right-3 top-3 flex items-center gap-1 rounded-full bg-primary px-2 py-0.5 text-xs font-semibold text-text-inverse">
                  <CheckCircleFilled aria-hidden />
                  {t("ticket.selectedBadge", { fallback: "Được chọn" })}
                </span>
              ) : (
                <span
                  className="absolute right-3 top-3 h-5 w-5 rounded-full border-2 border-border bg-surface"
                  aria-hidden
                />
              )}
              <span
                className={`flex h-10 w-10 items-center justify-center rounded-lg text-lg ${
                  isSelected ? "bg-primary text-text-inverse" : "bg-primary-soft text-primary"
                }`}
              >
                <Icon aria-hidden />
              </span>
              <span className="flex flex-col gap-1 pr-6">
                <span className="text-base font-bold text-text">{productLabel(t, code)}</span>
                <span className="text-sm leading-snug text-text-muted">{productHint(t, code)}</span>
              </span>
            </label>
          )
        })}
      </div>

      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <Button
          type="primary"
          size="large"
          loading={loading}
          aria-label={t("ticket.continue", { fallback: "Xem giá và tiếp tục" })}
          onClick={() => onContinue(selected, idempotencyKey)}
          className="h-12 w-full rounded-full px-8 font-semibold sm:w-auto"
        >
          <ArrowRightOutlined aria-hidden />
          {t("ticket.continue", { fallback: "Xem giá và tiếp tục" })}
        </Button>
        <p className="m-0 flex items-start gap-1.5 text-xs text-text-muted sm:max-w-xs sm:text-right">
          <InfoCircleOutlined className="mt-0.5 shrink-0" aria-hidden />
          {t("ticket.intermodalHint", {
            fallback: "Vé liên thông áp dụng cho xe buýt và metro trong thành phố.",
          })}
        </p>
      </div>
    </div>
  )
}
