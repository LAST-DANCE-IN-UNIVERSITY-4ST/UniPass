"use client";

import React from "react";
import { Tag } from "antd";
import type {
  SettlementLine,
  OperatorStatementSummary,
} from "../../../../types/clearing";
import { SettlementBreakdownTreeTable } from "../SettlementBreakdownTreeTable";
import { useTranslation } from "../../../../lib/i18n/i18nContext";

interface CalculationsTabProps {
  lines?: SettlementLine[];
  statements?: OperatorStatementSummary[];
  runId?: string;
}

type MechanismTerm = { key: string; fallback: string; descFallback: string };

type MechanismBoxProps = {
  tone: "blue" | "emerald" | "amber";
  title: React.ReactNode;
  badge: React.ReactNode;
  // Each formula is a line of words: the name of the result, then its parts.
  formulas: React.ReactNode[];
  intro: React.ReactNode;
  terms: readonly MechanismTerm[];
};

const TONE_CLASS = {
  blue: {
    box: "border-blue-200",
    head: "border-blue-100",
    badge: "bg-blue-50 text-blue-800",
    name: "text-blue-800",
    intro: "border-blue-100 bg-blue-50/50",
  },
  emerald: {
    box: "border-emerald-200",
    head: "border-emerald-100",
    badge: "bg-emerald-50 text-emerald-800",
    name: "text-emerald-800",
    intro: "border-emerald-100 bg-emerald-50/50",
  },
  amber: {
    box: "border-amber-200",
    head: "border-amber-100",
    badge: "bg-amber-50 text-amber-800",
    name: "text-amber-800",
    intro: "border-amber-100 bg-amber-50/50",
  },
} as const;

// One box of how an amount is calculated: the formula in words, one sentence of context, then what every part of the formula means.
function MechanismBox({
  tone,
  title,
  badge,
  formulas,
  intro,
  terms,
}: MechanismBoxProps) {
  const { t } = useTranslation();
  const c = TONE_CLASS[tone];
  return (
    <div
      className={`bg-white/95 border ${c.box} rounded-lg p-3.5 shadow-xs space-y-3`}
    >
      <div
        className={`flex items-center justify-between gap-2 border-b ${c.head} pb-2`}
      >
        <Tag
          color={tone === "amber" ? "gold" : tone}
          className="!font-bold !text-xs !m-0"
        >
          {title}
        </Tag>
        <span
          className={`text-[11px] font-semibold px-2 py-0.5 rounded ${c.badge}`}
        >
          {badge}
        </span>
      </div>

      <div className="space-y-3 py-2 text-base text-slate-900">{formulas}</div>

      <div
        className={`rounded border ${c.intro} p-2.5 text-sm leading-relaxed text-slate-700`}
      >
        {intro}
      </div>

      <dl className="grid grid-cols-1 gap-2 md:grid-cols-2">
        {terms.map((term) => (
          <div
            key={term.key}
            className="rounded-lg border border-slate-200 bg-white p-2.5"
          >
            <dt className={`text-sm font-bold ${c.name}`}>
              {t(`clearing.${term.key}`, { fallback: term.fallback })}
            </dt>
            <dd className="mt-0.5 text-sm leading-snug text-slate-700">
              {t(`clearing.${term.key}Desc`, { fallback: term.descFallback })}
            </dd>
          </div>
        ))}
      </dl>
    </div>
  );
}

const PASS_TERMS: readonly MechanismTerm[] = [
  {
    key: "calcPassTermRoute",
    fallback: "Doanh thu của tuyến",
    descFallback:
      "Phần của giá bán vé tháng được chia cho một tuyến mà vé đã đi.",
  },
  {
    key: "calcPassTermWeight",
    fallback: "Trọng số của tuyến",
    descFallback:
      "Số lượt lên tuyến × Đơn giá mở cửa + Cự ly đi trên tuyến × Đơn giá mỗi km. Tuyến đi nhiều lượt và xa thì trọng số lớn.",
  },
  {
    key: "calcPassTermWeightSum",
    fallback: "Tổng trọng số của các tuyến",
    descFallback: "Cộng trọng số của mọi tuyến mà vé đã đi trong kỳ.",
  },
  {
    key: "calcPassTermPrice",
    fallback: "Giá bán vé tháng",
    descFallback:
      "Số tiền hành khách đã trả cho vé. Chia xong, tổng doanh thu các tuyến đúng bằng số tiền này.",
  },
  {
    key: "calcPassTermTrips",
    fallback: "Số lượt lên tuyến",
    descFallback: "Số lần vé được dùng để lên xe hoặc vào ga của tuyến.",
  },
  {
    key: "calcPassTermDistance",
    fallback: "Cự ly đi trên tuyến",
    descFallback: "Tổng số km vé đã đi trên tuyến.",
  },
];

