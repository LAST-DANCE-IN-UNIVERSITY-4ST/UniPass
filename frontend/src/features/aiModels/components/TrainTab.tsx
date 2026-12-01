"use client"

import { useState } from "react"
import { ApartmentOutlined, ClusterOutlined, ExperimentOutlined, FundOutlined, RiseOutlined } from "@ant-design/icons"
import { Alert, App, Button, Card, Select, Tag } from "antd"
import type { ComponentType } from "react"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { trainModel } from "../../../services/aiModelService"
import { ALGORITHMS, type Algorithm, type DatasetCard, type JourneyModelCard } from "../../../types/aiModel"
import { algorithmHint, algorithmName } from "../lib/labels"
import { outOf100, verdictVsHand } from "../lib/modelView"
import { StatTile } from "./StatTile"

const ALGORITHM_ICON: Record<Algorithm, ComponentType<{ className?: string }>> = {
  LOGIT: FundOutlined,
  DECISION_TREE: ApartmentOutlined,
  RANDOM_FOREST: ClusterOutlined,
  GRADIENT_BOOSTING: RiseOutlined,
}

type TrainTabProps = {
  datasets: DatasetCard[]
  canManage: boolean
  onTrained: (card: JourneyModelCard) => void
  onOpenVersions: () => void
}

/** "Huấn luyện": pick a dataset, tap one of four algorithm cards, train. The result is a version that is not in service until chosen on the versions tab. UNI-91 SPECS 1.40. */
export function TrainTab({ datasets, canManage, onTrained, onOpenVersions }: TrainTabProps) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [datasetId, setDatasetId] = useState<string>(datasets.find((d) => d.source === "BUILT_IN")?.datasetId ?? datasets[0]?.datasetId ?? "")
  const [algorithm, setAlgorithm] = useState<Algorithm>("LOGIT")
  const [busy, setBusy] = useState(false)
  const [result, setResult] = useState<JourneyModelCard | null>(null)
  const [error, setError] = useState<string | null>(null)

  const run = async () => {
    setBusy(true)
    setError(null)
    try {
      const card = await trainModel({ datasetId, algorithm })
      setResult(card)
      onTrained(card)
      message.success(t("aiModels.trainDone", { fallback: "Đã huấn luyện phiên bản {{v}}.", v: card.modelVersion }))
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("aiModels.trainError", { fallback: "Không huấn luyện được. Vui lòng thử lại." }))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="flex flex-col gap-4">
      <Card className="border-border shadow-card" title={t("aiModels.trainTitle", { fallback: "Huấn luyện phiên bản mới" })}>
        <div className="flex flex-col gap-5">
          <div className="flex flex-col gap-2">
            <span className="text-sm font-semibold text-text">{t("aiModels.trainStep1", { fallback: "1. Dữ liệu" })}</span>
            <Select
              value={datasetId}
              onChange={setDatasetId}
              className="w-full max-w-md"
              size="large"
              options={datasets.map((d) => ({
                value: d.datasetId,
                label: t("aiModels.datasetOption", { fallback: "{{name}} ({{n}})", name: d.name, n: d.nQueries }),
              }))}
            />
          </div>

          <div className="flex flex-col gap-2">
            <span className="text-sm font-semibold text-text">{t("aiModels.trainStep2", { fallback: "2. Thuật toán" })}</span>
            <div role="radiogroup" className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              {ALGORITHMS.map((a) => {
                const Icon = ALGORITHM_ICON[a]
                const selected = a === algorithm
                return (
                  <button
                    key={a}
                    type="button"
                    role="radio"
                    aria-checked={selected}
                    onClick={() => setAlgorithm(a)}
                    className={`flex min-h-16 cursor-pointer items-center gap-3 rounded-2xl border bg-surface p-3 text-left transition-shadow ${
                      selected ? "border-primary shadow-card" : "border-border"
                    }`}
                  >
                    <Icon className={`text-2xl ${selected ? "text-primary" : "text-text-muted"}`} />
                    <span className="flex min-w-0 flex-col">
                      <span className="font-semibold text-text">{algorithmName(a, t)}</span>
                      <span className="text-sm text-text-muted">{algorithmHint(a, t)}</span>
                    </span>
                  </button>
                )
              })}
            </div>
            {algorithm !== "LOGIT" ? (
              <span className="text-xs text-text-muted">{t("aiModels.noFactorSplit", { fallback: "Trang tìm đường sẽ chỉ hiện xác suất, không hiện thanh từng yếu tố." })}</span>
            ) : null}
          </div>

          {canManage ? (
            <Button type="primary" size="large" icon={<ExperimentOutlined />} loading={busy} disabled={!datasetId} onClick={run} className="self-start">
              {t("aiModels.trainButton", { fallback: "Huấn luyện" })}
            </Button>
          ) : (
            <Alert type="info" showIcon title={t("aiModels.noManage", { fallback: "Bạn chỉ có quyền xem." })} />
          )}
          {error ? <Alert type="error" showIcon title={error} /> : null}
        </div>
      </Card>

      {result ? (
        <Card className="border-border shadow-card" title={t("aiModels.trainResult", { fallback: "Kết quả: {{v}} · {{algo}}", v: result.modelVersion, algo: algorithmName(result.algorithm, t) })}>
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <StatTile primary label={t("aiModels.kpi.hits", { fallback: "AI chọn đúng" })} value={t("aiModels.outOf", { fallback: "{{n}}/100", n: outOf100(result.metrics.learnedModel.top1) })} />
            <StatTile
              label={t("aiModels.kpi.vsHand", { fallback: "So với trọng số đặt tay" })}
              value={<Tag className="m-0 text-base">{t(`aiModels.verdict.${verdictVsHand(result)}`, { fallback: verdictVsHand(result) })}</Tag>}
            />
          </div>
          <Alert
            className="mt-4"
            type={result.active ? "success" : "info"}
            showIcon
            title={result.active ? t("aiModels.trainActive", { fallback: "Đã đưa vào phục vụ (phiên bản đầu tiên)." }) : t("aiModels.trainNotActive", { fallback: "Chưa phục vụ hành khách." })}
            action={
              result.active ? null : (
                <Button size="small" onClick={onOpenVersions}>
                  {t("aiModels.openVersions", { fallback: "Đến tab Phiên bản" })}
                </Button>
              )
            }
          />
        </Card>
      ) : null}
    </div>
  )
}
