import { useLocalSearchParams } from "expo-router"
import { useState } from "react"
import { Screen, Segmented } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { BuyTicket } from "./BuyTicket"
import { MyTickets } from "./MyTickets"

type Tab = "mine" | "buy"

/** Two tabs: the rider's tickets and buying a new one (UNI-80 Q2). Route search and the timetable are on the Trips tab. */
export function TicketsScreen() {
  const { t } = useTranslation()
  const params = useLocalSearchParams<{ tab?: string }>()
  const [tab, setTab] = useState<Tab>(params.tab === "buy" ? "buy" : "mine")
  const [refreshToken, setRefreshToken] = useState(0)
  return (
    <Screen
      title={t("ticket.pageTitle", { fallback: "Vé" })}
      subtitle={t("ticket.pageSubtitle", { fallback: "Vé ngày, tuần hoặc tháng dùng chung xe buýt và metro, thanh toán từ ví." })}
      icon="schedule"
      onRefresh={() => setRefreshToken((value) => value + 1)}
    >
      <Segmented<Tab>
        value={tab}
        onChange={setTab}
        options={[
          { value: "mine", label: t("ticket.myTicketsTab", { fallback: "Vé của tôi" }) },
          { value: "buy", label: t("ticket.buyTab", { fallback: "Mua vé" }) },
        ]}
      />
      {tab === "mine" ? <MyTickets refreshToken={refreshToken} onBuy={() => setTab("buy")} /> : <BuyTicket onBought={() => setRefreshToken((value) => value + 1)} />}
    </Screen>
  )
}
