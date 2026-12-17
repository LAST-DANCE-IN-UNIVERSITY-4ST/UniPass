"use client"

import { QuestionCircleOutlined } from "@ant-design/icons"
import { Alert, Card, Tag, Tooltip } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { JourneyModelCard } from "../../../types/aiModel"
import { algorithmName, formatDateTime } from "../lib/labels"
import { outOf100 } from "../lib/modelView"
import { FactorBars } from "./FactorBars"
import { HitBars } from "./HitBars"
import { TechnicalDetails } from "./TechnicalDetails"
import { TrainingSummary } from "./TrainingSummary"

type VersionReportProps = { card: JourneyModelCard }

/**
 * The one report of a version, shown the same way on the overview tab and on the detail page: the conclusion in a sentence, how it
 * compares with the other ways of ordering journeys, what it learned, per passenger group, and how it was trained. UNI-91 SPECS 1.33, 1.35, 1.55, 1.62.
 */
export function VersionReport({ card }: VersionReportProps) {
  const { t } = useTranslation()
  const learned = outOf100(card.metrics.learnedModel.top1)
  const sourceLabel: Record<string, string> = {
    UPLOADED: t("aiModels.dataUploaded", { fallback: "Dữ liệu tải lên" }),
    REAL: t("aiModels.dataReal", { fallback: "Dữ liệu thật" }),
    SIMULATED_ON_REAL_NETWORK: t("aiModels.dataSimulated", { fallback: "Dữ liệu mô phỏng" }),
  }
  const sourceTip: Record<string, string> = {
    REAL: t("aiModels.realTip", { fallback: "Nhãn là hành trình khách bấm xem trên màn hình, không chứng minh khách đã đi hành trình đó." }),
    SIMULATED_ON_REAL_NETWORK: t("aiModels.simulatedTip", { fallback: "Hành trình là thật, nhưng người chọn là khách ảo. Kết quả không nói lên cách người Hà Nội chọn." }),
  }
  const notes: string[] = []
  if (card.warning) notes.push(card.warning)
  if (card.config && card.converged === false) notes.push(t("aiModels.noteNotConverged", { fallback: "Việc tìm hệ số chưa hội tụ trong số vòng cho phép, nên các hệ số có thể chưa ổn định." }))

  return (
    <div className="flex flex-col gap-4">
      <Card className="border-border shadow-card">
        <div className="grid grid-cols-1 gap-5 md:grid-cols-[1fr_auto] md:items-center">
          <div className="flex flex-col gap-3">
            <div className="flex flex-wrap items-center gap-2">
              <span className="text-lg font-semibold text-text">{card.label || card.modelVersion}</span>
              {card.active ? <Tag color="success" className="m-0">{t("aiModels.active", { fallback: "Đang phục vụ" })}</Tag> : null}
              {card.builtIn ? <Tag className="m-0">{t("aiModels.builtIn", { fallback: "Gốc" })}</Tag> : null}
            </div>
            <p className="m-0 text-sm text-text-muted">
              {`${card.modelVersion} · ${algorithmName(t)} · ${card.datasetName ?? t("aiModels.datasetDeletedLabel", { fallback: "(tập đã xóa)" })} · ${formatDateTime(card.trainedAt)}`}
              {card.fromDate || card.toDate
                ? ` · ${t("aiModels.rangeTrained", { fallback: "Dữ liệu từ {{from}} đến {{to}}", from: card.fromDate ?? "…", to: card.toDate ?? "…" })}`
                : ""}
            </p>
            {card.description ? <p className="m-0 text-sm text-text">{card.description}</p> : null}
            <p className="m-0 text-base text-text">
              {t("aiModels.conclusion", {
                fallback: "Trên {{n}} lượt tìm đường kiểm tra, mô hình đặt đúng hành trình khách chọn lên đầu {{learned}}%.",
                n: card.nTest,
                learned,
              })}
            </p>
            <span className="flex flex-wrap items-center gap-2 text-sm text-text-muted">
              <Tag color={card.dataSource === "UPLOADED" ? "processing" : "warning"} className="m-0">
                {sourceLabel[card.dataSource] ?? card.dataSource}
                {sourceTip[card.dataSource] ? (
                  <Tooltip title={sourceTip[card.dataSource]}>
                    <QuestionCircleOutlined className="ml-1" />
                  </Tooltip>
                ) : null}
              </Tag>
            </span>
          </div>
          <div className="flex flex-col items-center justify-center rounded-2xl border border-primary px-8 py-5 text-center">
            <span className="text-5xl font-bold leading-none text-primary tabular-nums">{learned}%</span>
            <span className="mt-1 text-sm text-text-muted">{t("aiModels.perHundred", { fallback: "đặt đúng hành trình khách chọn" })}</span>
          </div>
        </div>
      </Card>

      {notes.map((note) => (
        <Alert key={note} type="warning" showIcon title={note} />
      ))}

      <Card
        className="border-border shadow-card"
        title={
          <span>
            {t("aiModels.compareTitle", { fallback: "So với các cách xếp hạng khác" })}
            <Tooltip title={t("aiModels.hitsTip", { fallback: "Mỗi lần là một lượt khách tìm đường. Thanh càng dài, cách sắp xếp càng hay đặt đúng hành trình khách chọn lên đầu." })}>
              <QuestionCircleOutlined className="ml-2 text-text-muted" />
            </Tooltip>
          </span>
        }
      >
        <p className="m-0 mb-3 text-sm text-text-muted">
          {t("aiModels.compareHelp", {
            fallback: "Cùng {{n}} lượt tìm đường kiểm tra, mỗi cách xếp hạng được hỏi: hành trình khách chọn có nằm đầu danh sách không? Mô hình học chỉ đáng dùng khi hơn rõ cách đặt tay.",
            n: card.nTest,
          })}
        </p>
        <HitBars card={card} />
      </Card>

      <Card
        className="border-border shadow-card"
        title={
          <span>
            {t("aiModels.careTitle", { fallback: "Mỗi yếu tố tương đương bao nhiêu phút ngồi trên xe?" })}
            <Tooltip title={t("aiModels.careTipLogit", { fallback: "Mỗi thanh cho biết yếu tố đó nặng bằng khoảng bao nhiêu phút ngồi trên xe." })}>
              <QuestionCircleOutlined className="ml-2 text-text-muted" />
            </Tooltip>
          </span>
        }
      >
        <p className="m-0 mb-3 text-sm text-text-muted">
          {t("aiModels.careHelp", { fallback: "Khách thấy một lần chuyển tuyến, một phút chờ hay một phút đi bộ bất tiện bằng bao nhiêu phút ngồi trên xe. Phiên bản này học điều đó từ lựa chọn của khách." })}
        </p>
        <FactorBars card={card} />
      </Card>

      <TrainingSummary card={card} />

      <TechnicalDetails card={card} />
    </div>
  )
}
