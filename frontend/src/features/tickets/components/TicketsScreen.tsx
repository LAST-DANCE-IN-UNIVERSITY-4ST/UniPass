"use client"

import { Tabs } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { BuyTicketFlow } from "./BuyTicketFlow"
import { MyTicketsList } from "./MyTicketsList"
import { PublishedTimetable } from "../../timetable/components/PublishedTimetable"
import { RouteExplorer } from "./RouteExplorer"
import { TicketHero } from "./TicketHero"

/** Hero + tabs: buy, my tickets, and route/stop explorer with map. */
export function TicketsScreen() {
  const { t } = useTranslation()

  return (
    <div className="flex flex-col gap-5">
      <TicketHero />
      <Tabs
        defaultActiveKey="timetable"
        items={[
          {
            key: "timetable",
            label: t("ticket.timetableTab", { fallback: "Tìm chuyến" }),
            children: <PublishedTimetable showHero={false} />,
          },
          {
            key: "routes",
            label: t("ticket.routesTab", { fallback: "Tuyến & bản đồ" }),
            children: <RouteExplorer />,
          },
          { key: "buy", label: t("ticket.buyTab", { fallback: "Mua vé" }), children: <BuyTicketFlow /> },
          { key: "mine", label: t("ticket.myTicketsTab", { fallback: "Vé đã mua" }), children: <MyTicketsList /> },
        ]}
      />
    </div>
  )
}
