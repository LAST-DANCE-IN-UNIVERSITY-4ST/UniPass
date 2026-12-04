"use client"

import { CheckCircleFilled, ClockCircleOutlined, CloseCircleFilled, LoadingOutlined } from "@ant-design/icons"
import { Progress } from "antd"
import type { ReactNode } from "react"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { TrainingProgress, TrainingStepState } from "../../../types/aiModel"

type TrainingProgressPanelProps = { progress: TrainingProgress }

const ICONS: Record<TrainingStepState, ReactNode> = {
  PENDING: <ClockCircleOutlined className="text-text-muted" />,
  RUNNING: <LoadingOutlined className="text-primary" spin />,
  DONE: <CheckCircleFilled className="text-primary" />,
  FAILED: <CloseCircleFilled className="text-danger" />,
}

/** The steps of the training run as they happen: read the data, split and fit and evaluate, save. UNI-91 SPECS 1.60. */
export function TrainingProgressPanel({ progress }: TrainingProgressPanelProps) {
  const { t } = useTranslation()
  const done = progress.steps.filter((step) => step.state === "DONE").length
  const percent = progress.status === "DONE" ? 100 : Math.round((done / progress.steps.length) * 100)
  const seconds = (millis?: number | null): string =>
    millis === null || millis === undefined ? "" : t("aiModels.seconds", { fallback: "{{s}} giây", s: (millis / 1000).toFixed(1) })

  return (
    <div className="flex flex-col gap-3 rounded-lg border border-border bg-surface p-4" role="status" aria-live="polite">
      <div className="flex items-center justify-between gap-2">
        <span className="text-sm font-semibold text-text">{t("aiModels.stepsTitle", { fallback: "Quy trình huấn luyện" })}</span>
        <span className="text-xs text-text-muted">
          {t("aiModels.splitOption", {
            fallback: "Học {{train}}% · Kiểm tra {{test}}%",
            train: progress.trainPercent ?? 80,
            test: 100 - (progress.trainPercent ?? 80),
          })}
        </span>
      </div>
      <Progress percent={percent} status={progress.status === "FAILED" ? "exception" : progress.status === "DONE" ? "success" : "active"} />
      <ol className="m-0 flex list-none flex-col gap-2 p-0">
        {progress.steps.map((step) => (
          <li key={step.key} className="flex items-center gap-3 text-sm">
            <span aria-hidden>{ICONS[step.state]}</span>
            <span className={step.state === "PENDING" ? "text-text-muted" : "text-text"}>{t(`aiModels.step.${step.key}`, { fallback: step.key })}</span>
            <span className="ml-auto text-xs text-text-muted">
              {t(`aiModels.stepState.${step.state}`, { fallback: step.state })}
              {step.millis !== null && step.millis !== undefined ? ` · ${seconds(step.millis)}` : ""}
            </span>
          </li>
        ))}
      </ol>
      {progress.status === "FAILED" && progress.message ? <span className="text-sm text-danger">{progress.message}</span> : null}
    </div>
  )
}
