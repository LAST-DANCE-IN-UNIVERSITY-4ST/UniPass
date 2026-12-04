"use client"

import { useEffect, useState } from "react"
import Link from "next/link"
import { useParams } from "next/navigation"
import { ArrowLeftOutlined, RobotOutlined } from "@ant-design/icons"
import { Alert, Spin } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listVersions } from "../../../services/aiModelService"
import type { JourneyModelCard } from "../../../types/aiModel"
import { VersionReport } from "./VersionReport"

/** The one detail page of a version: the same report as the overview tab. UNI-91 SPECS 1.55, 1.62. */
export function VersionEvaluationScreen() {
  const { t } = useTranslation()
  const params = useParams<{ versionId: string }>()
  const versionId = decodeURIComponent(params.versionId ?? "")
  const [card, setCard] = useState<JourneyModelCard | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    const run = async () => {
      try {
        const versions = await listVersions()
        if (!cancelled) {
          setCard(versions.find((v) => v.versionId === versionId) ?? null)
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
  }, [versionId, t])

  return (
    <div className="flex w-full flex-col gap-4">
      <PageHero
        icon={RobotOutlined}
        title={card ? `${t("aiModels.evaluationTitle", { fallback: "Chi tiết phiên bản" })}: ${card.label || card.modelVersion}` : t("aiModels.evaluationTitle", { fallback: "Chi tiết phiên bản" })}
        subtitle={card?.datasetName ?? ""}
      />
      <Link href="/ai-models" className="inline-flex w-fit items-center gap-2 text-sm text-primary">
        <ArrowLeftOutlined aria-hidden />
        {t("aiModels.evaluationBack", { fallback: "Về danh sách mô hình" })}
      </Link>
      {error ? <Alert type="error" showIcon title={error} /> : null}
      <Spin spinning={loading}>
        {!loading && !error && card === null ? <Alert type="warning" showIcon title={t("aiModels.evaluationNotFound", { fallback: "Không tìm thấy phiên bản này." })} /> : null}
        {card ? (
          <VersionReport card={card} />
        ) : null}
      </Spin>
    </div>
  )
}
