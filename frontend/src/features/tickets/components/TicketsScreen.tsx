"use client"

import { ShoppingOutlined } from "@ant-design/icons"
import { Tabs } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { BuyTicketFlow } from "./BuyTicketFlow"
import { MyTicketsList } from "./MyTicketsList"

/** Hero + 2 tabs: buy a ticket, and the rider's own purchased tickets (UNI-72 Q1, Q9/Q10). */
export function TicketsScreen() {
  const { t } = useTranslation()

  return (
    <div className="flex flex-col gap-4">
      <PageHero title={t("ticket.buyTitle", { fallback: "Mua vé" })} icon={ShoppingOutlined} />
      <Tabs
        defaultActiveKey="buy"
        items={[
          { key: "buy", label: t("ticket.buyTab", { fallback: "Mua vé" }), children: <BuyTicketFlow /> },
          { key: "mine", label: t("ticket.myTicketsTab", { fallback: "Vé đã mua" }), children: <MyTicketsList /> },
        ]}
      />
    </div>
  )
}
