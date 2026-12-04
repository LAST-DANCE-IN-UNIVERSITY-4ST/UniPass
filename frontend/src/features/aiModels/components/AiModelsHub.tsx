"use client"

import { useState } from "react"
import { RobotOutlined, SafetyCertificateOutlined } from "@ant-design/icons"
import { Tabs } from "antd"
import { AI_ONLY_ROLES } from "../../../components/layout/navConfig"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { useAuthStore } from "../../../stores/authStore"
import { GuardPanel } from "../guard/GuardPanel"
import { AiModelScreen } from "./AiModelScreen"

type HubTab = "models" | "guard"

/**
 * The AI page has two separate parts. "Quản lý model" is the journey-suggestion model screen of Kiên (AiModelScreen, unchanged).
 * "AI Guard" is the fraud-alert model registry of Tuấn Anh (UNI-97). The two accounts AI_TRAINER and AI_APPROVER work only on the
 * AI Guard (UNI-97 Q39 a), so for them the first tab is not shown and its data is never requested.
 */
export function AiModelsHub() {
  const { t } = useTranslation()
  const roles = useAuthStore((s) => s.user?.roles)
  const aiOnly = Boolean(roles?.length) && (roles ?? []).every((r) => AI_ONLY_ROLES.includes(r))
  const [tab, setTab] = useState<HubTab>("models")

  const guard = (
    <div className="flex w-full flex-col gap-4">
      <PageHero
        icon={SafetyCertificateOutlined}
        title={t("aiModels.kind.guard", { fallback: "AI Guard (cảnh báo gian lận)" })}
        subtitle={t("guard.subtitle", { fallback: "Mô hình chấm điểm rủi ro gian lận: huấn luyện, chạy song song, duyệt và đưa vào chạy." })}
      />
      <Tabs
        items={(["BUS", "METRO"] as const).map((mode) => ({
          key: mode,
          label: mode === "BUS" ? t("guard.mode.bus", { fallback: "Xe buýt" }) : t("guard.mode.metro", { fallback: "Metro" }),
          children: <GuardPanel mode={mode} />,
        }))}
      />
    </div>
  )

  if (aiOnly) return guard

  return (
    <Tabs
      activeKey={tab}
      onChange={(key) => setTab(key as HubTab)}
      items={[
        {
          key: "models",
          label: (
            <span>
              <RobotOutlined /> {t("aiModels.kind.journey", { fallback: "Quản lý model" })}
            </span>
          ),
          children: <AiModelScreen />,
        },
        {
          key: "guard",
          label: (
            <span>
              <SafetyCertificateOutlined /> {t("aiModels.kind.guard", { fallback: "AI Guard (cảnh báo gian lận)" })}
            </span>
          ),
          children: guard,
        },
      ]}
    />
  )
}
