"use client"

import { BellOutlined } from "@ant-design/icons"
import { PageHero } from "../../../components/layout/PageHero"
import { NotificationInbox } from "../../../features/notifications/components/NotificationInbox"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function NotificationsPage() {
  const { t } = useTranslation()
  return (
    <div className="flex flex-col gap-4">
      <PageHero
        title={t("notifications.title", { fallback: "Thông báo" })}
        subtitle={t("notifications.subtitle", { fallback: "Thông báo về hồ sơ, vé, chuyến đi, ví và công việc duyệt của bạn." })}
        icon={BellOutlined}
      />
      <NotificationInbox />
    </div>
  )
}
