"use client"

import { useCallback, useEffect, useState } from "react"
import Link from "next/link"
import { HomeOutlined, QrcodeOutlined } from "@ant-design/icons"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { activateAppQr, listMyFareMedia } from "../../../services/fareMediumService"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { BuyTicketFlow } from "../../tickets/components/BuyTicketFlow"
import { BuyConsentDialog } from "./BuyConsentDialog"
import { EntitlementRegistrationFlow } from "./EntitlementRegistrationFlow"
import { HomeIntentChooser } from "./HomeIntentChooser"
import type { CarriedCccd } from "../../identity/lib/carriedCccd"

type HomeFlow = "choose" | "buy" | "benefit"

export function PassengerHome() {
  const { t } = useTranslation()
  const [hasCard, setHasCard] = useState<boolean | null>(null)
  const [cardKey, setCardKey] = useState(0)
  const [flowBusy, setFlowBusy] = useState(false)
  const [flow, setFlow] = useState<HomeFlow>("choose")
  const [consentOpen, setConsentOpen] = useState(false)
  const [consentTarget, setConsentTarget] = useState<Exclude<HomeFlow, "choose"> | null>(null)
  const [homeEkycConsent, setHomeEkycConsent] = useState(false)
  const [seniorFromBuy, setSeniorFromBuy] = useState(false)
  const [carriedCccd, setCarriedCccd] = useState<CarriedCccd | null>(null)

  const openConsentFor = useCallback((target: Exclude<HomeFlow, "choose">) => {
    if (homeEkycConsent) {
      setFlow(target)
      if (target === "buy" && typeof window !== "undefined") {
        window.history.replaceState(null, "", "#buy")
        document.getElementById("home-flow")?.scrollIntoView({ behavior: "smooth", block: "start" })
      }
      return
    }
    setConsentTarget(target)
    setConsentOpen(true)
  }, [homeEkycConsent])

  const openBuy = useCallback(() => {
    openConsentFor("buy")
  }, [openConsentFor])

  useEffect(() => {
    if (typeof window === "undefined") return
    if (window.location.hash === "#buy") openBuy()
  }, [openBuy])

  const openBenefit = useCallback(() => {
    setSeniorFromBuy(false)
    setCarriedCccd(null)
    openConsentFor("benefit")
  }, [openConsentFor])

  const cancelConsent = useCallback(() => {
    setConsentOpen(false)
    setConsentTarget(null)
    if (typeof window !== "undefined" && window.location.hash === "#buy") {
      window.history.replaceState(null, "", window.location.pathname)
    }
  }, [])

  const acceptConsent = useCallback(() => {
    const target = consentTarget ?? "buy"
    setConsentOpen(false)
    setConsentTarget(null)
    setHomeEkycConsent(true)
    setFlow(target)
    if (typeof window !== "undefined") {
      if (target === "buy") window.history.replaceState(null, "", "#buy")
      else window.history.replaceState(null, "", window.location.pathname)
      document.getElementById("home-flow")?.scrollIntoView({ behavior: "smooth", block: "start" })
    }
  }, [consentTarget])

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

  const activateCard = useCallback(() => {
    void (async () => {
      try {
        const cards = await listMyFareMedia()
        if (!cards.some((card) => card.mediumType === "APP_QR" && card.status === "ACTIVE")) {
          const account = await fetchMyTransitAccount()
          await activateAppQr(account.transitAccountId)
        }
      } catch {
        // Card panel offers activate when this could not run.
      } finally {
        setCardKey((value) => value + 1)
      }
    })()
  }, [])

  const backToChooser = useCallback(() => {
    setSeniorFromBuy(false)
    setCarriedCccd(null)
    setFlow("choose")
    if (typeof window !== "undefined") window.history.replaceState(null, "", window.location.pathname)
  }, [])

  const showQrLink = !flowBusy && hasCard && flow === "choose"

  return (
    <div className="flex w-full flex-col gap-3 sm:gap-4">
      <PageHero
        compact
        title={t("home.title", { fallback: "Trang chủ" })}
        subtitle={t("home.subtitle", { fallback: "Mua vé hoặc đăng ký ưu tiên." })}
        icon={HomeOutlined}
        hideBreadcrumb
      />
      <BuyConsentDialog open={consentOpen} onCancel={cancelConsent} onAccepted={acceptConsent} />
      <section
        id="home-flow"
        aria-label={t("home.mainSection", { fallback: "Dịch vụ chính" })}
        className="scroll-mt-20"
      >
        {flow === "choose" ? (
          <HomeIntentChooser onBuyTicket={openBuy} onRegisterBenefit={openBenefit} />
        ) : null}
        {flow === "buy" ? (
          <BuyTicketFlow
            onPurchased={activateCard}
            onIdentityVerified={activateCard}
            onBusyChange={setFlowBusy}
            onBack={backToChooser}
            skipEkycConsent={homeEkycConsent}
            onSwitchToFreePass={(draft) => {
              setCarriedCccd(draft)
              setSeniorFromBuy(true)
              setFlow("benefit")
              if (typeof window !== "undefined") window.history.replaceState(null, "", window.location.pathname)
            }}
          />
        ) : null}
        {flow === "benefit" ? (
          <EntitlementRegistrationFlow
            onIdentityVerified={activateCard}
            onBusyChange={setFlowBusy}
            onBack={backToChooser}
            onBuyTicket={() => {
              setFlow("buy")
              if (typeof window !== "undefined") {
                window.history.replaceState(null, "", "#buy")
                document.getElementById("home-flow")?.scrollIntoView({ behavior: "smooth", block: "start" })
              }
            }}
            skipEkycConsent={homeEkycConsent}
            seniorFromBuy={seniorFromBuy}
            carriedCccd={carriedCccd}
          />
        ) : null}
      </section>
      {showQrLink ? (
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