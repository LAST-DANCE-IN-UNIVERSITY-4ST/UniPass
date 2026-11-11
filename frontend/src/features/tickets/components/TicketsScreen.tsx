"use client"

import { Suspense } from "react"
import { useRouter, useSearchParams } from "next/navigation"
import { ScheduleOutlined } from "@ant-design/icons"
import { Tabs } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { BuyTicketFlow } from "./BuyTicketFlow"
import { MyTicketsList } from "./MyTicketsList"

type TicketTab = "mine" | "buy"

function tabOf(value: string | null): TicketTab {
  return value === "buy" ? "buy" : "mine"
}

function TicketsTabs() {
  const { t } = useTranslation()
  const router = useRouter()
  const params = useSearchParams()
  const active = tabOf(params.get("tab"))

  return (
    <Tabs
      activeKey={active}
      onChange={(key) => router.replace(`/tickets?tab=${tabOf(key)}`)}
      items={[
        { key: "mine", label: t("ticket.myTicketsTab", { fallback: "Vé của tôi" }), children: <MyTicketsList /> },
        { key: "buy", label: t("ticket.buyTab", { fallback: "Mua vé" }), children: <BuyTicketFlow /> },
      ]}
    />
  )
}

/** Two tabs: the rider's tickets and buying a new one. Route search and the timetable moved to /trips (UNI-80 Q2, Q9). */
export function TicketsScreen() {
  const { t } = useTranslation()

  return (
    <div className="flex flex-col gap-4">
      <PageHero
        compact
        title={t("ticket.pageTitle", { fallback: "Vé" })}
        subtitle={t("ticket.pageSubtitle", {
          fallback: "Vé ngày, tuần hoặc tháng dùng chung xe buýt và metro, thanh toán từ ví.",
        })}
        icon={ScheduleOutlined}
      />
      <Suspense fallback={null}>
        <TicketsTabs />
      </Suspense>
    </div>
  )
}
