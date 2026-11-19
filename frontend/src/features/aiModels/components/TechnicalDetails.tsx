"use client"

import { Collapse, Table } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { JourneyModelCard } from "../../../types/aiModel"
import { groupLine } from "../lib/labels"
import { betaRows } from "../lib/modelView"
import { ModelMetrics } from "./ModelMetrics"

type TechnicalDetailsProps = { card: JourneyModelCard }

/** The statistics behind a version (weights or feature importance, Top-1, MRR, NDCG@3, noise, sensitivity), folded away by default. UNI-91 SPECS 1.35. */
export function TechnicalDetails({ card }: TechnicalDetailsProps) {
  const { t } = useTranslation()
  const featureRows = Object.entries(card.importance)
    .sort((a, b) => b[1] - a[1])
    .map(([key, share]) => ({ key, share }))

  return (
    <Collapse
      items={[
        {
          key: "technical",
          label: t("aiModels.technical.title", { fallback: "Chi tiết kỹ thuật (dành cho người làm thống kê)" }),
          children: (
            <div className="flex flex-col gap-4">
              <ul className="m-0 list-disc pl-5 text-sm text-text-muted">
                <li>{t("aiModels.glossary.top1", { fallback: "Top-1: tỉ lệ AI xếp đúng hành trình khách chọn lên vị trí số 1." })}</li>
                <li>{t("aiModels.glossary.mrr", { fallback: "MRR: trung bình của 1 chia vị trí của hành trình khách chọn; càng gần 1 càng tốt." })}</li>
                <li>{t("aiModels.glossary.ndcg", { fallback: "NDCG@3: điểm thưởng khi hành trình khách chọn nằm trong 3 vị trí đầu." })}</li>
              </ul>
              <p className="m-0 text-sm text-text-muted">
                {t("aiModels.technical.groups", { fallback: "Số truy vấn theo nhóm: {{line}}", line: groupLine(card.groupCounts, t) })}
              </p>
              {card.contribAvailable ? (
                <Table<{ key: string; weight: number; inVehicleMin: number }>
                  size="small"
                  pagination={false}
                  rowKey="key"
                  scroll={{ x: true }}
                  dataSource={betaRows(card)}
                  columns={[
                    { title: t("aiModels.factorCol", { fallback: "Yếu tố" }), render: (_: unknown, row) => t(`aiModels.factor.${row.key}`, { fallback: row.key }) },
                    { title: t("aiModels.weightCol", { fallback: "Hệ số" }), render: (_: unknown, row) => row.weight.toFixed(3) },
                    {
                      title: t("aiModels.meaningCol", { fallback: "Quy ra phút trên xe" }),
                      render: (_: unknown, row) => t("aiModels.meaning", { fallback: "≈ {{n}} phút trên xe", n: row.inVehicleMin.toFixed(1) }),
                    },
                  ]}
                />
              ) : (
                <Table<{ key: string; share: number }>
                  size="small"
                  pagination={false}
                  rowKey="key"
                  scroll={{ x: true }}
                  dataSource={featureRows}
                  columns={[
                    { title: t("aiModels.factorCol", { fallback: "Yếu tố" }), render: (_: unknown, row) => t(`aiModels.feature.${row.key}`, { fallback: row.key }) },
                    { title: t("aiModels.importanceCol", { fallback: "Mức quan trọng" }), render: (_: unknown, row) => `${(row.share * 100).toFixed(1)}%` },
                  ]}
                />
              )}
              <ModelMetrics card={card} />
            </div>
          ),
        },
      ]}
    />
  )
}
