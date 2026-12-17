"use client"

import type { ReactNode } from "react"
import { useTranslation } from "../../../lib/i18n/i18nContext"

/** A fraction written the way it is on paper: numerator over a line over denominator. */
function Fraction({ top, bottom }: { top: ReactNode; bottom: ReactNode }) {
  return (
    <span className="mx-1 inline-flex flex-col items-center align-middle leading-tight">
      <span className="border-b border-current px-1.5 pb-0.5">{top}</span>
      <span className="px-1.5 pt-0.5">{bottom}</span>
    </span>
  )
}

type Item = {
  key: string
  name: string
  formula: ReactNode
  legend: Array<[string, string]>
  note: string
}

/**
 * The few formulas the numbers on this screen come from, written like maths with a legend under each.
 * Source: docs/specs/tuan-anh/uni-97-huong-dan-tong-hop.md §11 (D, E); .vibe/UNI-97/SPECS.md Q9, Q27 (b).
 */
export function FormulaGrid() {
  const { t } = useTranslation()
  const items: Item[] = [
    {
      key: "precision",
      name: t("guard.f.precision", { fallback: "Precision: độ chính xác của cảnh báo" }),
      formula: <>Precision = <Fraction top="TP" bottom="TP + FP" /></>,
      legend: [["TP", "thẻ gian lận được báo đúng"], ["FP", "thẻ bình thường bị báo nhầm"]],
      note: t("guard.f.precisionNote", { fallback: "Trong các cảnh báo đưa ra, bao nhiêu phần là gian lận thật." }),
    },
    {
      key: "recall",
      name: t("guard.f.recall", { fallback: "Recall: khả năng phát hiện" }),
      formula: <>Recall = <Fraction top="TP" bottom="TP + FN" /></>,
      legend: [["TP", "thẻ gian lận được báo đúng"], ["FN", "thẻ gian lận bị bỏ sót"]],
      note: t("guard.f.recallNote", { fallback: "Trong các thẻ gian lận thật, bao nhiêu phần được phát hiện." }),
    },
    {
      key: "f2",
      name: t("guard.f.f2", { fallback: "F2: điểm tổng hợp, coi trọng Recall" }),
      formula: <>F2 = <Fraction top="5 · Precision · Recall" bottom="4 · Precision + Recall" /></>,
      legend: [["5, 4", "hệ số đưa Recall nặng gấp đôi Precision"]],
      note: t("guard.f.f2Note", { fallback: "Bỏ sót gian lận tốn hơn báo nhầm, nên Recall được ưu tiên." }),
    },
    {
      key: "cost",
      name: t("guard.f.cost", { fallback: "Chi phí để chọn ngưỡng đánh giá" }),
      formula: <>Chi phí = 5 · FN + 1 · FP</>,
      legend: [["FN", "số thẻ gian lận bị bỏ sót"], ["FP", "số thẻ bình thường bị báo nhầm"], ["5, 1", "mức thiệt hại giả định của một ca bỏ sót và một ca báo nhầm"]],
      note: t("guard.f.costNote", { fallback: "Chọn ngưỡng làm chi phí nhỏ nhất, chỉ trên tập validation." }),
    },
    {
      key: "tau",
      name: t("guard.f.tau", { fallback: "Ngưỡng cảnh báo mỗi lần chấm điểm" }),
      formula: <>τ = 1 − <Fraction top="k" bottom="N" /></>,
      legend: [["k", "số ca nhân viên xem được mỗi lần (20)"], ["N", "số thẻ được chấm điểm"]],
      note: t("guard.f.tauNote", { fallback: "Chỉ k thẻ điểm cao nhất tạo cảnh báo, để nhân viên xem hết được." }),
    },
  ]

  return (
    <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
      {items.map((item) => (
        <div key={item.key} className="rounded-lg border border-border bg-page p-4">
          <div className="text-sm font-semibold text-text">{item.name}</div>
          <div className="my-3 overflow-x-auto font-serif text-lg italic text-text">{item.formula}</div>
          <ul className="m-0 list-none space-y-0.5 p-0 text-xs text-text-muted">
            {item.legend.map(([symbol, meaning]) => (
              <li key={symbol}>
                <span className="font-serif font-semibold italic text-text">{symbol}</span>: {meaning}
              </li>
            ))}
          </ul>
          <div className="mt-2 text-xs text-text-muted">{item.note}</div>
        </div>
      ))}
    </div>
  )
}
