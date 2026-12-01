"use client"

import { QuestionCircleOutlined } from "@ant-design/icons"
import { Alert, Card, Tag, Tooltip } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { JourneyModelCard } from "../../../types/aiModel"
import { algorithmName, formatDateTime } from "../lib/labels"
import { outOf100, verdictVsHand, type Verdict } from "../lib/modelView"
import { FactorBars } from "./FactorBars"
import { HitBars } from "./HitBars"
import { StatTile } from "./StatTile"
import { TechnicalDetails } from "./TechnicalDetails"

type OverviewTabProps = { card: JourneyModelCard }

const VERDICT_COLOR: Record<Verdict, string> = { better: "success", same: "default", worse: "warning" }

/** "Tổng quan": the version in service as three figures and two bar charts; every longer explanation is behind a question mark. UNI-91 SPECS 1.33, 1.35. */
export function OverviewTab({ card }: OverviewTabProps) {
  const { t } = useTranslation()
  const uploaded = card.dataSource === "UPLOADED"
  const verdict = verdictVsHand(card)
  const verdictText: Record<Verdict, string> = {
    better: t("aiModels.verdict.better", { fallback: "Tốt hơn" }),
    same: t("aiModels.verdict.same", { fallback: "Tương đương" }),
    worse: t("aiModels.verdict.worse", { fallback: "Kém hơn" }),
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center gap-2">
        {card.active ? <Tag color="success" className="m-0">{t("aiModels.active", { fallback: "Đang phục vụ" })}</Tag> : null}
        <Tag className="m-0">{`${card.modelVersion} · ${algorithmName(card.algorithm, t)}`}</Tag>
        <span className="text-sm text-text-muted">{card.datasetName}</span>
        <span className="text-sm text-text-muted">· {formatDateTime(card.trainedAt)}</span>
        <Tag color={uploaded ? "processing" : "warning"} className="m-0">
          {uploaded ? t("aiModels.dataUploaded", { fallback: "Dữ liệu tải lên" }) : t("aiModels.dataSimulated", { fallback: "Dữ liệu mô phỏng" })}
          <Tooltip
            title={
              uploaded
                ? t("aiModels.uploadedTip", { fallback: "Hệ thống không biết nhãn trong tập này là hành vi thật hay mô phỏng." })
                : t("aiModels.simulatedTip", { fallback: "Hành trình là thật, nhưng người chọn là khách ảo. Kết quả không nói lên cách người Hà Nội chọn." })
            }
          >
            <QuestionCircleOutlined className="ml-1" />
          </Tooltip>
        </Tag>
      </div>

      {card.warning ? <Alert type="warning" showIcon title={card.warning} /> : null}

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <StatTile primary label={t("aiModels.kpi.hits", { fallback: "AI chọn đúng" })} value={t("aiModels.outOf", { fallback: "{{n}}/100", n: outOf100(card.metrics.learnedModel.top1) })} note={t("aiModels.kpi.hitsNote", { fallback: "trên truy vấn kiểm tra" })} />
        <StatTile label={t("aiModels.kpi.queries", { fallback: "Số truy vấn" })} value={card.nQueries} note={t("aiModels.kpi.queriesNote", { fallback: "học {{train}} · kiểm tra {{test}}", train: card.nTrain, test: card.nTest })} />
        <StatTile
          label={t("aiModels.kpi.vsHand", { fallback: "So với trọng số đặt tay" })}
          value={<Tag color={VERDICT_COLOR[verdict]} className="m-0 text-base">{verdictText[verdict]}</Tag>}
          note={
            <Tooltip title={t("aiModels.kpi.vsHandTip", { fallback: "Tương đương nghĩa là chênh lệch nằm trong mức dao động ngẫu nhiên." })}>
              <span className="cursor-help">{t("aiModels.kpi.vsHandNote", { fallback: "Đặt tay: {{n}}/100", n: outOf100(card.metrics.handWeights.top1) })}</span>
            </Tooltip>
          }
        />
      </div>

      <Card
        className="border-border shadow-card"
        title={
          <span>
            {t("aiModels.hitsTitle", { fallback: "AI chọn đúng bao nhiêu lần trong 100?" })}
            <Tooltip title={t("aiModels.hitsTip", { fallback: "Mỗi lần là một lượt khách tìm đường. Thanh càng dài, cách sắp xếp càng hay đặt đúng hành trình khách chọn lên đầu." })}>
              <QuestionCircleOutlined className="ml-2 text-text-muted" />
            </Tooltip>
          </span>
        }
      >
        <HitBars card={card} />
      </Card>

      <Card
        className="border-border shadow-card"
        title={
          <span>
            {t("aiModels.careTitle", { fallback: "AI coi trọng điều gì?" })}
            <Tooltip
              title={
                card.contribAvailable
                  ? t("aiModels.careTipLogit", { fallback: "Mỗi thanh cho biết yếu tố đó nặng bằng khoảng bao nhiêu phút ngồi trên xe." })
                  : t("aiModels.careTipTree", { fallback: "Mỗi thanh là mức ảnh hưởng của yếu tố đến việc chọn hành trình." })
              }
            >
              <QuestionCircleOutlined className="ml-2 text-text-muted" />
            </Tooltip>
          </span>
        }
      >
        <FactorBars card={card} />
      </Card>

      <TechnicalDetails card={card} />
    </div>
  )
}
