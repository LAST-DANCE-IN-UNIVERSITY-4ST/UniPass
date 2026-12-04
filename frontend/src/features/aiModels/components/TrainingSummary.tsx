"use client"

import { Alert, Card, Descriptions, Tag } from "antd"
import { CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { JourneyModelCard } from "../../../types/aiModel"

type TrainingSummaryProps = { card: JourneyModelCard }

/** How one version was trained: the split, the steps the fit took, and the convergence curve of the two sets. UNI-91 SPECS 1.61, 1.62. */
export function TrainingSummary({ card }: TrainingSummaryProps) {
  const { t } = useTranslation()
  const config = card.config
  const points = card.convergence ?? []
  if (!config || points.length === 0) {
    return <Alert type="info" showIcon title={t("aiModels.trainSummaryBase", { fallback: "Phiên bản gốc được huấn luyện sẵn trong ảnh dịch vụ AI, không có thông tin chia tập và đường hội tụ." })} />
  }
  const last = points[points.length - 1]
  const gap = last.testLogLikelihood === null || last.testLogLikelihood === undefined ? null : Math.abs(last.trainLogLikelihood - last.testLogLikelihood)
  const rows = points.map((p) => ({ iteration: p.iteration, train: p.trainLogLikelihood, test: p.testLogLikelihood ?? undefined }))

  return (
    <Card className="border-border shadow-card" title={t("aiModels.trainSummary", { fallback: "Cách huấn luyện" })}>
      <Descriptions
        size="small"
        column={{ xs: 1, md: 3 }}
        items={[
          {
            key: "split",
            label: t("aiModels.trainSplit", { fallback: "Chia tập" }),
            children: t("aiModels.trainSplitValue", {
              fallback: "{{train}}% học ({{nTrain}} truy vấn) · {{test}}% kiểm tra ({{nTest}} truy vấn)",
              train: config.trainPercent,
              test: config.testPercent,
              nTrain: card.nTrain,
              nTest: card.nTest,
            }),
          },
          {
            key: "steps",
            label: t("aiModels.trainSteps", { fallback: "Số vòng đã chạy" }),
            children: t("aiModels.trainStepsValue", { fallback: "{{n}} / tối đa {{max}}", n: card.iterations ?? last.iteration, max: config.maxIterations }),
          },
          {
            key: "time",
            label: t("aiModels.fitTime", { fallback: "Thời gian tìm hệ số" }),
            children: t("aiModels.seconds", { fallback: "{{s}} giây", s: ((card.fitMillis ?? 0) / 1000).toFixed(1) }),
          },
        ]}
      />
      {config.initialBetas && config.initialBetas.length > 0 ? (
        <p className="m-0 mt-3 text-sm text-text-muted">
          {t("aiModels.trainConfigLine", {
            fallback: "β₀ = [{{betas}}].",
            betas: config.initialBetas.join("; "),
          })}
        </p>
      ) : null}
      <div className="mt-3">
        <Tag color={card.converged ? "success" : "warning"}>
          {card.converged
            ? t("aiModels.converged", { fallback: "Đã hội tụ" })
            : t("aiModels.notConverged", { fallback: "Chưa hội tụ trong số vòng cho phép" })}
        </Tag>
      </div>

      <h4 className="m-0 mt-4 text-sm font-semibold text-text">{t("aiModels.convergenceTitle", { fallback: "Đường hội tụ" })}</h4>
      <p className="m-0 mt-1 text-xs text-text-muted">
        {t("aiModels.convergenceHelp", {
          fallback: "Xác suất trung bình (log) mô hình gán cho hành trình được chọn sau mỗi vòng. Càng cao càng tốt; đường phẳng nghĩa là đã hội tụ.",
        })}
      </p>
      <div className="mt-2 h-64 w-full" role="img" aria-label={t("aiModels.convergenceTitle", { fallback: "Đường hội tụ" })}>
        <ResponsiveContainer width="100%" height="100%">
          <LineChart data={rows} margin={{ top: 8, right: 16, bottom: 8, left: 0 }}>
            <CartesianGrid strokeDasharray="3 3" vertical={false} />
            <XAxis dataKey="iteration" tick={{ fontSize: 11 }} label={{ value: t("aiModels.convergenceX", { fallback: "Vòng" }), position: "insideBottom", offset: -2, fontSize: 11 }} />
            <YAxis tick={{ fontSize: 11 }} width={52} domain={["auto", "auto"]} tickFormatter={(value: number) => value.toFixed(3)} />
            <Tooltip formatter={(value) => (typeof value === "number" ? value.toFixed(4) : String(value))} />
            <Legend />
            <Line type="monotone" dataKey="train" name={t("aiModels.convergenceTrain", { fallback: "Tập học" })} stroke="var(--color-primary)" strokeWidth={2} dot />
            <Line type="monotone" dataKey="test" name={t("aiModels.convergenceTest", { fallback: "Tập kiểm tra" })} stroke="var(--color-warning)" strokeWidth={2} strokeDasharray="5 4" dot />
          </LineChart>
        </ResponsiveContainer>
      </div>
      {gap !== null ? (
        <p className="m-0 mt-2 text-sm text-text-muted">{t("aiModels.gapNote", { fallback: "Chênh lệch giữa tập học và tập kiểm tra: {{gap}}. Chênh lớn nghĩa là mô hình thuộc dữ liệu học hơn là hiểu quy luật.", gap: gap.toFixed(3) })}</p>
      ) : null}
    </Card>
  )
}