const SINGLE_TERMS: readonly MechanismTerm[] = [
  {
    key: "calcSingleTermRevenue",
    fallback: "Doanh thu của đơn vị vận hành",
    descFallback:
      "Đơn vị vận hành tuyến của chuyến đi, Hanoi Metro hoặc Transerco, nhận toàn bộ cước.",
  },
  {
    key: "calcSingleTermFare",
    fallback: "Cước vé lượt thực thu",
    descFallback:
      "Cước chặng (metro) hoặc cước tuyến (buýt) đã thu của hành khách cho chuyến đi.",
  },
];

const FREE_TERMS: readonly MechanismTerm[] = [
  {
    key: "calcFreeTermPerCard",
    fallback: "Doanh thu một thẻ miễn phí",
    descFallback:
      "Doanh thu của một thẻ miễn phí trong tháng, do nhà nước trả. Làm tròn xuống đồng ở bước cuối cùng, các bước trước giữ nguyên số mét.",
  },
  {
    key: "calcFreeTermFreeDistance",
    fallback: "Cự ly bình quân của người dùng thẻ miễn phí",
    descFallback:
      "Tổng số mét các chuyến đã quẹt ra trong tháng của các thẻ miễn phí, chia cho số thẻ miễn phí có ít nhất một chuyến. Chuyến chưa quẹt ra không được tính.",
  },
  {
    key: "calcFreeTermMonthDistance",
    fallback: "Cự ly bình quân của người dùng vé tháng",
    descFallback:
      "Tính tương tự, trên mọi vé tháng (phổ thông và ưu tiên) có ít nhất một chuyến trong tháng.",
  },
  {
    key: "calcFreeTermPrice",
    fallback: "Giá vé tháng ưu tiên",
    descFallback: "Đọc từ bảng giá vé (hiện là 250.000 đ).",
  },
  {
    key: "calcFreeTermCount",
    fallback: "Số thẻ miễn phí thực tế dùng trong tháng",
    descFallback:
      "Số thẻ miễn phí có ít nhất một chuyến được hệ thống ghi nhận. Thẻ phát hành mà không đi không được đếm.",
  },
];

/**
 * Tab Tính toán trong màn Chi tiết Đợt quyết toán.
 * Hiển thị mô tả công thức tính theo QĐ 3680 / QĐ 3316 và bảng phân cấp Cha (Mã vé) - Con (Tuyến lùi vào trong).
 * Bảng được dùng chung thông qua component SettlementBreakdownTreeTable.
 * Đọc 100% dữ liệu từ API lines, hỗ trợ đa ngôn ngữ vi/en đầy đủ.
 */
