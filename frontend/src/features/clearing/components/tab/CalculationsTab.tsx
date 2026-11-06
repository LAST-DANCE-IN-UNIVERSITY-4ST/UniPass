"use client"

import React from "react"
import { Tag } from "antd"
import type {
  SettlementLine,
  OperatorStatementSummary,
} from "../../../../types/clearing"
import { SettlementBreakdownTreeTable } from "../SettlementBreakdownTreeTable"
import { useTranslation } from "../../../../lib/i18n/i18nContext"

interface CalculationsTabProps {
  lines?: SettlementLine[]
  statements?: OperatorStatementSummary[]
  runId?: string
}

/**
 * Tab Tính toán trong màn Chi tiết Đợt quyết toán.
 * Hiển thị mô tả công thức tính theo QĐ 3680 / QĐ 3316 và bảng phân cấp Cha (Mã vé) - Con (Tuyến lùi vào trong).
 * Bảng được dùng chung thông qua component SettlementBreakdownTreeTable.
 * Đọc 100% dữ liệu từ API lines, hỗ trợ đa ngôn ngữ vi/en đầy đủ.
 */
export function CalculationsTab({
  lines = [],
}: CalculationsTabProps) {
  const { t } = useTranslation()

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
                    fallback: "Cơ chế tính toán & phân bổ doanh thu thanh quyết toán",
                  })}
                </span>
                <Tag color="blue" className="!m-0 !font-semibold text-xs">
                  {t("clearing.calcPolicyPeriodPass", { fallback: "Vé tháng: QĐ 3680 Điều 15.4" })}
                </Tag>
                <Tag color="emerald" className="!m-0 !font-semibold text-xs">
                  {t("clearing.calcPolicySingleRide", { fallback: "Vé lượt: 100% cước trực tiếp ĐVVH" })}
                </Tag>
                <Tag color="cyan" className="!m-0 !font-semibold text-xs">
                  {t("clearing.calcPolicyAppendix", { fallback: "QĐ 3316 Phụ lục I" })}
                </Tag>
              </div>
              <div className="text-xs text-slate-600 mt-0.5">
                {t("clearing.calcHierarchicalNote", {
                  fallback:
                    "Bảng phân cấp: Hàng cha (Mã vé & Chủ sở hữu) • Hàng con (Tuyến vận hành & Đơn vị thụ hưởng lùi vào trong)",
                })}
              </div>
            </div>
          </div>
          <div className="flex items-center gap-2 flex-wrap flex-shrink-0">
            <Tag color="orange" className="!m-0 !text-xs !font-semibold">
              {t("clearing.calcRateBus", { fallback: "Bus: 3.000đ + 450đ/km" })}
            </Tag>
            <Tag color="purple" className="!m-0 !text-xs !font-semibold">
              {t("clearing.calcRateMetro", { fallback: "Metro: 8.000đ + 850đ/km" })}
            </Tag>
          </div>
        </div>

        {/* 2 Clear Settlement Mechanics Boxes */}
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
          {/* Box 1: Vé tháng liên thông (DTi Prorata) */}
          <div className="bg-white/95 border border-blue-200 rounded-lg p-3.5 shadow-xs flex flex-col justify-between space-y-2">
            <div className="flex items-center justify-between gap-2 border-b border-blue-100 pb-2">
              <div className="flex items-center gap-2">
                <Tag color="blue" className="!font-bold !text-xs !m-0">
                  {t("clearing.calcPassBoxTitle", {
                    fallback: "1. Vé thời gian đa phương thức (PASS_PRORATA)",
                  })}
                </Tag>
              </div>
              <span className="text-[11px] font-semibold text-blue-700 bg-blue-50 px-2 py-0.5 rounded">
                {t("clearing.calcPassBoxBadge", { fallback: "Phân bổ theo tỷ trọng DTi" })}
              </span>
            </div>

            <div className="flex items-center justify-center gap-2.5 text-sm md:text-base text-slate-800 py-1 flex-wrap">
              <span className="font-serif font-bold text-blue-700 italic text-xl">
                DT<sub>i</sub>
              </span>
              <span className="font-bold text-slate-400 text-lg">=</span>
              <div className="inline-flex flex-col items-center px-1">
                <div className="border-b-2 border-slate-700 px-2 pb-0.5 font-medium text-slate-900 text-xs md:text-sm">
                  K<sub>i</sub>
                </div>
                <div className="px-2 pt-0.5 text-slate-500 text-[11px] md:text-xs font-mono">
                  ∑ K<sub>j</sub>
                </div>
              </div>
              <span className="font-bold text-slate-400 text-lg">×</span>
              <span className="font-serif font-bold text-slate-900 text-xs md:text-sm">P</span>
            </div>

            <div className="text-[11px] text-slate-600 bg-blue-50/50 p-2 rounded border border-blue-100">
              {t("clearing.calcPassBoxDesc", {
                fallback:
                  "Trọng số tuyến: Kᵢ = aᵢ × Đơn giá mở cửa + bᵢ × Đơn giá/km. P là giá bán vé tháng. Phân bổ bảo toàn doanh thu ∑ DTᵢ = P.",
              })}
            </div>
          </div>

          {/* Box 2: Vé lượt điện tử (Direct 100%) */}
          <div className="bg-white/95 border border-emerald-200 rounded-lg p-3.5 shadow-xs flex flex-col justify-between space-y-2">
            <div className="flex items-center justify-between gap-2 border-b border-emerald-100 pb-2">
              <div className="flex items-center gap-2">
                <Tag color="emerald" className="!font-bold !text-xs !m-0">
                  {t("clearing.calcSingleBoxTitle", {
                    fallback: "2. Vé lượt & Cước phát sinh (SINGLE_RIDE)",
                  })}
                </Tag>
              </div>
              <span className="text-[11px] font-semibold text-emerald-800 bg-emerald-50 px-2 py-0.5 rounded">
                {t("clearing.calcSingleBoxBadge", { fallback: "Doanh thu trực tiếp 100%" })}
              </span>
            </div>

            <div className="flex items-center justify-center gap-2.5 text-sm md:text-base text-slate-800 py-2 flex-wrap">
              <span className="font-bold text-emerald-800 text-sm md:text-base">
                {t("clearing.calcSingleBoxRevenue", { fallback: "Doanh thu ĐVVH" })}
              </span>
              <span className="font-bold text-slate-400 text-lg">=</span>
              <span className="font-bold text-emerald-900 bg-emerald-50 px-3 py-1 rounded border border-emerald-300 text-xs md:text-sm shadow-2xs">
                {t("clearing.calcSingleBoxFormula", {
                  fallback: "100% Cước chặng / Cước tuyến thực thu",
                })}
              </span>
            </div>

            <div className="text-[11px] text-slate-600 bg-emerald-50/50 p-2 rounded border border-emerald-100">
              {t("clearing.calcSingleBoxDesc", {
                fallback:
                  "Không chia DTi: Tiền bán vé lượt thuộc trực tiếp về Đơn vị vận hành tuyến (Hanoi Metro hoặc Transerco). Không tổng hợp vào quỹ phân bổ liên thông.",
              })}
            </div>
          </div>
        </div>

        {/* Column Mappings corresponding to table layout */}
        <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-7 gap-2 pt-1 text-xs">
          <div className="bg-white/90 p-2.5 rounded-lg border border-slate-200 shadow-2xs">
            <div className="font-bold text-[11px] uppercase tracking-wider text-blue-700 mb-0.5">
              {t("clearing.calcColGuideTicket", { fallback: "1. Mã vé" })}
            </div>
            <div className="text-slate-600 leading-snug">
              {t("clearing.calcColGuideTicketDesc", {
                fallback: "Số hiệu vé (ticketNo) từ API hệ thống.",
              })}
            </div>
          </div>
          <div className="bg-white/90 p-2.5 rounded-lg border border-slate-200 shadow-2xs">
            <div className="font-bold text-[11px] uppercase tracking-wider text-teal-700 mb-0.5">
              {t("clearing.calcColGuideOwner", { fallback: "2. Chủ sở hữu vé" })}
            </div>
            <div className="text-slate-600 leading-snug">
              {t("clearing.calcColGuideOwnerDesc", {
                fallback: "Họ tên hành khách sở hữu vé / thẻ.",
              })}
            </div>
          </div>
          <div className="bg-white/90 p-2.5 rounded-lg border border-slate-200 shadow-2xs">
            <div className="font-bold text-[11px] uppercase tracking-wider text-indigo-700 mb-0.5">
              {t("clearing.calcColGuideMechanism", { fallback: "3. Cơ chế & Loại vé" })}
            </div>
            <div className="text-slate-600 leading-snug">
              {t("clearing.calcColGuideMechanismDesc", {
                fallback: "Phân bổ DTi liên thông hoặc cước 100% trực tiếp.",
              })}
            </div>
          </div>
          <div className="bg-white/90 p-2.5 rounded-lg border border-slate-200 shadow-2xs">
            <div className="font-bold text-[11px] uppercase tracking-wider text-purple-700 mb-0.5">
              {t("clearing.calcColGuideRoute", { fallback: "4. Tuyến (Hàng con)" })}
            </div>
            <div className="text-slate-600 leading-snug">
              {t("clearing.calcColGuideRouteDesc", {
                fallback: "Các tuyến vận hành được lùi vào trong theo từng mã vé.",
              })}
            </div>
          </div>
          <div className="bg-white/90 p-2.5 rounded-lg border border-slate-200 shadow-2xs">
            <div className="font-bold text-[11px] uppercase tracking-wider text-amber-700 mb-0.5">
              {t("clearing.calcColGuideOperator", { fallback: "5. Đơn vị vận hành" })}
            </div>
            <div className="text-slate-600 leading-snug">
              {t("clearing.calcColGuideOperatorDesc", {
                fallback: "Đơn vị thụ hưởng (Transerco, Hanoi Metro).",
              })}
            </div>
          </div>
          <div className="bg-white/90 p-2.5 rounded-lg border border-slate-200 shadow-2xs">
            <div className="font-bold text-[11px] uppercase tracking-wider text-emerald-700 mb-0.5">
              {t("clearing.calcColGuideAiBi", { fallback: "6. aᵢ & bᵢ" })}
            </div>
            <div className="text-slate-600 leading-snug">
              {t("clearing.calcColGuideAiBiDesc", { fallback: "aᵢ: Lượt đi. bᵢ: Cự ly km." })}
            </div>
          </div>
          <div className="bg-white/90 p-2.5 rounded-lg border border-slate-200 shadow-2xs">
            <div className="font-bold text-[11px] uppercase tracking-wider text-rose-700 mb-0.5">
              {t("clearing.calcColGuideAmount", { fallback: "7. Số tiền quyết toán" })}
            </div>
            <div className="text-slate-600 leading-snug">
              {t("clearing.calcColGuideAmountDesc", {
                fallback: "Phân bổ DTᵢ hoặc cước vé lượt 100%.",
              })}
            </div>
          </div>
        </div>
      </div>

      {/* Component bảng phân cấp dùng chung */}
      <SettlementBreakdownTreeTable
        lines={lines}
        showOperatorFilter={true}
        showRouteFilter={true}
        title={
          <div className="flex items-center gap-2">
            <span className="font-bold text-text text-sm">
              {t("clearing.calcTableTitle", { fallback: "Bảng phân bổ doanh thu phân cấp" })}
            </span>
            <Tag color="blue" className="!m-0 text-xs font-semibold">
              {t("clearing.calcEntireNetwork", { fallback: "Toàn mạng lưới" })}
            </Tag>
          </div>
        }
        subtitle={t("clearing.calcTableSubtitle", {
          fallback:
            "Hiển thị phân bổ chi tiết cho tất cả các đơn vị vận hành (Metro & Xe buýt) theo dữ liệu API quyết toán",
        })}
        emptyDescription={t("clearing.calcTableEmpty", {
          fallback: "Kỳ đối soát chưa có dữ liệu tính toán từ hệ thống quyết toán",
        })}
      />
    </div>
  )
}
