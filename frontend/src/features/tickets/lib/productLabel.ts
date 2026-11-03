import type { Translate } from "../../../lib/i18n/i18nContext"

/** The three fixed products of the catalog (UNI-38 Q4, docs/database/00-danh-gia-va-pham-vi.md). Labels only, never a price. */
export const PRODUCT_LABEL: Record<string, { key: string; fallback: string }> = {
  MULTI_DAY: { key: "ticket.productDay", fallback: "Vé ngày" },
  MULTI_WEEK: { key: "ticket.productWeek", fallback: "Vé tuần" },
  MULTI_MONTH: { key: "ticket.productMonth", fallback: "Vé tháng liên thông" },
}

export const PRODUCT_CODES = Object.keys(PRODUCT_LABEL) as (keyof typeof PRODUCT_LABEL)[]

/** The display name of a product code, falling back to the code itself if it is ever an unknown one. */
export function productLabel(t: Translate, productCode: string): string {
  const label = PRODUCT_LABEL[productCode]
  return label ? t(label.key, { fallback: label.fallback }) : productCode
}
