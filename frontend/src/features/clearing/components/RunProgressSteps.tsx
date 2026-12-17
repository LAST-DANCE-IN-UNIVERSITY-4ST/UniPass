"use client"

import React, { useMemo } from "react"
import {
  CheckOutlined,
  CheckCircleFilled,
  ClockCircleFilled,
  CloseCircleFilled,
  CloseOutlined,
} from "@ant-design/icons"
import type { SettlementRunDetail, SettlementApproval } from "../../../types/clearing"
import { formatDateTime } from "../lib/clearingFormat"
import { useTranslation } from "../../../lib/i18n/i18nContext"

interface RunProgressStepsProps {
  run: SettlementRunDetail
  approvals?: SettlementApproval[]
}

export type ParticipantStatus = "confirmed" | "rejected" | "pending"

interface StepParticipant {
  name: string
  status: ParticipantStatus
  note?: string
}

export type StepState = "done" | "error" | "pending"

export function RunProgressSteps({ run, approvals = [] }: RunProgressStepsProps) {
  const { t } = useTranslation()

  // Mốc thời gian & trạng thái
  const createdAt = run.createdAt ?? run.updatedAt
  const calculatedAt = run.calculatedAt

  // Step 2: Tính toán
  const isCalculated = run.status !== "DRAFT" && run.status !== "CALCULATING"

  // Step 3: Đơn vị vận hành duyệt (Mỗi bên trên 1 line) - Chỉ xét bảng kê của phiên bản hiện hành
  const currentStatements = useMemo(() => {
    const list = run.statements ?? []
    if (run.runVersion) {
      const versionStatements = list.filter((st) => !st.runVersion || st.runVersion === run.runVersion)
      if (versionStatements.length > 0) return versionStatements
    }
    return list
  }, [run.statements, run.runVersion])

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

        // Chỉ coi là từ chối khi chính bảng kê của phiên bản hiện hành ở trạng thái DISPUTED
        const isDisputed = s === "DISPUTED"

        let status: ParticipantStatus = "pending"
        if (isConfirmed) {
          status = "confirmed"
        } else if (isDisputed) {
          status = "rejected"
        }

        return {
          name: st.organizationName || st.organizationCode || "Đơn vị vận hành",
          status,
          note: isDisputed
            ? t("clearing.disputedByOperator", { fallback: "Đã từ chối / khiếu nại" })
            : isConfirmed
            ? t("clearing.confirmed", { fallback: "Đã xác nhận" })
            : t("clearing.pending", { fallback: "Chờ xác nhận" }),
        }
      })
    }
    return [
      { name: "Hanoi Metro", status: "pending" as ParticipantStatus },
      { name: "Transerco", status: "pending" as ParticipantStatus },
    ]
  }, [currentStatements, t])

  const confirmedOperatorsCount = operatorParticipants.filter((p) => p.status === "confirmed").length
  const disputedOperatorsCount = operatorParticipants.filter((p) => p.status === "rejected").length
  const hasDisputedOperator = disputedOperatorsCount > 0
  const isOperatorsAllDone =
    operatorParticipants.length > 0 && operatorParticipants.every((p) => p.status === "confirmed")

  // Step 4: Trình duyệt
  const isSubmitted =
    run.status !== "DRAFT" && run.status !== "CALCULATING" && run.status !== "CALCULATED"

  // Lọc approvals CHỈ của phiên bản hiện hành
  const currentApprovals = useMemo(() => {
    if (!approvals || approvals.length === 0) return []
    if (run.runVersion) {
      return approvals.filter((a) => !a.runVersion || a.runVersion === run.runVersion)
    }
    return approvals
  }, [approvals, run.runVersion])

  // Step 5: Duyệt Cấp 1
  const level1Approval = currentApprovals.find((a) => a.approvalLevel === "LEVEL_1" || a.stepNo === 1)
  const isLevel1Approved =
    run.status === "LEVEL_1_APPROVED" ||
    run.status === "APPROVED" ||
    Boolean(level1Approval && level1Approval.decision === "APPROVED")
  const isLevel1Rejected =
    Boolean(level1Approval && level1Approval.decision === "REJECTED") ||
    (run.status === "REJECTED" && !currentApprovals.some((a) => a.approvalLevel === "LEVEL_2" && a.decision === "REJECTED"))

  // Step 6: Duyệt Cấp 2. The step is done only when the run is APPROVED, that is when every authority required for the run has
  // decided; one authority approving does not finish it (UNI-99-ui §1K).
  const level2Decisions = useMemo(
    () => currentApprovals.filter((a) => a.approvalLevel === "LEVEL_2" || a.stepNo === 2),
    [currentApprovals],
  )
  const level2Approval = level2Decisions[level2Decisions.length - 1]
  const isLevel2Approved = run.status === "APPROVED"
  const isLevel2Rejected = level2Decisions.some((a) => a.decision === "REJECTED")

  // Step 7: Chốt kỳ
  const isClosed = run.status === "APPROVED"

  // Danh sách đối tượng thẩm định Cấp 2 (Sở GTVT & Sở Tài chính nếu có trợ giá)
  const level2Participants: StepParticipant[] = useMemo(() => {
    const hasSubsidy = (run.totalSubsidyVnd ?? 0) > 0 || Boolean(run.hasSubsidy)
    // Each authority is judged by its own decision, matched on the role the policy required.
    const statusOf = (role: string): ParticipantStatus => {
      if (isLevel2Approved) return "confirmed"
      const decision = level2Decisions.find((a) => a.requiredRoleCode === role)
      if (decision?.decision === "APPROVED") return "confirmed"
      if (decision?.decision === "REJECTED") return "rejected"
      return "pending"
    }
    const list: StepParticipant[] = [
      { name: "Sở GTVT Hà Nội", status: statusOf("REGULATOR_APPROVER") },
    ]
    if (hasSubsidy) {
      list.push({ name: "Sở Tài chính", status: statusOf("FINANCE_APPROVER") })
    }
    return list
  }, [run.totalSubsidyVnd, run.hasSubsidy, isLevel2Approved, level2Decisions])

  // 7 Bước theo đúng quy trình nghiệp vụ bù trừ doanh thu
  const steps = [
    {
      stepNo: 1,
      title: t("clearing.stepCreate", { fallback: "Lập kỳ" }),
      participants: [
        {
          name: t("clearing.deptFMC", { fallback: "Trung tâm QL&ĐH (FMC)" }),
          status: "confirmed" as ParticipantStatus,
        },
      ] as StepParticipant[],
      time: createdAt ? formatDateTime(createdAt) : "-",
      status: "done" as StepState,
    },
    {
      stepNo: 2,
      title: t("clearing.stepCalculate", { fallback: "Tính toán" }),
      participants: [
        {
          name: t("clearing.roleDtiEngine", { fallback: "Hệ thống bù trừ DTi" }),
          status: isCalculated ? ("confirmed" as ParticipantStatus) : ("pending" as ParticipantStatus),
        },
      ] as StepParticipant[],
      time: calculatedAt
        ? formatDateTime(calculatedAt)
        : isCalculated
        ? t("clearing.statusCalculated", { fallback: "Đã tính" })
        : t("clearing.statusUncalculated", { fallback: "Chưa tính" }),
      status: (isCalculated ? "done" : "pending") as StepState,
    },
    {
      stepNo: 3,
      title: t("clearing.stepOperatorReview", { fallback: "ĐV vận hành duyệt" }),
      participants: operatorParticipants,
      time: hasDisputedOperator
        ? `${disputedOperatorsCount} bên khiếu nại / từ chối`
        : isOperatorsAllDone
        ? t("clearing.statusAllConfirmed", { fallback: "Đã xác nhận đủ" })
        : isCalculated
        ? `${confirmedOperatorsCount}/${operatorParticipants.length} đã xác nhận`
        : t("clearing.statusUncalculated", { fallback: "Chưa tính toán" }),
      status: (hasDisputedOperator
        ? "error"
        : isOperatorsAllDone || isSubmitted
        ? "done"
        : "pending") as StepState,
    },
    {
      stepNo: 4,
      title: t("clearing.stepSubmit", { fallback: "Trình duyệt" }),
      participants: [
        {
          name: t("clearing.roleFmcStaff", { fallback: "Chuyên viên đối soát" }),
          status: isSubmitted ? ("confirmed" as ParticipantStatus) : ("pending" as ParticipantStatus),
        },
      ] as StepParticipant[],
      time: isSubmitted
        ? t("clearing.statusSubmitted", { fallback: "Đã trình duyệt" })
        : hasDisputedOperator
        ? t("clearing.blockedDispute", { fallback: "Bị chặn do có khiếu nại" })
        : isOperatorsAllDone
        ? t("clearing.statusPendingSubmit", { fallback: "Chờ trình duyệt" })
        : t("clearing.statusUnsubmitted", { fallback: "Chưa trình duyệt" }),
      status: (isSubmitted ? "done" : "pending") as StepState,
    },
    {
      stepNo: 5,
      title: t("clearing.stepLevel1", { fallback: "Duyệt cấp 1" }),
      participants: [
        {
          name: t("clearing.roleLevel1Leader", { fallback: "Lãnh đạo FMC (Cấp 1)" }),
          status: isLevel1Approved
            ? ("confirmed" as ParticipantStatus)
            : isLevel1Rejected
            ? ("rejected" as ParticipantStatus)
            : ("pending" as ParticipantStatus),
        },
      ] as StepParticipant[],
      time: level1Approval
        ? formatDateTime(level1Approval.decidedAt)
        : isLevel1Approved
        ? t("clearing.statusApproved", { fallback: "Đã duyệt" })
        : isLevel1Rejected
        ? t("clearing.statusRejected", { fallback: "Từ chối duyệt" })
        : isSubmitted
        ? t("clearing.statusPendingApproval", { fallback: "Chờ duyệt" })
        : t("clearing.statusUnapproved", { fallback: "Chưa duyệt" }),
      status: (isLevel1Approved ? "done" : isLevel1Rejected ? "error" : "pending") as StepState,
    },
    {
      stepNo: 6,
      title: t("clearing.stepLevel2", { fallback: "Duyệt cấp 2" }),
      participants: level2Participants,
      time: isLevel2Approved && level2Approval
        ? formatDateTime(level2Approval.decidedAt)
        : isLevel2Approved
        ? t("clearing.statusApproved", { fallback: "Đã duyệt" })
        : isLevel2Rejected
        ? t("clearing.statusRejected", { fallback: "Từ chối phê duyệt" })
        : level2Participants.some((p) => p.status === "confirmed")
        ? `${level2Participants.filter((p) => p.status === "confirmed").length}/${level2Participants.length} ${t("clearing.statusDecidedCount", { fallback: "cơ quan đã duyệt" })}`
        : isLevel1Approved
        ? t("clearing.statusPendingApproval", { fallback: "Chờ phê duyệt" })
        : t("clearing.statusUnapproved", { fallback: "Chưa duyệt" }),
      status: (isLevel2Approved ? "done" : isLevel2Rejected ? "error" : "pending") as StepState,
    },
    {
      stepNo: 7,
      title: t("clearing.stepFinalize", { fallback: "Chốt kỳ" }),
      participants: [
        {
          name: t("clearing.roleFinalizer", { fallback: "Sở GTVT / Quyết toán" }),
          status: isClosed ? ("confirmed" as ParticipantStatus) : ("pending" as ParticipantStatus),
        },
      ] as StepParticipant[],
      time: isClosed
        ? t("clearing.statusFinalized", { fallback: "Đã chốt số" })
        : isLevel2Approved
        ? t("clearing.statusPendingFinalize", { fallback: "Chờ chốt số" })
        : t("clearing.statusUnfinalized", { fallback: "Chưa chốt" }),
      status: (isClosed ? "done" : "pending") as StepState,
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
                {s.participants.map((p, pIdx) => {
                  const isConfirmed = p.status === "confirmed"
                  const isRejected = p.status === "rejected"
                  return (
                    <span
                      key={pIdx}
                      title={p.note}
                      className={`inline-flex items-center justify-center gap-1.5 px-2 py-0.5 rounded-full text-[10px] sm:text-[11px] font-semibold border transition-all whitespace-nowrap max-w-full ${
                        isConfirmed
                          ? "bg-emerald-50 text-emerald-800 border-emerald-200 shadow-xs"
                          : isRejected
                          ? "bg-rose-50 text-rose-800 border-rose-300 shadow-xs ring-1 ring-rose-200"
                          : "bg-surface-muted text-text-muted border-border/70"
                      }`}
                    >
                      <span className="truncate max-w-[100px] sm:max-w-[120px]">{p.name}</span>
                      {isConfirmed ? (
                        <CheckCircleFilled className="text-emerald-500 text-xs flex-shrink-0" />
                      ) : isRejected ? (
                        <CloseCircleFilled className="text-rose-500 text-xs flex-shrink-0" />
                      ) : (
                        <ClockCircleFilled className="text-amber-500 text-xs flex-shrink-0" />
                      )}
                    </span>
                  )
                })}
              </div>

              {/* Step indicator circle and connecting line */}
              <div className="relative flex items-center justify-center w-full">
                {idx < steps.length - 1 && (
                  <div
                    className={`absolute top-1/2 left-1/2 w-full h-0.5 -translate-y-1/2 -z-0 ${
                      s.status === "done" && steps[idx + 1].status === "done"
                        ? "bg-primary"
                        : s.status === "error" || steps[idx + 1].status === "error"
                        ? "bg-rose-200"
                        : "bg-gray-200"
                    }`}
                  />
                )}
                <div
                  className={`relative z-10 w-7 h-7 sm:w-8 sm:h-8 rounded-full flex items-center justify-center text-xs font-bold transition-colors ${
                    s.status === "done"
                      ? "bg-primary text-white shadow-xs"
                      : s.status === "error"
                      ? "bg-rose-600 text-white shadow-xs border-2 border-rose-300"
                      : "bg-surface border-2 border-gray-300 text-text-muted"
                  }`}
                >
                  {s.status === "done" ? (
                    <CheckOutlined className="text-xs" />
                  ) : s.status === "error" ? (
                    <CloseOutlined className="text-xs font-bold" />
                  ) : (
                    s.stepNo
                  )}
                </div>
              </div>

              {/* Title & subtitle */}
              <div
                className={`mt-2 text-xs font-bold truncate max-w-full px-0.5 ${
                  s.status === "error" ? "text-rose-700" : "text-text"
                }`}
              >
                {s.title}
              </div>
              <div
                className={`text-[10px] sm:text-[11px] mt-0.5 leading-tight ${
                  s.status === "error" ? "text-rose-600 font-semibold" : "text-text-muted"
                }`}
              >
                {s.time}
              </div>
            </div>
          )
        })}
      </div>
    </div>
  )
}
