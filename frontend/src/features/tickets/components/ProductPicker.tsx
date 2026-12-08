"use client"

import type { ComponentType } from "react"
import Link from "next/link"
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
import type { TicketShelfPrice } from "../../../types/ticket"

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
  /** Server prices. When the applied class is PRIORITY, the standard price is shown struck through. */
  shelf?: readonly TicketShelfPrice[] | null
}

/**
 * Step 1 of mua vé: three catalog cards (UNI-38 Q4, one product per order). Layout follows `assets/image.png`.
 * Native radio stays in the label for keyboard and tests; the card is the visible control.
 */
function vnd(amount: number): string {
  return `${amount.toLocaleString("vi-VN")}đ`
}

export function ProductPicker({ loading, onContinue, shelf = null }: ProductPickerProps) {
  const { t } = useTranslation()
  const isBlocked = (code: ProductCode) => shelf?.find((row) => row.productCode === code)?.blockedByPendingReview === true
  const [selected, setSelected] = useState<ProductCode>(() => (shelf?.some((row) => row.productCode === "MULTI_MONTH" && row.blockedByPendingReview) ? "MULTI_WEEK" : "MULTI_MONTH"))
  const effective: ProductCode = isBlocked(selected) ? "MULTI_WEEK" : selected
  const idempotencyKey = useMemo(() => `${effective}-${generateUUID()}`, [effective])

  return (
    <div className="mx-auto flex w-full max-w-4xl flex-col items-center gap-6">
      <div className="grid w-full grid-cols-1 gap-4 md:grid-cols-3" role="radiogroup" aria-label={t("ticket.shopTitle", { fallback: "Chọn thẻ vé" })}>
        {PRODUCT_CODES.map((code) => {
          const isSelected = effective === code
          const face = PASS_FACE[code]
          const Icon = PRODUCT_ICON[code]
          const price = shelf?.find((row) => row.productCode === code) ?? null
          const priorityPrice = price?.appliedRiderClass === "PRIORITY" && price.allowsPriorityPrice
          const blocked = price?.blockedByPendingReview === true
          return (
            <label
              key={code}
              className={`relative flex flex-col overflow-hidden rounded-2xl border-2 bg-surface text-center shadow-card transition-all ${
                blocked ? "cursor-not-allowed opacity-60" : "cursor-pointer"
              } ${isSelected ? "border-primary shadow-popover" : "border-border hover:border-primary-border"}`}
            >
              <input
                type="radio"
                name="product-code"
                value={code}
                checked={isSelected}
                disabled={blocked}
                onChange={() => setSelected(code)}
                className="sr-only"
              />
              {blocked ? (
                <span className="absolute right-3 top-3 rounded-full bg-warning-soft px-2.5 py-0.5 text-xs font-semibold text-text">
                  {t("ticket.pendingMonthLocked", { fallback: "Đang chờ duyệt hồ sơ" })}
                </span>
              ) : code === "MULTI_MONTH" ? (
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
                {price ? (
                  <span className="flex flex-col items-center gap-0.5">
                    {priorityPrice ? (
                      <span className="text-sm text-text-muted line-through">{vnd(price.standardPriceVnd)}</span>
                    ) : null}
                    <span className="text-xl font-bold tabular-nums text-text">{vnd(price.appliedPriceVnd)}</span>
                    <span className="text-xs font-semibold text-primary">
                      {priorityPrice
                        ? t("ticket.purchase.priorityTag", { fallback: "Ưu tiên" })
                        : t("ticket.purchase.standardTag", { fallback: "Giá phổ thông" })}
                    </span>
                  </span>
                ) : (
                  <span className="text-sm leading-snug text-text-muted">{productHint(t, code)}</span>
                )}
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

      {PRODUCT_CODES.some(isBlocked) ? (
        <p role="status" className="m-0 max-w-xl text-center text-sm font-semibold text-text">
          {t("ticket.pendingMonthNotice", {
            fallback:
              "Hồ sơ của bạn đang chờ duyệt (tối đa 03 ngày làm việc), nên tạm thời chưa mua được vé tháng. Vé ngày và vé tuần vẫn mua được. Vé tháng mở lại ngay khi hồ sơ được duyệt hoặc bị từ chối.",
          })}
        </p>
      ) : null}
      <p className="m-0 max-w-xl text-center text-sm text-text-muted">
        {t("ticket.periodPassRule", {
          fallback: "Vé ngày, vé tuần và vé tháng cần căn cước đã xác thực và ảnh khuôn mặt.",
        })}
      </p>
      <Button
        type="primary"
        size="large"
        loading={loading}
        disabled={isBlocked(effective)}
        aria-label={t("ticket.continue", { fallback: "Xem giá và tiếp tục" })}
        onClick={() => onContinue(effective, idempotencyKey)}
        className="h-12 min-w-64 rounded-full px-8 font-semibold"
      >
        <ArrowRightOutlined aria-hidden />
        {t("ticket.continue", { fallback: "Xem giá và tiếp tục" })}
      </Button>
      <Link href="/wallet?tab=topup" className="text-center text-sm font-semibold text-primary">
        {t("ticket.singleRide", { fallback: "Vé lượt" })}
        <span className="mt-1 block font-normal text-text-muted">
          {t("ticket.singleRideHint", { fallback: "Nạp ví tối thiểu giá mở cửa metro (8.000 đồng) rồi mở mã QR." })}
        </span>
      </Link>
    </div>
  )
}
