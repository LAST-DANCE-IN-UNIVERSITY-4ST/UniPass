"use client"

import type { ComponentType } from "react"
import Link from "next/link"
import { CompassOutlined, HomeOutlined, ScheduleOutlined, WalletOutlined } from "@ant-design/icons"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { MyCardPanel } from "../../card/components/MyCardPanel"

type QuickAction = {
  key: string
  href: string
  labelKey: string
  fallback: string
  icon: ComponentType<{ className?: string }>
}

const QUICK_ACTIONS: readonly QuickAction[] = [
  { key: "topup", href: "/wallet?tab=topup", labelKey: "home.actionTopUp", fallback: "Nạp tiền", icon: WalletOutlined },
  { key: "buy", href: "/tickets?tab=buy", labelKey: "home.actionBuy", fallback: "Mua vé", icon: ScheduleOutlined },
  { key: "trips", href: "/trips", labelKey: "home.actionTrips", fallback: "Chuyến đi", icon: CompassOutlined },
]

/**
 * The passenger's first screen: the three things done most often, then the virtual card with its rotating QR and the
 * ticket in use (or the balance when no ticket is held). UNI-80 Q2, Q5.
 */
export function PassengerHome() {
  const { t } = useTranslation()

  return (
    <div className="flex w-full flex-col gap-3 sm:gap-4">
      <PageHero
        compact
        title={t("home.title", { fallback: "Trang chủ" })}
        subtitle={t("home.subtitle", { fallback: "Đưa mã QR ra cổng để đi. Nạp tiền và mua vé ngay bên dưới." })}
        icon={HomeOutlined}
        hideBreadcrumb
      />
      <nav
        aria-label={t("home.actionsLabel", { fallback: "Việc hay làm" })}
        className="grid w-full grid-cols-3 gap-2 sm:mx-auto sm:max-w-lg sm:gap-3"
      >
        {QUICK_ACTIONS.map((action) => {
          const Icon = action.icon
          return (
            <Link
              key={action.key}
              href={action.href}
              className="flex min-h-16 flex-col items-center justify-center gap-1 rounded-xl border border-border bg-surface px-1.5 py-2.5 text-center text-xs font-semibold text-text shadow-card transition-colors hover:border-primary hover:text-primary sm:min-h-[4.5rem] sm:px-2 sm:py-3 sm:text-sm"
            >
              <span aria-hidden className="text-lg text-primary sm:text-xl">
                <Icon />
              </span>
              <span className="leading-tight">{t(action.labelKey, { fallback: action.fallback })}</span>
            </Link>
          )
        })}
      </nav>
      <MyCardPanel />
    </div>
  )
}
