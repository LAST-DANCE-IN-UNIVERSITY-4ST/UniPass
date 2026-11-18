import { useRouter } from "expo-router"
import { useState } from "react"
import { Screen, Segmented } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { MyQrPanel } from "../card/MyQrPanel"
import { MyTickets } from "./MyTickets"

type Tab = "qr" | "bought"

/** "Vé của tôi": the ride QR code first, the tickets already bought beside it, the same as the web. Buying is on the home screen (UNI-90). */
export function TicketsScreen() {
  const { t } = useTranslation()
  const router = useRouter()
  const [tab, setTab] = useState<Tab>("qr")
  const [refreshToken, setRefreshToken] = useState(0)
  return (
    <Screen
      title={t("ticket.myTicketsTitle", { fallback: "Vé của tôi" })}
      subtitle={t("ticket.myTicketsSubtitle", { fallback: "Mở mã QR để quẹt khi lên tàu, xe, hoặc xem lại các vé đã mua." })}
      icon="qrcode"
      onRefresh={() => setRefreshToken((value) => value + 1)}
    >
      <Segmented<Tab>
        value={tab}
        onChange={setTab}
        options={[
          { value: "qr", label: t("ticket.tabQr", { fallback: "Mã QR đi xe" }) },
          { value: "bought", label: t("ticket.tabBought", { fallback: "Vé đã mua" }) },
        ]}
      />
      {tab === "qr" ? <MyQrPanel refreshToken={refreshToken} /> : <MyTickets refreshToken={refreshToken} onBuy={() => router.push("/home")} />}
    </Screen>
  )
}
