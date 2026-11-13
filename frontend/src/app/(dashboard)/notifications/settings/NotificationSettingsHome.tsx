"use client"

import { SettingOutlined } from "@ant-design/icons"
import { PageHero } from "../../../../components/layout/PageHero"
import { NotificationPreferenceForm } from "../../../../features/notifications/components/NotificationPreferenceForm"
import { useTranslation } from "../../../../lib/i18n/i18nContext"

export default function NotificationSettingsPage() {
  const { t } = useTranslation()
  return (
    <div className="flex flex-col gap-4">
      <PageHero
        title={t("notifications.settingsTitle", { fallback: "Cài đặt thông báo" })}
        subtitle={t("notifications.settingsSubtitle", { fallback: "Chọn cách nhận thông báo qua email và giờ yên tĩnh." })}
        icon={SettingOutlined}
      />
      <NotificationPreferenceForm />
    </div>
  )
}
