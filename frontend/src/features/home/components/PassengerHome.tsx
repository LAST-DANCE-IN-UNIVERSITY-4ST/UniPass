"use client"

import { useCallback, useEffect, useState, type ComponentType } from "react"
import Link from "next/link"
import { CompassOutlined, HomeOutlined, QrcodeOutlined, ScheduleOutlined, WalletOutlined } from "@ant-design/icons"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { activateAppQr, listMyFareMedia } from "../../../services/fareMediumService"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { BuyTicketFlow } from "../../tickets/components/BuyTicketFlow"

type QuickAction = {
  key: string
  href: string
  labelKey: string
  fallback: string
  icon: ComponentType<{ className?: string }>
}

const QUICK_ACTIONS: readonly QuickAction[] = [
  { key: "topup", href: "/wallet?tab=topup", labelKey: "home.actionTopUp", fallback: "Nạp tiền", icon: WalletOutlined },
  { key: "buy", href: "/home#buy", labelKey: "home.actionBuy", fallback: "Mua vé", icon: ScheduleOutlined },
  { key: "trips", href: "/trips", labelKey: "home.actionTrips", fallback: "Chuyến đi", icon: CompassOutlined },
]

/**
 * The passenger's first screen: the three things done most often, then buying a ticket. The ride QR code lives in "Vé của tôi"
 * (/tickets); a link to it shows here once the card is active. UNI-80 Q2, Q5; UNI-90.
 */
export function PassengerHome() {
  const { t } = useTranslation()
  // The QR card shows only for a rider who holds an ACTIVE card. A new rider buys on this page, and the card is activated when
  // the last step (verification, benefit, payment) is done (UNI-90).
  const [hasCard, setHasCard] = useState<boolean | null>(null)
  const [cardKey, setCardKey] = useState(0)
  // While the rider is verifying or paying, no QR shows: the QR comes only after the last step (UNI-90).
  const [buying, setBuying] = useState(false)

  useEffect(() => {
    let cancelled = false
    void listMyFareMedia()
      .then((cards) => {
        if (!cancelled) setHasCard(cards.some((card) => card.mediumType === "APP_QR" && card.status === "ACTIVE"))
      })
      .catch(() => {
        if (!cancelled) setHasCard(false)
      })
    return () => {
      cancelled = true
    }
  }, [cardKey])

  // The QR card is activated as soon as the citizen ID is verified and again after a purchase (no ticket needed first).
  const activateCard = useCallback(() => {
    void (async () => {
      try {
        const cards = await listMyFareMedia()
        if (!cards.some((card) => card.mediumType === "APP_QR" && card.status === "ACTIVE")) {
          const account = await fetchMyTransitAccount()
          await activateAppQr(account.transitAccountId)
        }
      } catch {
        // The card panel offers its own activate button when this could not run.
      } finally {
        setCardKey((value) => value + 1)
      }
    })()
  }, [])

  return (
    <div className="flex w-full flex-col gap-3 sm:gap-4">
      <PageHero
        compact
        title={t("home.title", { fallback: "Trang chủ" })}
        subtitle={t("home.subtitle", { fallback: "Mua vé ngay bên dưới. Mã QR đi tàu, xe nằm ở mục Vé của tôi." })}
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
      <section id="buy" aria-label={t("home.buySection", { fallback: "Mua vé" })} className="scroll-mt-20">
        <BuyTicketFlow onPurchased={activateCard} onIdentityVerified={activateCard} onBusyChange={setBuying} />
      </section>
      {buying ? null : hasCard ? (
        <Link
          href="/tickets"
          className="flex items-center justify-between gap-3 rounded-xl border border-primary-border bg-primary-soft px-4 py-3 text-sm font-semibold text-text shadow-card transition-colors hover:border-primary"
        >
          <span className="inline-flex items-center gap-2">
            <QrcodeOutlined aria-hidden className="text-lg text-primary" />
            {t("home.qrReady", { fallback: "Mã QR đi xe của bạn đã sẵn sàng" })}
          </span>
          <span className="text-primary">{t("home.openQr", { fallback: "Mở mã QR" })}</span>
        </Link>
      ) : null}
    </div>
  )
}