export function CalculationsTab({ lines = [] }: CalculationsTabProps) {
  const { t } = useTranslation();

  return (
    <div className="space-y-5">
      {/* Mô tả biểu diễn cơ chế thanh quyết toán: Phân bổ DTi (Vé tháng liên thông) và Doanh thu trực tiếp (Vé lượt) */}
      <div className="bg-gradient-to-r from-blue-50/80 via-indigo-50/50 to-slate-50 border border-blue-200/90 rounded-xl p-5 shadow-sm space-y-4">
        {/* Header */}
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-3 border-b border-blue-100 pb-3">
          <div className="flex items-start gap-3">
            <div className="w-10 h-10 rounded-lg bg-blue-600 text-white flex items-center justify-center font-bold text-lg shadow-sm flex-shrink-0">
              ∑
            </div>
            <div>
              <div className="font-bold text-base text-slate-800 flex items-center gap-2 flex-wrap">
                <span>
                  {t("clearing.calcMechanismsTitle", {
                    fallback:
                      "Cơ chế tính toán & phân bổ doanh thu thanh quyết toán",
                  })}
                </span>
                <Tag color="blue" className="!m-0 !font-semibold text-xs">
                  {t("clearing.calcPolicyPeriodPass", {
                    fallback: "Vé tháng: QĐ 3680 Điều 15.4",
                  })}
                </Tag>
                <Tag color="emerald" className="!m-0 !font-semibold text-xs">
                  {t("clearing.calcPolicySingleRide", {
                    fallback: "Vé lượt: 100% cước trực tiếp ĐVVH",
                  })}
                </Tag>
                <Tag color="cyan" className="!m-0 !font-semibold text-xs">
                  {t("clearing.calcPolicyAppendix", {
                    fallback: "QĐ 3316 Phụ lục I",
                  })}
                </Tag>
              </div>
            </div>
          </div>
          <div className="flex items-center gap-2 flex-wrap flex-shrink-0">
            <Tag color="orange" className="!m-0 !text-xs !font-semibold">
              {t("clearing.calcRateBus", { fallback: "Bus: 3.000đ + 450đ/km" })}
            </Tag>
            <Tag color="purple" className="!m-0 !text-xs !font-semibold">
              {t("clearing.calcRateMetro", {
                fallback: "Metro: 8.000đ + 850đ/km",
              })}
            </Tag>
          </div>
        </div>

        <div className="grid grid-cols-1 gap-4">
          <MechanismBox
            tone="blue"
            title={t("clearing.calcPassBoxTitle", {
              fallback: "1. Vé thời gian đa phương thức",
            })}
            badge={t("clearing.calcPassBoxBadge", {
              fallback: "Phân bổ theo trọng số tuyến",
            })}
            formulas={[
              <div
                key="route"
                className="flex flex-wrap items-center justify-center gap-3"
              >
                <span className="font-bold text-blue-800">
                  {t("clearing.calcPassTermRoute", {
                    fallback: "Doanh thu của tuyến",
                  })}
                </span>
                <span className="text-xl text-slate-400">=</span>
                <div className="inline-flex flex-col items-center">
                  <span className="border-b-2 border-slate-700 px-3 pb-1">
                    {t("clearing.calcPassTermWeight", {
                      fallback: "Trọng số của tuyến",
                    })}
                  </span>
                  <span className="px-3 pt-1">
                    {t("clearing.calcPassTermWeightSum", {
                      fallback: "Tổng trọng số của các tuyến",
                    })}
                  </span>
                </div>
                <span className="text-xl text-slate-400">×</span>
                <span>
                  {t("clearing.calcPassTermPrice", {
                    fallback: "Giá bán vé tháng",
                  })}
                </span>
              </div>,
              <div
                key="weight"
                className="flex flex-wrap items-center justify-center gap-3"
              >
                <span className="font-bold text-blue-800">
                  {t("clearing.calcPassTermWeight", {
                    fallback: "Trọng số của tuyến",
                  })}
                </span>
                <span className="text-xl text-slate-400">=</span>
                <span>
                  {t("clearing.calcPassTermTrips", {
                    fallback: "Số lượt lên tuyến",
                  })}
                </span>
                <span className="text-xl text-slate-400">×</span>
                <span>
                  {t("clearing.calcPassUnitOpen", {
                    fallback: "Đơn giá mở cửa",
                  })}
                </span>
                <span className="text-xl text-slate-400">+</span>
                <span>
                  {t("clearing.calcPassTermDistance", {
                    fallback: "Cự ly đi trên tuyến",
                  })}
                </span>
                <span className="text-xl text-slate-400">×</span>
                <span>
                  {t("clearing.calcPassUnitKm", { fallback: "Đơn giá mỗi km" })}
                </span>
              </div>,
            ]}
            intro={t("clearing.calcPassBoxDesc", {
              fallback:
                "Tiền bán vé tháng được chia cho các tuyến theo trọng số, nên tổng doanh thu các tuyến luôn bằng giá bán vé tháng.",
            })}
            terms={PASS_TERMS}
          />

          <MechanismBox
            tone="emerald"
            title={t("clearing.calcSingleBoxTitle", {
              fallback: "2. Vé lượt & Cước phát sinh",
            })}
            badge={t("clearing.calcSingleBoxBadge", {
              fallback: "Doanh thu trực tiếp 100%",
            })}
            formulas={[
              <div
                key="single"
                className="flex flex-wrap items-center justify-center gap-3"
              >
                <span className="font-bold text-emerald-800">
                  {t("clearing.calcSingleTermRevenue", {
                    fallback: "Doanh thu của đơn vị vận hành",
                  })}
                </span>
                <span className="text-xl text-slate-400">=</span>
                <span>100%</span>
                <span className="text-xl text-slate-400">×</span>
                <span>
                  {t("clearing.calcSingleTermFare", {
                    fallback: "Cước vé lượt thực thu",
                  })}
                </span>
              </div>,
            ]}
            intro={t("clearing.calcSingleBoxDesc", {
              fallback:
                "Vé lượt không chia cho các tuyến khác: tiền bán vé thuộc trực tiếp về đơn vị vận hành tuyến và không đưa vào quỹ phân bổ liên thông.",
            })}
            terms={SINGLE_TERMS}
          />
        </div>

        <MechanismBox
          tone="amber"
          title={t("clearing.calcFreeBoxTitle", {
            fallback: "3. Vé không tính tiền",
          })}
          badge={t("clearing.calcFreeBoxBadge", {
            fallback: "Nhà nước trợ giá",
          })}
          formulas={[
            <div
              key="card"
              className="flex flex-wrap items-center justify-center gap-3"
            >
              <span className="font-bold text-amber-800">
                {t("clearing.calcFreeTermPerCard", {
                  fallback: "Doanh thu một thẻ miễn phí",
                })}
              </span>
              <span className="text-xl text-slate-400">=</span>
              <div className="inline-flex flex-col items-center">
                <span className="border-b-2 border-slate-700 px-3 pb-1">
                  {t("clearing.calcFreeTermFreeDistance", {
                    fallback: "Cự ly bình quân của người dùng thẻ miễn phí",
                  })}
                </span>
                <span className="px-3 pt-1">
                  {t("clearing.calcFreeTermMonthDistance", {
                    fallback: "Cự ly bình quân của người dùng vé tháng",
                  })}
                </span>
              </div>
              <span className="text-xl text-slate-400">×</span>
              <span>
                {t("clearing.calcFreeTermPrice", {
                  fallback: "Giá vé tháng ưu tiên",
                })}
              </span>
            </div>,
            <div
              key="total"
              className="flex flex-wrap items-center justify-center gap-3"
            >
              <span className="font-bold text-amber-800">
                {t("clearing.calcFreeTotalLabel", {
                  fallback: "Tổng doanh thu vé miễn phí trong tháng",
                })}
              </span>
              <span className="text-xl text-slate-400">=</span>
              <span>
                {t("clearing.calcFreeTermPerCard", {
                  fallback: "Doanh thu một thẻ miễn phí",
                })}
              </span>
              <span className="text-xl text-slate-400">×</span>
              <span>
                {t("clearing.calcFreeTermCount", {
                  fallback: "Số thẻ miễn phí thực tế dùng trong tháng",
                })}
              </span>
            </div>,
          ]}
          intro={t("clearing.calcFreeBoxDesc", {
            fallback:
              "Vé không tính tiền coi như vé tháng buýt liên tuyến ở mức giá ưu tiên (QĐ 3316 mục 3.3).",
          })}
          terms={FREE_TERMS}
        />
      </div>

      {/* Component bảng phân cấp dùng chung */}
      <SettlementBreakdownTreeTable
        lines={lines}
        showOperatorFilter={true}
        showRouteFilter={true}
        title={
          <div className="flex items-center gap-2">
            <span className="font-bold text-text text-sm">
              {t("clearing.calcTableTitle", {
                fallback: "Bảng phân bổ doanh thu phân cấp",
              })}
            </span>
            <Tag color="blue" className="!m-0 text-xs font-semibold">
              {t("clearing.calcEntireNetwork", { fallback: "Toàn mạng lưới" })}
            </Tag>
          </div>
        }
        emptyDescription={t("clearing.calcTableEmpty", {
          fallback:
            "Kỳ đối soát chưa có dữ liệu tính toán từ hệ thống quyết toán",
        })}
      />
    </div>
  );
}
