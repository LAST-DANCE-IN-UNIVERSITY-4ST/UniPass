"use client"

import { ShoppingOutlined } from "@ant-design/icons"
import { Tabs } from "antd"
import { HeroBanner } from "../../../components/layout/HeroBanner"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { BuyTicketFlow } from "./BuyTicketFlow"
import { MyTicketsList } from "./MyTicketsList"

/** Hero + 2 tabs: buy a ticket, and the rider's own purchased tickets (UNI-72 Q1, Q9/Q10; UNI-75 Q11, Q12). */
export function TicketsScreen() {
  const { t } = useTranslation()

  return (
    <div className="flex flex-col gap-4">
      <PageHero title={t("ticket.buyTitle", { fallback: "Mua vé" })} icon={ShoppingOutlined} />
      <HeroBanner
        title={t("ticket.heroTitle", { fallback: "Mua vé phương tiện công cộng" })}
        subtitle={t("ticket.heroSubtitle", { fallback: "Một vé dùng chung xe buýt và metro, thanh toán ngay từ ví điện tử." })}
        icon={ShoppingOutlined}
      />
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
