"use client"

import React, { useMemo } from "react"
import { CheckOutlined, CheckCircleFilled, ClockCircleFilled } from "@ant-design/icons"
import type { SettlementRunDetail, SettlementApproval } from "../../../types/clearing"
import { formatDateTime } from "../lib/clearingFormat"
import { useTranslation } from "../../../lib/i18n/i18nContext"

interface RunProgressStepsProps {
  run: SettlementRunDetail
  approvals?: SettlementApproval[]
}

interface StepParticipant {
  name: string
  done: boolean
}

export function RunProgressSteps({ run, approvals = [] }: RunProgressStepsProps) {
  const { t } = useTranslation()

  // Mốc thời gian & trạng thái
  const createdAt = run.createdAt ?? run.updatedAt
  const calculatedAt = run.calculatedAt

  // Step 2: Tính toán
  const isCalculated = run.status !== "DRAFT" && run.status !== "CALCULATING"

  // Step 3: Đơn vị vận hành duyệt (Mỗi bên trên 1 line)
  const currentStatements = useMemo(() => run.statements ?? [], [run.statements])
  const operatorParticipants: StepParticipant[] = useMemo(() => {
    if (currentStatements.length > 0) {
      return currentStatements.map((st) => {
        const s = String(st.status || "").toUpperCase()
        const isConfirmed =
          s === "CONFIRMED" ||
          s === "AUTO_CONFIRMED" ||
          s === "FINAL" ||
          s === "PAYOUT_SCHEDULED" ||
          s === "PAID" ||
          s === "PARTIALLY_PAID" ||
          Boolean(st.confirmedAt && s !== "DISPUTED" && s !== "SUPERSEDED")
        return {
          name: st.organizationName || st.organizationCode || "Đơn vị vận hành",
          done: isConfirmed,
        }
      })
    }
    return [
      { name: "Hanoi Metro", done: false },
      { name: "Transerco", done: false },
    ]
  }, [currentStatements])

  const confirmedOperatorsCount = operatorParticipants.filter((p) => p.done).length
  const isOperatorsAllDone =
    operatorParticipants.length > 0 && operatorParticipants.every((p) => p.done)

  // Step 4: Trình duyệt
  const isSubmitted =
    run.status !== "DRAFT" && run.status !== "CALCULATING" && run.status !== "CALCULATED"

  // Step 5: Duyệt Cấp 1
  const level1Approval = approvals.find((a) => a.approvalLevel === "LEVEL_1" || a.stepNo === 1)
  const isLevel1Approved =
    run.status === "LEVEL_1_APPROVED" ||
    run.status === "APPROVED" ||
    Boolean(level1Approval && level1Approval.decision === "APPROVED")

  // Step 6: Duyệt Cấp 2
  const level2Approval = approvals.find((a) => a.approvalLevel === "LEVEL_2" || a.stepNo === 2)
  const isLevel2Approved =
    run.status === "APPROVED" || Boolean(level2Approval && level2Approval.decision === "APPROVED")

  // Step 7: Chốt kỳ
  const isClosed = run.status === "APPROVED"

  // Danh sách đối tượng thẩm định Cấp 2 (Sở GTVT & Sở Tài chính nếu có trợ giá)
  const level2Participants: StepParticipant[] = useMemo(() => {
    const hasSubsidy = (run.totalSubsidyVnd ?? 0) > 0 || Boolean(run.hasSubsidy)
    const list: StepParticipant[] = [
      { name: "Sở GTVT Hà Nội", done: isLevel2Approved },
    ]
    if (hasSubsidy) {
      list.push({ name: "Sở Tài chính", done: isLevel2Approved })
    }
    return list
  }, [run.totalSubsidyVnd, run.hasSubsidy, isLevel2Approved])

  // 7 Bước theo đúng quy trình nghiệp vụ bù trừ doanh thu
  const steps = [
    {
      stepNo: 1,
      title: t("clearing.stepCreate", { fallback: "Lập kỳ" }),
      participants: [
        {
          name: t("clearing.deptFMC", { fallback: "Trung tâm QL&ĐH (FMC)" }),
          done: true,
        },
      ] as StepParticipant[],
      time: createdAt ? formatDateTime(createdAt) : "-",
      done: true,
    },
    {
      stepNo: 2,
      title: t("clearing.stepCalculate", { fallback: "Tính toán" }),
      participants: [
        {
          name: t("clearing.roleDtiEngine", { fallback: "Hệ thống bù trừ DTi" }),
          done: isCalculated,
        },
      ] as StepParticipant[],
      time: calculatedAt
        ? formatDateTime(calculatedAt)
        : isCalculated
        ? t("clearing.statusCalculated", { fallback: "Đã tính" })
        : t("clearing.statusUncalculated", { fallback: "Chưa tính" }),
      done: isCalculated,
    },
    {
      stepNo: 3,
      title: t("clearing.stepOperatorReview", { fallback: "ĐV vận hành duyệt" }),
      participants: operatorParticipants,
      time: isOperatorsAllDone
        ? t("clearing.statusAllConfirmed", { fallback: "Đã xác nhận đủ" })
        : isCalculated
        ? `${confirmedOperatorsCount}/${operatorParticipants.length} đã xác nhận`
        : t("clearing.statusUncalculated", { fallback: "Chưa tính toán" }),
      done: isOperatorsAllDone || isSubmitted,
    },
    {
      stepNo: 4,
      title: t("clearing.stepSubmit", { fallback: "Trình duyệt" }),
      participants: [
        {
          name: t("clearing.roleFmcStaff", { fallback: "Chuyên viên đối soát" }),
          done: isSubmitted,
        },
      ] as StepParticipant[],
      time: isSubmitted
        ? t("clearing.statusSubmitted", { fallback: "Đã trình duyệt" })
        : isOperatorsAllDone
        ? t("clearing.statusPendingSubmit", { fallback: "Chờ trình duyệt" })
        : t("clearing.statusUnsubmitted", { fallback: "Chưa trình duyệt" }),
      done: isSubmitted,
    },
    {
      stepNo: 5,
      title: t("clearing.stepLevel1", { fallback: "Duyệt cấp 1" }),
      participants: [
        {
          name: t("clearing.roleLevel1Leader", { fallback: "Lãnh đạo FMC (Cấp 1)" }),
          done: isLevel1Approved,
        },
      ] as StepParticipant[],
      time: level1Approval
        ? formatDateTime(level1Approval.decidedAt)
        : isLevel1Approved
        ? t("clearing.statusApproved", { fallback: "Đã duyệt" })
        : isSubmitted
        ? t("clearing.statusPendingApproval", { fallback: "Chờ duyệt" })
        : t("clearing.statusUnapproved", { fallback: "Chưa duyệt" }),
      done: isLevel1Approved,
    },
    {
      stepNo: 6,
      title: t("clearing.stepLevel2", { fallback: "Duyệt cấp 2" }),
      participants: level2Participants,
      time: level2Approval
        ? formatDateTime(level2Approval.decidedAt)
        : isLevel2Approved
        ? t("clearing.statusApproved", { fallback: "Đã duyệt" })
        : isLevel1Approved
        ? t("clearing.statusPendingApproval", { fallback: "Chờ phê duyệt" })
        : t("clearing.statusUnapproved", { fallback: "Chưa duyệt" }),
      done: isLevel2Approved,
    },
    {
      stepNo: 7,
      title: t("clearing.stepFinalize", { fallback: "Chốt kỳ" }),
      participants: [
        {
          name: t("clearing.roleFinalizer", { fallback: "Sở GTVT / Quyết toán" }),
          done: isClosed,
        },
      ] as StepParticipant[],
      time: isClosed
        ? t("clearing.statusFinalized", { fallback: "Đã chốt số" })
        : isLevel2Approved
        ? t("clearing.statusPendingFinalize", { fallback: "Chờ chốt số" })
        : t("clearing.statusUnfinalized", { fallback: "Chưa chốt" }),
      done: isClosed,
    },
  ]

  return (
    <div className="bg-surface rounded-xl border border-border p-4 sm:p-5 shadow-sm mb-5 overflow-x-auto">
      <div className="flex items-start justify-between min-w-[720px] w-full">
        {steps.map((s, idx) => {
          return (
            <div key={s.stepNo} className="relative flex flex-col items-center flex-1 text-center px-0.5">
              {/* Participating Actors ABOVE the timeline - Each party on its own line */}
              <div className="h-[52px] flex flex-col justify-end items-center gap-1 mb-2.5 w-full">
                {s.participants.map((p, pIdx) => (
                  <span
                    key={pIdx}
                    className={`inline-flex items-center justify-center gap-1.5 px-2 py-0.5 rounded-full text-[10px] sm:text-[11px] font-semibold border transition-all whitespace-nowrap max-w-full ${
                      p.done
                        ? "bg-emerald-50 text-emerald-800 border-emerald-200 shadow-xs"
                        : "bg-surface-muted text-text-muted border-border/70"
                    }`}
                  >
                    <span className="truncate max-w-[100px] sm:max-w-[120px]">{p.name}</span>
                    {p.done ? (
                      <CheckCircleFilled className="text-emerald-500 text-xs flex-shrink-0" />
                    ) : (
                      <ClockCircleFilled className="text-amber-500 text-xs flex-shrink-0" />
                    )}
                  </span>
                ))}
              </div>

              {/* Step indicator circle and connecting line */}
              <div className="relative flex items-center justify-center w-full">
                {idx < steps.length - 1 && (
                  <div
                    className={`absolute top-1/2 left-1/2 w-full h-0.5 -translate-y-1/2 -z-0 ${
                      s.done && steps[idx + 1].done ? "bg-primary" : "bg-gray-200"
                    }`}
                  />
                )}
                <div
                  className={`relative z-10 w-7 h-7 sm:w-8 sm:h-8 rounded-full flex items-center justify-center text-xs font-bold transition-colors ${
                    s.done
                      ? "bg-primary text-white shadow-xs"
                      : "bg-surface border-2 border-gray-300 text-text-muted"
                  }`}
                >
                  {s.done ? <CheckOutlined className="text-xs" /> : s.stepNo}
                </div>
              </div>

              {/* Title & subtitle */}
              <div className="mt-2 text-xs font-bold text-text truncate max-w-full px-0.5">{s.title}</div>
              <div className="text-[10px] sm:text-[11px] text-text-muted mt-0.5 leading-tight">{s.time}</div>
            </div>
          )
        })}
      </div>
    </div>
  )
}
