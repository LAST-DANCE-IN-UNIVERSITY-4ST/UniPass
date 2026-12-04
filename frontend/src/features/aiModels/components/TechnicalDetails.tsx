"use client"

import { Card, Table } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { JourneyModelCard } from "../../../types/aiModel"
import { entitlementName } from "../lib/labels"
import { betaRows, groupRows } from "../lib/modelView"
import { ModelMetrics } from "./ModelMetrics"

type TechnicalDetailsProps = { card: JourneyModelCard }

/** The statistics behind a version (weights per group, Top-1, MRR, NDCG@3, noise), always shown. UNI-91 SPECS 1.35. */
export function TechnicalDetails({ card }: TechnicalDetailsProps) {
  const { t } = useTranslation()

  return (
    <Card className="border-border shadow-card" title={t("aiModels.technical.title", { fallback: "Đánh giá chi tiết" })}>
      <div className="flex flex-col gap-4">
        <>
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
          <p className="m-0 text-sm text-text-muted">
            {t("aiModels.technical.deltaHelp", { fallback: "Hệ số chờ, đi bộ và chuyển tuyến mà từng loại đối tượng được chấm điểm. Loại có từ 30 truy vấn có hệ số riêng; loại còn lại dùng đúng hệ số chung ở bảng trên." })}
          </p>
          <Table<{ code: string; count: number; wait: number; walk: number; transfer: number }>
            size="small"
            pagination={false}
            rowKey="code"
            scroll={{ x: true }}
            dataSource={groupRows(card)}
            columns={[
              { title: t("aiModels.technical.entitlementCol", { fallback: "Loại đối tượng" }), render: (_: unknown, row) => entitlementName(row.code, t) },
              { title: t("aiModels.groupQueries", { fallback: "Số truy vấn" }), dataIndex: "count" },
              { title: t("aiModels.factor.wait", { fallback: "Chờ" }), render: (_: unknown, row) => row.wait.toFixed(3) },
              { title: t("aiModels.factor.walk", { fallback: "Đi bộ" }), render: (_: unknown, row) => row.walk.toFixed(3) },
              { title: t("aiModels.factor.transfer", { fallback: "Chuyển tuyến" }), render: (_: unknown, row) => row.transfer.toFixed(3) },
            ]}
          />
        </>
        <ModelMetrics card={card} />
      </div>
    </Card>
  )
}
