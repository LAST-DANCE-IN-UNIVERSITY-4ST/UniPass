"use client"

import { CheckCircleFilled, LoadingOutlined } from "@ant-design/icons"
import { Collapse, Tooltip } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { FormulaGrid } from "./FormulaGrid"
import { TrainProgressCard } from "./TrainProgressCard"
import type { TrainProgress } from "./useGuardTraining"
import type { GuardMetricsCard } from "../../../types/aiGuard"

type Props = {
  /** Index of the step the process is at (0 to 6). */
  current: number
  /** Counts of the newest version, or undefined before the first Train. */
  counts: GuardMetricsCard["counts"] | undefined
  /** Progress of a running training, or null. */
  progress: TrainProgress | null
}

/**
 * The MLOps flow in plain words, in the way of a pipeline graph (SageMaker Pipelines, Vertex AI Pipelines): data, split, train, evaluate,
 * register as a parallel run, approve, in service. Shows the split by card and the few formulas the numbers come from. UNI-97 SPECS Q12, Q46.
 */
export function GuardFlow({ current, counts, progress }: Props) {
  const { t } = useTranslation()
  const steps = [
    { title: t("guard.flow.data", { fallback: "Dữ liệu" }), hint: t("guard.flow.dataHint", { fallback: "Thẻ có nhãn" }) },
    { title: t("guard.flow.split", { fallback: "Chia tập" }), hint: "70 / 15 / 15" },
    { title: t("guard.flow.train", { fallback: "Huấn luyện" }), hint: t("guard.flow.trainHint", { fallback: "Học trên tập train" }) },
    { title: t("guard.flow.evaluate", { fallback: "Đánh giá" }), hint: t("guard.flow.evaluateHint", { fallback: "Validation, test" }) },
    { title: t("guard.flow.register", { fallback: "Đăng ký" }), hint: t("guard.flow.registerHint", { fallback: "Chạy song song" }) },
    { title: t("guard.flow.approve", { fallback: "Duyệt" }), hint: t("guard.flow.approveHint", { fallback: "Người khác" }) },
    { title: t("guard.flow.serve", { fallback: "Đang chạy" }), hint: t("guard.flow.serveHint", { fallback: "Phục vụ cảnh báo" }) },
  ]
  const total = counts ? (counts.nTrain ?? 0) + (counts.nValidation ?? 0) + (counts.nTest ?? 0) : 0
  const parts = [
    { key: "train", label: "Train", share: "70%", help: t("guard.flow.trainRole", { fallback: "Để model học" }), n: counts?.nTrain ?? 0, fraud: counts?.nFraudTrain ?? 0, bar: "bg-primary", box: "bg-primary-soft text-primary-dark", border: "border-primary-border" },
    { key: "validation", label: "Validation", share: "15%", help: t("guard.flow.validationRole", { fallback: "Chọn ngưỡng" }), n: counts?.nValidation ?? 0, fraud: counts?.nFraudValidation ?? 0, bar: "bg-warning", box: "bg-warning-soft text-warning", border: "border-warning-soft" },
    { key: "test", label: "Test", share: "15%", help: t("guard.flow.testRole", { fallback: "Đo kết quả, dùng một lần" }), n: counts?.nTest ?? 0, fraud: counts?.nFraudTest ?? 0, bar: "bg-info", box: "bg-info-soft text-info", border: "border-info-soft" },
  ]

  return (
    <div className="mb-4 space-y-4">
      <div className="overflow-x-auto rounded-xl border border-border bg-surface p-4 shadow-sm sm:p-5">
        <div className="mb-4 text-base font-semibold text-text">{t("guard.flow.title", { fallback: "Quy trình" })}</div>
        <div className="flex min-w-[760px] items-start">
          {steps.map((s, idx) => {
            const done = idx < current
            const now = idx === current
            return (
              <div key={s.title} className="relative flex flex-1 flex-col items-center px-1 text-center">
                {idx < steps.length - 1 ? (
                  <div className={`absolute left-1/2 top-[18px] h-0.5 w-full ${done ? "bg-primary" : "bg-border"}`} />
                ) : null}
                <div
                  className={`relative z-10 flex h-9 w-9 items-center justify-center rounded-full text-sm font-bold ${
                    done
                      ? "bg-primary text-text-inverse"
                      : now
                        ? "bg-primary-soft text-primary-dark ring-4 ring-primary-border"
                        : "border-2 border-border bg-surface text-text-muted"
                  }`}
                >
                  {done ? <CheckCircleFilled /> : now && progress ? <LoadingOutlined /> : idx + 1}
                </div>
                <div className={`mt-2 text-sm font-semibold ${done || now ? "text-text" : "text-text-muted"}`}>{s.title}</div>
                <div className="mt-0.5 text-xs text-text-muted">{s.hint}</div>
              </div>
            )
          })}
        </div>

        {progress ? <div className="mt-5"><TrainProgressCard progress={progress} /></div> : null}
      </div>

      <div className="rounded-xl border border-border bg-surface p-4 shadow-sm sm:p-5">
        <div className="text-base font-semibold text-text">{t("guard.flow.splitTitle", { fallback: "Chia dữ liệu theo thẻ (mỗi thẻ chỉ ở một tập)" })}</div>
        {total > 0 ? (
          <div className="mt-3 flex h-3 w-full overflow-hidden rounded-full bg-surface-muted">
            {parts.map((p) => (
              <Tooltip key={p.key} title={`${p.label}: ${p.n} thẻ, ${p.fraud} gian lận`}>
                <div style={{ width: `${(p.n / total) * 100}%` }} className={p.bar} />
              </Tooltip>
            ))}
          </div>
        ) : null}
        <div className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-3">
          {parts.map((p) => (
            <div key={p.key} className={`flex items-center gap-3.5 rounded-xl border bg-surface p-4 shadow-sm ${p.border}`}>
              <div className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-lg text-sm font-bold ${p.box}`}>{p.share}</div>
              <div className="min-w-0">
                <div className="text-sm font-semibold text-text">{p.label}</div>
                <div className="text-xs text-text-muted">{p.help}</div>
                {total > 0 ? (
                  <div className="mt-1 text-sm text-text">
                    <span className="font-semibold">{p.n}</span> thẻ · <span className="font-semibold">{p.fraud}</span> gian lận
                  </div>
                ) : null}
              </div>
            </div>
          ))}
        </div>
      </div>

      <Collapse
        size="small"
        className="bg-surface"
        items={[{ key: "formulas", label: t("guard.flow.formulas", { fallback: "Công thức chính" }), children: <FormulaGrid /> }]}
      />
    </div>
  )
}
