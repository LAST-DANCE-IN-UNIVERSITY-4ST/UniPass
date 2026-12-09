"use client"

import { useEffect, useState } from "react"
import Link from "next/link"
import { ExperimentOutlined } from "@ant-design/icons"
import { Alert, App, Button, Card, Input, InputNumber, Select, Slider } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { getTrainingProgress, trainModel } from "../../../services/aiModelService"
import type { DatasetCard, JourneyModelCard, TrainingProgress } from "../../../types/aiModel"
import { DatasetPreview } from "./DatasetPreview"
import { TrainingProgressPanel } from "./TrainingProgressPanel"

const MIN_SPLIT = 50
const MAX_SPLIT = 95
const DEFAULT_SPLIT = 80
const POLL_MS = 400
/** The built-in start of the five common weights, in order in-vehicle, wait, walk, transfers, fare per 1,000 VND (SPECS 1.63). */
const DEFAULT_INITIAL_BETAS = [0.05, 0.1, 0.1, 0.75, 0.19455]

type TrainTabProps = {
  datasets: DatasetCard[]
  /** Names of the versions that already exist, to refuse a repeated name before training. */
  versionNames: string[]
  canManage: boolean
  onTrained: (card: JourneyModelCard) => void
}

/** "Huấn luyện": pick a dataset, the split and the start weights, then train. LOGIT is the only algorithm. The result is a version that is not in service until chosen on the versions tab. UNI-91 SPECS 1.54, Q64. */
export function TrainTab({ datasets, versionNames, canManage, onTrained }: TrainTabProps) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [datasetId, setDatasetId] = useState<string>(datasets.find((d) => d.source === "REAL")?.datasetId ?? datasets[0]?.datasetId ?? "")
  const [versionName, setVersionName] = useState("")
  const [trainPercent, setTrainPercent] = useState<number>(DEFAULT_SPLIT)
  const [initialBetas, setInitialBetas] = useState<number[]>(DEFAULT_INITIAL_BETAS)
  const isDefaultConfig = initialBetas.every((value, index) => value === DEFAULT_INITIAL_BETAS[index])
  const nameKey = (value: string) => value.trim().replace(/\s+/g, " ").toLowerCase()
  const nameTaken = nameKey(versionName) !== "" && versionNames.some((n) => nameKey(n) === nameKey(versionName))
  const resetConfig = () => {
    setInitialBetas(DEFAULT_INITIAL_BETAS)
  }
  const betaLabels = [
    t("aiModels.col.inVehicle", { fallback: "Phút trên xe" }),
    t("aiModels.col.wait", { fallback: "Phút chờ" }),
    t("aiModels.col.walk", { fallback: "Phút đi bộ" }),
    t("aiModels.col.transfers", { fallback: "Lần chuyển" }),
    t("aiModels.betaFare", { fallback: "Cước (nghìn đồng)" }),
  ]
  const [progress, setProgress] = useState<TrainingProgress | null>(null)
  const [busy, setBusy] = useState(false)
  const [result, setResult] = useState<JourneyModelCard | null>(null)
  const [error, setError] = useState<string | null>(null)
  const chosen = datasets.find((d) => d.datasetId === datasetId)

  // While a run is going on, ask the server which step it is on (SPECS 1.60).
  useEffect(() => {
    if (!busy) return undefined
    const timer = window.setInterval(() => {
      getTrainingProgress().then(setProgress).catch(() => undefined)
    }, POLL_MS)
    return () => window.clearInterval(timer)
  }, [busy])

  const run = async () => {
    setBusy(true)
    setError(null)
    setResult(null)
    setProgress(null)
    try {
      const card = await trainModel({
        datasetId,
        trainPercent,
        versionName: versionName.trim() || undefined,
        // Only what differs from the built-in value is sent, so the default run stays exactly the base version's.
        initialBetas: initialBetas.every((value, index) => value === DEFAULT_INITIAL_BETAS[index]) ? undefined : initialBetas,
      })
      setProgress(await getTrainingProgress().catch(() => null))
      setResult(card)
      onTrained(card)
      setVersionName("")
      message.success(t("aiModels.trainDone", { fallback: "Đã huấn luyện phiên bản {{v}}.", v: card.modelVersion }))
    } catch (err) {
      setProgress(await getTrainingProgress().catch(() => null))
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
            {chosen ? <DatasetPreview key={chosen.datasetId} dataset={chosen} /> : null}
          </div>

          <div className="flex flex-col gap-2">
            <span className="text-sm font-semibold text-text">{t("aiModels.trainStep2", { fallback: "2. Mô hình" })}</span>
            <Select
              value="LOGIT"
              className="w-full max-w-md"
              size="large"
              disabled={busy}
              options={[{ value: "LOGIT", label: t("aiModels.modelLogit", { fallback: "LOGIT: mô hình lựa chọn hành trình" }) }]}
              aria-label={t("aiModels.trainStep2", { fallback: "2. Mô hình" })}
            />
            <span className="text-xs text-text-muted">
              {t("aiModels.onlyLogit", { fallback: "Thuật toán: mô hình lựa chọn (LOGIT), có hệ số riêng cho từng loại đối tượng đủ dữ liệu." })}
            </span>
          </div>

          <div className="flex flex-col gap-2">
            <span className="text-sm font-semibold text-text">{t("aiModels.trainStep3", { fallback: "3. Chia dữ liệu" })}</span>
            <div className="flex justify-between text-sm font-semibold">
              <span className="text-primary">{t("aiModels.splitTrain", { fallback: "Học: {{p}}%", p: trainPercent })}</span>
              <span className="text-warning">{t("aiModels.splitTest", { fallback: "Kiểm tra: {{p}}%", p: 100 - trainPercent })}</span>
            </div>
            <div className="flex h-3 w-full overflow-hidden rounded-full" role="img" aria-label={`${trainPercent}/${100 - trainPercent}`}>
              <div className="bg-primary" style={{ width: `${trainPercent}%` }} />
              <div className="bg-warning" style={{ width: `${100 - trainPercent}%` }} />
            </div>
            <div className="flex items-center justify-between gap-3 text-xs text-text-muted">
              <span>{t("aiModels.splitSlider", { fallback: "Tỉ lệ huấn luyện (tập học)" })}</span>
              {chosen ? <span>{t("aiModels.splitRows", { fallback: "{{n}} truy vấn", n: chosen.nQueries })}</span> : null}
            </div>
            <Slider
              min={MIN_SPLIT}
              max={MAX_SPLIT}
              step={5}
              value={trainPercent}
              disabled={busy}
              onChange={setTrainPercent}
              marks={{ [MIN_SPLIT]: `${MIN_SPLIT}%`, [DEFAULT_SPLIT]: `${DEFAULT_SPLIT}%`, [MAX_SPLIT]: `${MAX_SPLIT}%` }}
              aria-label={t("aiModels.splitSlider", { fallback: "Tỉ lệ huấn luyện (tập học)" })}
            />
            <span className="text-xs text-text-muted">
              {t("aiModels.splitHelp", { fallback: "Phần dùng để học, phần còn lại để kiểm tra. Chia theo truy vấn, không truy vấn nào nằm ở cả hai phần." })}
            </span>
          </div>

          <div className="flex flex-col gap-2">
            <span className="text-sm font-semibold text-text">{t("aiModels.trainStep4", { fallback: "4. Cấu hình" })}</span>
            <div className="mt-2 flex flex-col gap-2">
              <span className="text-sm text-text">{t("aiModels.initialBetas", { fallback: "Hệ số xuất phát β₀ (điểm bắt đầu và điểm được kéo về)" })}</span>
              <div className="grid grid-cols-2 gap-3 sm:grid-cols-5">
                {betaLabels.map((label, index) => (
                  <label key={label} className="flex flex-col gap-1 text-xs text-text-muted">
                    {label}
                    <InputNumber
                      min={0}
                      max={10}
                      step={0.01}
                      value={initialBetas[index]}
                      disabled={busy}
                      onChange={(value) => setInitialBetas(initialBetas.map((current, i) => (i === index ? (value ?? DEFAULT_INITIAL_BETAS[index]) : current)))}
                      aria-label={label}
                      className="w-full"
                      style={{ fontSize: 16 }}
                    />
                  </label>
                ))}
              </div>
              <span className="text-xs text-text-muted">
                {t("aiModels.initialBetasHelp", {
                  fallback: "Mặc định là trọng số đặt tay nhân 0,05. Phút chờ và số lần chuyển đi cùng nhau trong dữ liệu nên cần điểm kéo về để không ra hệ số âm.",
                })}
              </span>
            </div>

            {isDefaultConfig ? null : (
              <Button onClick={resetConfig} disabled={busy} className="self-start">
                {t("aiModels.resetConfig", { fallback: "Về mặc định" })}
              </Button>
            )}
          </div>

          <div className="flex flex-col gap-2">
            <span className="text-sm font-semibold text-text">{t("aiModels.trainStep5", { fallback: "5. Tên phiên bản (không bắt buộc)" })}</span>
            <Input
              value={versionName}
              onChange={(e) => setVersionName(e.target.value)}
              maxLength={80}
              showCount
              disabled={busy}
              status={nameTaken ? "error" : undefined}
              placeholder={t("aiModels.versionNamePlaceholder", { fallback: "Để trống: hệ thống đặt \"Phiên bản N\"" })}
              className="w-full max-w-md"
              aria-label={t("aiModels.trainStep5", { fallback: "5. Tên phiên bản (không bắt buộc)" })}
            />
            {nameTaken ? <span className="text-xs text-error">{t("aiModels.versionNameTaken", { fallback: "Tên phiên bản đã tồn tại" })}</span> : null}
          </div>

          {canManage ? (
            <Button type="primary" size="large" icon={<ExperimentOutlined />} loading={busy} disabled={!datasetId || nameTaken} onClick={run} className="self-start">
              {t("aiModels.trainButton", { fallback: "Huấn luyện" })}
            </Button>
          ) : (
            <Alert type="info" showIcon title={t("aiModels.noManage", { fallback: "Bạn chỉ có quyền xem." })} />
          )}
          {error ? <Alert type="error" showIcon title={error} /> : null}
          {progress && progress.status !== "IDLE" ? <TrainingProgressPanel progress={progress} /> : null}
          {result ? (
            <div className="flex flex-col gap-3">
              {result.warning ? <Alert type="warning" showIcon title={result.warning} /> : null}
              <Alert
                type="success"
                showIcon
                title={t("aiModels.trainFinished", { fallback: "Huấn luyện hoàn tất: phiên bản {{v}}.", v: result.modelVersion })}
                action={
                  <Link href={`/ai-models/versions/${encodeURIComponent(result.versionId)}`}>
                    <Button type="primary" size="small">
                      {t("aiModels.viewEvaluation", { fallback: "Xem đánh giá chi tiết" })}
                    </Button>
                  </Link>
                }
              />
            </div>
          ) : null}
        </div>
      </Card>

    </div>
  )
}
