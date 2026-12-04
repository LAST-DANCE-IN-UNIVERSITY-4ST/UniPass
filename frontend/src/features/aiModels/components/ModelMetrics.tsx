"use client"

import { Card, Table } from "antd"
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { RANKER_KEYS, type JourneyModelCard, type RankerKey, type RankerMetrics } from "../../../types/aiModel"
import { chartRows, top1StdError } from "../lib/modelView"

const RANKER_COLORS: Record<RankerKey, string> = {
  alwaysFastest: "var(--color-info)",
  alwaysCheapest: "var(--color-warning)",
  handWeights: "var(--color-text-muted)",
  learnedModel: "var(--color-primary)",
}

type ModelMetricsProps = { card: JourneyModelCard }

/** Held-out Top-1, MRR and NDCG@3 of the four rankers as a chart and a table and the noise of the hit rate. UNI-91 SPECS 1.33. */
export function ModelMetrics({ card }: ModelMetricsProps) {
  const { t } = useTranslation()
  const rankerName = (key: RankerKey): string =>
    t(`aiModels.ranker.${key}`, {
      fallback: { alwaysFastest: "Luôn nhanh nhất", alwaysCheapest: "Luôn rẻ nhất", handWeights: "Trọng số đặt tay", learnedModel: "Mô hình học" }[key],
    })
  const metricName = (metric: "top1" | "mrr" | "ndcg3"): string =>
    t(`aiModels.metric.${metric}`, { fallback: { top1: "Top-1", mrr: "MRR", ndcg3: "NDCG@3" }[metric] })
  const rows = chartRows(card.metrics, metricName)
  const learnedTop1 = card.metrics.learnedModel.top1

  return (
    <div className="flex flex-col gap-4">
      <Card className="border-border shadow-card" title={t("aiModels.metricsTitle", { fallback: "So sánh bốn cách xếp hạng trên truy vấn kiểm tra" })}>
        <div className="h-64 w-full sm:h-72" role="img" aria-label={t("aiModels.chartAria", { fallback: "Biểu đồ Top-1, MRR và NDCG@3 của bốn cách xếp hạng" })}>
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={rows}>
              <CartesianGrid strokeDasharray="3 3" vertical={false} />
              <XAxis dataKey="metric" tick={{ fontSize: 12 }} />
              <YAxis domain={[0, 1]} tick={{ fontSize: 11 }} width={40} />
              <Tooltip />
              <Legend />
              {RANKER_KEYS.map((key) => (
                <Bar key={key} dataKey={key} name={rankerName(key)} fill={RANKER_COLORS[key]} />
              ))}
            </BarChart>
          </ResponsiveContainer>
        </div>
        <ul className="m-0 mt-3 list-disc pl-5 text-sm text-text-muted">
          <li>{t("aiModels.glossary.top1", { fallback: "Top-1: tỉ lệ AI xếp đúng hành trình khách chọn lên vị trí số 1." })}</li>
          <li>{t("aiModels.glossary.mrr", { fallback: "MRR: trung bình của 1 chia vị trí của hành trình khách chọn; càng gần 1 càng tốt." })}</li>
          <li>{t("aiModels.glossary.ndcg", { fallback: "NDCG@3: điểm thưởng khi hành trình khách chọn nằm trong 3 vị trí đầu." })}</li>
        </ul>
        <Table<{ key: RankerKey; metrics: RankerMetrics }>
          className="mt-3"
          size="small"
          pagination={false}
          rowKey="key"
          dataSource={RANKER_KEYS.map((key) => ({ key, metrics: card.metrics[key] }))}
          columns={[
            { title: t("aiModels.rankerCol", { fallback: "Cách xếp hạng" }), render: (_: unknown, row) => rankerName(row.key) },
            { title: metricName("top1"), render: (_: unknown, row) => row.metrics.top1.toFixed(3) },
            { title: metricName("mrr"), render: (_: unknown, row) => row.metrics.mrr.toFixed(3) },
            { title: metricName("ndcg3"), render: (_: unknown, row) => row.metrics.ndcg3.toFixed(3) },
          ]}
        />
        <p className="m-0 mt-3 text-sm text-text-muted">
          {t("aiModels.noiseNote", {
            fallback: "Top-1 của mô hình học: {{top1}} ± {{se}} (sai số chuẩn trên {{n}} truy vấn). Chênh lệch nhỏ hơn mức này có thể chỉ là nhiễu.",
            top1: learnedTop1.toFixed(3),
            se: top1StdError(learnedTop1, card.nTest).toFixed(3),
            n: card.nTest,
          })}
        </p>
      </Card>

    </div>
  )
}
