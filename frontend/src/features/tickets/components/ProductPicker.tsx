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
    <div className="flex flex-col gap-5">
      <div className="min-w-0">
        <h2 className="m-0 text-base font-bold text-text sm:text-lg">
          {t("ticket.shopTitle", { fallback: "Chọn thẻ vé" })}
        </h2>
        <p className="m-0 mt-1 max-w-2xl text-sm leading-relaxed text-text-muted">
          {t("ticket.shopHint", {
            fallback: "Một thẻ dùng cho cả buýt và metro. Giá do hệ thống báo ở bước xác nhận, không tính trên màn này.",
          })}
        </p>
      </div>

      <div className="grid grid-cols-1 gap-3 md:grid-cols-3" role="radiogroup" aria-label={t("ticket.shopTitle", { fallback: "Chọn thẻ vé" })}>
        {PRODUCT_CODES.map((code) => {
          const isSelected = selected === code
          const face = PASS_FACE[code]
          const Icon = PRODUCT_ICON[code]
          return (
            <label
              key={code}
              className={`relative flex cursor-pointer overflow-hidden rounded-2xl border-2 bg-surface shadow-card transition-colors ${
                isSelected ? "border-primary" : "border-border hover:border-primary-border"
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
              <span className={`flex w-[4.75rem] shrink-0 flex-col items-center justify-center px-2 py-4 text-text-inverse ${isSelected ? "bg-primary" : "bg-primary-dark"}`}>
                <Icon className="mb-1 text-base" aria-hidden />
                <span className="text-3xl font-bold leading-none tabular-nums">{face.span}</span>
                <span className="mt-1 text-xs font-semibold">{t(face.unitKey, { fallback: face.unitFallback })}</span>
              </span>
              <span className="flex min-w-0 flex-1 flex-col gap-2 p-4">
                <span className="flex items-center justify-between gap-2">
                  <span className="text-xs font-bold tracking-wide text-primary-dark">
                    {t("ticket.passScope", { fallback: "Buýt + Metro" })}
                  </span>
                  {isSelected ? (
                    <CheckCircleFilled className="text-primary" aria-hidden />
                  ) : (
                    <span className="h-4 w-4 rounded-full border-2 border-border" aria-hidden />
                  )}
                </span>
                <span className="text-base font-bold leading-snug text-text">{productLabel(t, code)}</span>
                <span className="text-sm leading-snug text-text-muted">{productHint(t, code)}</span>
                {code === "MULTI_MONTH" ? (
                  <span className="mt-auto w-fit rounded-full bg-primary-soft px-2 py-0.5 text-xs font-semibold text-primary-dark">
                    {t("ticket.usualChoice", { fallback: "Hay dùng" })}
                  </span>
                ) : null}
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
