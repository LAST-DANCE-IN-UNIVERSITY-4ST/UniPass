"use client"

import { CheckCircleFilled, LoadingOutlined } from "@ant-design/icons"
import { Progress } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { GUARD_STAGES, type TrainProgress } from "./useGuardTraining"

/** The training bar with the seven stages as a checklist; a stage is ticked once the AI service has passed it. */
export function TrainProgressCard({ progress }: { progress: TrainProgress }) {
  const { t } = useTranslation()
  const current = progress.reached
  const label = progress.done
    ? t("guard.train.done", { fallback: "Hoàn tất, phiên bản mới đã lưu" })
    : current < 0
      ? t("guard.train.prepare", { fallback: "Chuẩn bị dữ liệu huấn luyện" })
      : GUARD_STAGES[Math.min(current, GUARD_STAGES.length - 1)].label
  return (
    <div className="rounded-xl border border-primary-border bg-gradient-to-r from-primary-soft to-info-soft p-4">
      <div className="mb-1 flex items-center justify-between text-sm font-semibold text-primary-deep">
        <span>{progress.done ? <CheckCircleFilled className="mr-2" /> : <LoadingOutlined className="mr-2" />}{label}</span>
        <span>{progress.shown}%</span>
      </div>
      <Progress percent={progress.shown} status={progress.done ? "success" : "active"} showInfo={false} />
      <ul className="m-0 mt-3 grid list-none grid-cols-1 gap-1 p-0 text-xs sm:grid-cols-2 lg:grid-cols-4">
        {GUARD_STAGES.map((stage, idx) => {
          const passed = idx < current
          const now = idx === current && !progress.done
          return (
            <li key={stage.code} className={`flex items-center gap-1.5 ${passed ? "text-primary-dark" : now ? "font-semibold text-text" : "text-text-muted"}`}>
              {passed ? <CheckCircleFilled /> : now ? <LoadingOutlined /> : <span className="inline-block h-3 w-3 rounded-full border border-border" />}
              {stage.label}
            </li>
          )
        })}
      </ul>
    </div>
  )
}
