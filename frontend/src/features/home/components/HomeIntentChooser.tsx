"use client"

import { RightOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"

type Props = {
  onBuyTicket: () => void
  onRegisterBenefit: () => void
}

const cardClass =
  "group relative flex w-full items-center justify-between gap-4 rounded-2xl border border-border bg-surface px-5 py-5 text-left shadow-card transition-all duration-200 ease-out hover:-translate-y-1 hover:border-primary hover:shadow-popover focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary active:translate-y-0 sm:px-6 sm:py-6"

/** Trang chủ: hai lựa chọn đồng bộ — nhãn ngắn, hover nổi nhẹ + mũi tên. */
export function HomeIntentChooser({ onBuyTicket, onRegisterBenefit }: Props) {
  const { t } = useTranslation()

  return (
    <div className="grid w-full grid-cols-1 gap-3 sm:mx-auto sm:max-w-xl sm:gap-4">
      <button type="button" onClick={onBuyTicket} className={cardClass}>
        <span className="text-base font-semibold tracking-tight text-text sm:text-lg">
          {t("home.intentBuyTitle", { fallback: "Mua vé" })}
        </span>
        <span
          aria-hidden
          className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-primary-soft text-primary transition-transform duration-200 ease-out group-hover:translate-x-1 group-hover:bg-primary group-hover:text-text-inverse"
        >
          <RightOutlined className="text-sm" />
        </span>
      </button>
      <button type="button" onClick={onRegisterBenefit} className={cardClass}>
        <span className="text-base font-semibold tracking-tight text-text sm:text-lg">
          {t("home.intentBenefitTitle", { fallback: "Đăng ký đối tượng ưu tiên" })}
        </span>
        <span
          aria-hidden
          className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-primary-soft text-primary transition-transform duration-200 ease-out group-hover:translate-x-1 group-hover:bg-primary group-hover:text-text-inverse"
        >
          <RightOutlined className="text-sm" />
        </span>
      </button>
    </div>
  )
}