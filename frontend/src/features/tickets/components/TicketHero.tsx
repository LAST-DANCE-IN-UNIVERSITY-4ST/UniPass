"use client"

import { IdcardOutlined } from "@ant-design/icons"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"

/** Ticket banner: shared scenic hero with the three trust chips from `assets/image.png`. */
export function TicketHero() {
  const { t } = useTranslation()
  return (
    <PageHero
      title={t("ticket.heroTitle", { fallback: "Mua vé liên thông" })}
      subtitle={t("ticket.heroSubtitle", {
        fallback: "Vé ngày, tuần hoặc tháng dùng chung xe buýt và metro. Thanh toán từ ví điện tử.",
      })}
      icon={IdcardOutlined}
      chips={[
        t("ticket.chipFast", { fallback: "Nhanh chóng" }),
        t("ticket.chipConvenient", { fallback: "Tiện lợi" }),
        t("ticket.chipSafe", { fallback: "An toàn" }),
      ]}
    />
  )
}
