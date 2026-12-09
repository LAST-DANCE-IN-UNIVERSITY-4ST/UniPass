"use client"

import { useEffect, useState } from "react"
import { RobotOutlined } from "@ant-design/icons"
import { Alert, Spin, Tabs } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { getActiveCard, listDatasets, listVersions } from "../../../services/aiModelService"
import { useAuthStore } from "../../../stores/authStore"
import type { DatasetCard, JourneyModelCard } from "../../../types/aiModel"
import { DatasetsTab } from "./DatasetsTab"
import { VersionReport } from "./VersionReport"
import { TrainTab } from "./TrainTab"
import { VersionsTab } from "./VersionsTab"

type TabKey = "overview" | "datasets" | "train" | "versions"

/**
 * "Mô hình AI": for administrators, in plain words. Four tabs: the model in service (overview), the datasets it can learn from, training
 * a new version with a chosen dataset and algorithm, and the versions with a button to put one in service. UNI-91 SPECS 1.33 to 1.43.
 */
export function AiModelScreen() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const canManage = Boolean(user?.permissions?.includes("AI:MANAGE"))
  const [tab, setTab] = useState<TabKey>("overview")
  const [active, setActive] = useState<JourneyModelCard | null>(null)
  const [versions, setVersions] = useState<JourneyModelCard[]>([])
  const [datasets, setDatasets] = useState<DatasetCard[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const [reloadKey, setReloadKey] = useState(0)
  const reload = () => setReloadKey((key) => key + 1)

  useEffect(() => {
    let cancelled = false
    const run = async () => {
      try {
        const [datasetList, versionList] = await Promise.all([listDatasets(), listVersions()])
        const current = versionList.find((v) => v.active) ?? (await getActiveCard().catch(() => null))
        if (!cancelled) {
          setDatasets(datasetList)
          setVersions(versionList)
          setActive(current)
          setError(null)
        }
      } catch (err) {
        if (!cancelled) {
          setError(err instanceof ApiError && err.message ? err.message : t("aiModels.loadError", { fallback: "Không tải được dữ liệu mô hình." }))
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void run()
    return () => {
      cancelled = true
    }
  }, [reloadKey, t])

  return (
    <div className="flex w-full flex-col gap-4">
      <PageHero
        icon={RobotOutlined}
        title={t("aiModels.title", { fallback: "Mô hình AI" })}
        subtitle={t("aiModels.subtitle", { fallback: "Mô hình xếp hạng hành trình: dữ liệu, huấn luyện, phiên bản và độ chính xác." })}
      />

      {error ? <Alert type="error" showIcon title={error} /> : null}

      <Spin spinning={loading}>
        {!loading && datasets.length > 0 ? (
          <Tabs
            activeKey={tab}
            onChange={(key) => setTab(key as TabKey)}
            items={[
              {
                key: "overview",
                label: t("aiModels.tab.overview", { fallback: "Tổng quan" }),
                children: active ? (
                  <VersionReport card={active} />
                ) : (
                  <Alert type="warning" showIcon title={t("aiModels.noActive", { fallback: "Chưa có phiên bản nào đang phục vụ. Hãy huấn luyện một phiên bản ở tab Huấn luyện." })} />
                ),
              },
              {
                key: "datasets",
                label: t("aiModels.tab.datasets", { fallback: "Tập dữ liệu" }),
                children: <DatasetsTab datasets={datasets} canManage={canManage} onChanged={() => reload()} />,
              },
              {
                key: "train",
                label: t("aiModels.tab.train", { fallback: "Huấn luyện" }),
                children: (
                  <TrainTab
                    datasets={datasets}
                    versionNames={versions.map((v) => v.label ?? "")}
                    canManage={canManage}
                    onTrained={() => reload()}
                  />
                ),
              },
              {
                key: "versions",
                label: t("aiModels.tab.versions", { fallback: "Phiên bản" }),
                children: <VersionsTab versions={versions} canManage={canManage} onChanged={() => reload()} />,
              },
            ]}
          />
        ) : null}
      </Spin>
    </div>
  )
}
