"use client"

import { Suspense, useEffect } from "react"
import Link from "next/link"
import { useRouter, useSearchParams } from "next/navigation"
import { QrcodeOutlined, ScheduleOutlined } from "@ant-design/icons"
import { Button, Tabs } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { MyCardPanel } from "../../card/components/MyCardPanel"
import { MyTicketsList } from "./MyTicketsList"

type TicketsTab = "qr" | "bought"

/** `?tab=` of the screen; anything else opens the QR code first. */
function ticketsTabOf(value: string | null): TicketsTab {
  return value === "bought" ? "bought" : "qr"
}

/** An old link to the buy tab lands on the home page, where buying now lives. */
function BuyRedirect() {
  const router = useRouter()
  const params = useSearchParams()
  useEffect(() => {
    if (params.get("tab") === "buy") router.replace("/home#buy")
  }, [params, router])
  return null
}

/** The tabs themselves, in a child so the search params sit under Suspense. */
function TicketsTabs() {
  const { t } = useTranslation()
  const router = useRouter()
  const params = useSearchParams()
  const active = ticketsTabOf(params.get("tab"))

  return (
    <Tabs
      activeKey={active}
      onChange={(key) => router.replace(ticketsTabOf(key) === "qr" ? "/tickets" : "/tickets?tab=bought", { scroll: false })}
      items={[
        {
          key: "qr",
          label: (
            <span className="inline-flex items-center gap-1.5 font-semibold">
              <QrcodeOutlined aria-hidden />
              {t("ticket.tabQr", { fallback: "Mã QR đi xe" })}
            </span>
          ),
          children: <MyCardPanel />,
        },
        {
          key: "bought",
          label: (
            <span className="inline-flex items-center gap-1.5 font-semibold">
              <ScheduleOutlined aria-hidden />
              {t("ticket.tabBought", { fallback: "Vé đã mua" })}
            </span>
          ),
          children: (
            <div className="flex flex-col gap-4">
              <div>
                <div className="flex flex-wrap gap-2">
                  <Link href="/wallet?tab=topup">
                    <Button type="primary">{t("ticket.singleRide", { fallback: "Vé lượt" })}</Button>
                  </Link>
                  <Link href="/home#buy">
                    <Button>{t("ticket.buyAnother", { fallback: "Mua vé khác" })}</Button>
                  </Link>
                </div>
              </div>
              <MyTicketsList />
            </div>
          ),
        },
      ]}
    />
  )
}

/** "Vé của tôi": the ride QR code first, the tickets already bought beside it. Buying is on the home page (UNI-90). */
export function TicketsScreen() {
  const { t } = useTranslation()

  return (
    <div className="flex flex-col gap-4">
      <PageHero
        compact
        title={t("ticket.myTicketsTitle", { fallback: "Vé của tôi" })}
        subtitle={t("ticket.myTicketsSubtitle", {
          fallback: "Mở mã QR để quẹt khi lên tàu, xe, hoặc xem lại các vé đã mua.",
        })}
        icon={QrcodeOutlined}
      />
      <Suspense fallback={null}>
        <BuyRedirect />
        <TicketsTabs />
      </Suspense>
    </div>
  )
}
