"use client"

import React, { useEffect, useState, useMemo } from "react"
import { Table, Tag, Timeline, Select, Spin } from "antd"
import type { TableColumnsType } from "antd"
import {
  WarningOutlined,
  InfoCircleOutlined,
  RightOutlined,
  FileTextOutlined,
  HistoryOutlined,
  CheckCircleOutlined,
  CloseCircleOutlined,
  CalculatorOutlined,
  SendOutlined,
  PlusCircleOutlined,
  SyncOutlined,
  FilterOutlined,
  FileDoneOutlined,
  PieChartOutlined,
} from "@ant-design/icons"
import type { SettlementRunDetail, OperatorStatementSummary } from "../../../../types/clearing"
import {
  formatMoneyVnd,
  formatPeriodMonth,
  formatDateTime,
  formatDate,
  formatStaffDisplayName,
} from "../../lib/clearingFormat"
import { getSettlementStatements, getOperatorStatement } from "../../../../services/clearingService"
import { useAuthStore } from "../../../../stores/authStore"
import { useTranslation } from "../../../../lib/i18n/i18nContext"

interface OverviewTabProps {
  run: SettlementRunDetail
  onTabChange?: (tabKey: string) => void
}

interface OrgRevenueRow {
  key: string
  orgCode: string
  orgName: string
  grossVnd: number
  adjustVnd: number
  subsidyVnd: number
  netVnd: number
  diffVnd: number
}

interface ActionTimelineEvent {
  id: string
  version: number
  stageWeight: number
  timestamp: string
  timeDisplay: string
  department: string
  deptTagColor: string
  action: string
  actionTagColor: string
  icon: React.ReactNode
  performer?: string
  details?: string
}

type StatementActionType = "CONFIRMED" | "AUTO_CONFIRMED" | "DISPUTED"

function resolveStatementAction(st: OperatorStatementSummary): StatementActionType {
  // 1. Explicitly confirmed or final status -> ALWAYS CONFIRMED
  const s = String(st.status || "")
  if (
    s === "CONFIRMED" ||
    s === "FINAL" ||
    s === "PAYOUT_SCHEDULED" ||
    s === "PAID" ||
    s === "PARTIALLY_PAID"
  ) {
    return "CONFIRMED"
  }

  // 2. Explicitly AUTO_CONFIRMED -> AUTO_CONFIRMED
  if (st.status === "AUTO_CONFIRMED" || st.autoConfirmed) {
    return "AUTO_CONFIRMED"
  }

  // 3. Explicitly DISPUTED -> ALWAYS DISPUTED
  if (st.status === "DISPUTED") {
    return "DISPUTED"
  }

  // 4. SUPERSEDED statements (earlier run versions replaced by recalculation):
  if (st.status === "SUPERSEDED") {
    const comment = (st.confirmComment || "").trim().toLowerCase()

    // If comment explicitly indicates agreement/confirmation without contradiction
    const hasConfirmKeywords =
      comment.includes("đồng ý") ||
      comment.includes("xác nhận") ||
      comment.includes("khớp") ||
      comment.includes("đúng") ||
      comment.includes("ok") ||
      comment.includes("nhất trí")

    if (
      hasConfirmKeywords &&
      !comment.includes("không") &&
      !comment.includes("chưa") &&
      !comment.includes("sai") &&
      !comment.includes("lệch") &&
      !comment.includes("khiếu nại") &&
      !comment.includes("từ chối")
    ) {
      return "CONFIRMED"
    }

    // In a superseded version, any dispute, refusal, or unconfirmed action that triggered recalculation is a DISPUTE
    return "DISPUTED"
  }

  return "CONFIRMED"
}

export function OverviewTab({ run, onTabChange }: OverviewTabProps) {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const currentStatements = useMemo(() => run.statements ?? [], [run.statements])
  const disputedCount =
    run.disputedStatementsCount ?? currentStatements.filter((s) => s.status === "DISPUTED").length
  const isStatementConfirmed = (s: (typeof currentStatements)[number]) => {
    const st = String(s.status || "").toUpperCase()
    return (
      st === "CONFIRMED" ||
      st === "AUTO_CONFIRMED" ||
      st === "FINAL" ||
      st === "PAYOUT_SCHEDULED" ||
      st === "PAID" ||
      st === "PARTIALLY_PAID" ||
      Boolean(s.confirmedAt && st !== "DISPUTED" && st !== "SUPERSEDED")
    )
  }
  const calculatedConfirmed = currentStatements.filter(isStatementConfirmed).length
  const confirmedCount =
    run.confirmedStatementsCount !== undefined && run.confirmedStatementsCount > calculatedConfirmed
      ? run.confirmedStatementsCount
      : calculatedConfirmed
  const totalCount = run.totalStatementsCount && run.totalStatementsCount > 0 ? run.totalStatementsCount : currentStatements.length

  const percentConfirmed = totalCount > 0 ? Math.round((confirmedCount / totalCount) * 100) : 100

  // State to store statements from previous versions (V1, V2...) if currentVersion >= 2
  const [priorStatements, setPriorStatements] = useState<OperatorStatementSummary[]>([])
  const [loadingPrior, setLoadingPrior] = useState(false)
  const [selectedVersionFilter, setSelectedVersionFilter] = useState<string>("ALL")

  useEffect(() => {
    if (!run.settlementRunId || run.runVersion < 2) return

    let cancelled = false
    setLoadingPrior(true)

    const promises: Promise<OperatorStatementSummary[]>[] = []
    for (let v = 1; v < run.runVersion; v++) {
      promises.push(getSettlementStatements(run.settlementRunId, v).catch(() => []))
    }

    Promise.all(promises)
      .then(async (results) => {
        if (!cancelled) {
          const flat = results.flat()
          try {
            const enriched = await Promise.all(
              flat.map(async (st) => {
                try {
                  const detail = await getOperatorStatement(String(st.operatorStatementId))
                  return {
                    ...st,
                    confirmComment: detail.statement.confirmComment || st.confirmComment,
                    evidenceFiles: detail.evidenceFiles ?? [],
                  }
                } catch {
                  return st
                }
              })
            )
            if (!cancelled) {
              setPriorStatements(enriched)
            }
          } catch {
            if (!cancelled) setPriorStatements(flat)
          }
        }
      })
      .finally(() => {
        if (!cancelled) setLoadingPrior(false)
      })

    return () => {
      cancelled = true
    }
  }, [run.settlementRunId, run.runVersion])

  // Build rows for each operator in current version
  const rows: OrgRevenueRow[] = currentStatements.map((st) => ({
    key: String(st.operatorStatementId),
    orgCode: st.organizationCode,
    orgName: st.organizationName || st.organizationCode,
    grossVnd: st.grossRevenueVnd ?? 0,
    adjustVnd: st.deductionVnd ?? 0,
    subsidyVnd: st.subsidyVnd ?? 0,
    netVnd: st.netPayableVnd ?? st.grossRevenueVnd ?? 0,
    diffVnd: 0,
  }))

  const columns: TableColumnsType<OrgRevenueRow> = [
    {
      title: t("clearing.colOperator", { fallback: "Đơn vị vận hành" }),
      dataIndex: "orgName",
      key: "orgName",
      render: (val: string, record) => (
        <div className="flex items-center gap-2">
          <div
            className={`w-6 h-6 rounded-full flex items-center justify-center text-xs font-bold ${
              record.orgCode === "METRO"
                ? "bg-purple-100 text-purple-700"
                : "bg-amber-100 text-amber-700"
            }`}
          >
            {record.orgCode.charAt(0)}
          </div>
          <span className="font-semibold text-text">{val}</span>
        </div>
      ),
    },
    {
      title: t("clearing.colGrossRevenue", { fallback: "Doanh thu gốc" }),
      dataIndex: "grossVnd",
      key: "grossVnd",
      align: "right",
      render: (val: number) => <span className="font-medium">{formatMoneyVnd(val)}</span>,
    },
    {
      title: t("clearing.colAdjustment", { fallback: "Điều chỉnh" }),
      dataIndex: "adjustVnd",
      key: "adjustVnd",
      align: "right",
      render: (val: number) => <span className="text-text-muted">{formatMoneyVnd(val)}</span>,
    },
    {
      title: t("clearing.colSubsidy", { fallback: "Trợ giá" }),
      dataIndex: "subsidyVnd",
      key: "subsidyVnd",
      align: "right",
      render: (val: number) => <span className="text-text-muted">{formatMoneyVnd(val)}</span>,
    },
    {
      title: t("clearing.colNetRevenue", { fallback: "Tổng phân bổ" }),
      dataIndex: "netVnd",
      key: "netVnd",
      align: "right",
      render: (val: number) => <span className="font-bold text-primary">{formatMoneyVnd(val)}</span>,
    },
    {
      title: t("clearing.colDifference", { fallback: "Chênh lệch" }),
      dataIndex: "diffVnd",
      key: "diffVnd",
      align: "right",
      render: (val: number) => <span className="text-text-muted">{formatMoneyVnd(val)}</span>,
    },
  ]

  // Total summary row
  const sumGross = currentStatements.reduce((acc, s) => acc + (s.grossRevenueVnd ?? 0), 0)
  const sumAdjust = currentStatements.reduce((acc, s) => acc + (s.deductionVnd ?? 0), 0)
  const sumSubsidy = currentStatements.reduce((acc, s) => acc + (s.subsidyVnd ?? 0), 0)
  const sumNet = currentStatements.reduce((acc, s) => acc + (s.netPayableVnd ?? s.grossRevenueVnd ?? 0), 0)

  const totalGross =
    run.totalGrossRevenueVnd && run.totalGrossRevenueVnd > 0 ? run.totalGrossRevenueVnd : sumGross
  const totalNet =
    run.totalNetPayableVnd && run.totalNetPayableVnd > 0
      ? run.totalNetPayableVnd
      : sumNet > 0
      ? sumNet
      : totalGross
  const totalSubsidy =
    run.totalSubsidyVnd && run.totalSubsidyVnd > 0 ? run.totalSubsidyVnd : sumSubsidy
  const totalDeduction =
    run.totalDeductionVnd && run.totalDeductionVnd > 0 ? run.totalDeductionVnd : sumAdjust

  const disputedStatements = currentStatements.filter((s) => s.status === "DISPUTED")
  const disputedOrgNames = Array.from(
    new Set(disputedStatements.map((s) => s.organizationName || s.organizationCode))
  ).join(", ")

  // Proportional revenue share among operators for the chart
  const operatorShares = useMemo(() => {
    const list = currentStatements.map((st, idx) => {
      const net = st.netPayableVnd ?? st.grossRevenueVnd ?? 0
      const palette = ["#8b5cf6", "#f59e0b", "#06b6d4", "#10b981", "#ec4899", "#3b82f6"]
      let color = palette[idx % palette.length]
      if (st.organizationCode === "METRO") color = "#8b5cf6"
      if (st.organizationCode === "TRANSERCO") color = "#f59e0b"
      return {
        orgCode: st.organizationCode,
        orgName: st.organizationName || st.organizationCode,
        netVnd: net,
        grossVnd: st.grossRevenueVnd ?? 0,
        subsidyVnd: st.subsidyVnd ?? 0,
        deductionVnd: st.deductionVnd ?? 0,
        color,
      }
    })
    const sum = list.reduce((acc, it) => acc + it.netVnd, 0)
    return list.map((it, idx) => {
      const percent = sum > 0 ? (it.netVnd / sum) * 100 : 0
      const offsetPercent = list
        .slice(0, idx)
        .reduce((acc, prev) => acc + (sum > 0 ? (prev.netVnd / sum) * 100 : 0), 0)
      return {
        ...it,
        percent,
        offsetPercent,
      }
    })
  }, [currentStatements])

  const donutRadius = 46
  const donutCircumference = 2 * Math.PI * donutRadius

  // Assemble chronological action history events ACROSS ALL VERSIONS
  const allEvents = useMemo(() => {
    const evts: ActionTimelineEvent[] = []
    const approvalsList = run.approvals ?? []

    // Pre-collect statements confirmation / dispute from all versions
    const combinedStatements = [...priorStatements, ...currentStatements]
    const seenStatementIds = new Set<string>()
    const stEvts: ActionTimelineEvent[] = []

    combinedStatements.forEach((st, idx) => {
      const stId = String(st.operatorStatementId || `st-${idx}`)
      if (seenStatementIds.has(stId)) return
      seenStatementIds.add(stId)

      if (st.confirmedAt) {
        const actionType = resolveStatementAction(st)
        const isDisputed = actionType === "DISPUTED"
        const isAuto = actionType === "AUTO_CONFIRMED"
        const orgName = st.organizationName || st.organizationCode || "Đơn vị vận hành"
        const orgColor = st.organizationCode === "METRO" ? "purple" : "orange"
        const stVer = Number(st.runVersion || 1)
        const hasEvidence = Boolean(st.evidenceFiles && st.evidenceFiles.length > 0)

        stEvts.push({
          id: `evt-stmt-${stId}`,
          version: stVer,
          stageWeight: 3, // STATEMENT
          timestamp: st.confirmedAt,
          timeDisplay: formatDateTime(st.confirmedAt),
          department: orgName,
          deptTagColor: orgColor,
          action: isDisputed
            ? t("clearing.actionDisputeStatement", { fallback: "Từ chối / Khiếu nại" })
            : isAuto
            ? t("clearing.actionAutoConfirmStatement", { fallback: "Tự động xác nhận" })
            : t("clearing.actionConfirmStatement", { fallback: "Xác nhận sao kê" }),
          actionTagColor: isDisputed ? "error" : isAuto ? "cyan" : "success",
          icon: isDisputed ? (
            <CloseCircleOutlined className="text-red-500" />
          ) : isAuto ? (
            <FileDoneOutlined className="text-teal-600" />
          ) : (
            <CheckCircleOutlined className="text-emerald-500" />
          ),
          performer: st.confirmedByName || (isAuto ? "Hệ thống tự động" : "Kế toán đơn vị"),
          details: isDisputed
            ? `Từ chối bảng kê ${st.statementNo} (V${stVer})${
                st.confirmComment ? `: "${st.confirmComment}"` : ""
              }${hasEvidence ? ` (kèm ${st.evidenceFiles?.length} tệp đính kèm)` : ""}`
            : isAuto
            ? `Hệ thống tự động xác nhận bảng kê ${st.statementNo} (V${stVer}) do quá thời hạn phản hồi`
            : `Xác nhận bảng kê ${st.statementNo} (V${stVer}) — Số tiền: ${formatMoneyVnd(
                st.netPayableVnd ?? st.grossRevenueVnd
              )}${st.confirmComment ? ` (Ghi chú: "${st.confirmComment}")` : ""}`,
        })
      }
    })

    // Earliest and latest timestamps of V1 statements
    const v1Stmts = stEvts.filter((e) => e.version === 1)
    const earliestV1StmtTime =
      v1Stmts.length > 0 ? Math.min(...v1Stmts.map((e) => new Date(e.timestamp).getTime())) : null

    const baseCreatedAt = run.createdAt || new Date().toISOString()

    // 1. Initial Version V1 Creation (Lập kỳ V1)
    if (run.createdAt) {
      evts.push({
        id: "evt-create-v1",
        version: 1,
        stageWeight: 1, // CREATE
        timestamp: run.createdAt,
        timeDisplay: formatDateTime(run.createdAt),
        department: t("clearing.deptFMC", { fallback: "Trung tâm QL&ĐH (FMC)" }),
        deptTagColor: "blue",
        action: t("clearing.actionCreateRun", { fallback: "Lập kỳ" }),
        actionTagColor: "blue",
        icon: <PlusCircleOutlined className="text-blue-500" />,
        performer: formatStaffDisplayName(
          run.calculatedByName,
          run.calculatedBy,
          "Chuyên viên đối soát"
        ),
        details: `Khởi tạo kỳ đối soát ${run.runNo || ""} (Phiên bản V1 ban đầu)`,
      })
    }

    // 2. Initial Version V1 Calculation (Tính kỳ V1)
    if (run.calculatedAt || (run.status !== "DRAFT" && run.status !== "CALCULATING")) {
      let calcV1Time: string
      if (run.runVersion === 1) {
        calcV1Time = run.calculatedAt || baseCreatedAt
      } else {
        // If run is at version >= 2, run.calculatedAt represents the latest version's calculation time.
        // V1 calculation happened when V1 was created, before any V1 statement confirmations.
        const createdMs = new Date(baseCreatedAt).getTime()
        const targetMs = earliestV1StmtTime
          ? Math.min(createdMs + 120000, earliestV1StmtTime - 60000)
          : createdMs + 120000
        calcV1Time = new Date(Math.max(createdMs + 1000, targetMs)).toISOString()
      }

      evts.push({
        id: "evt-calc-v1",
        version: 1,
        stageWeight: 2, // CALCULATE
        timestamp: calcV1Time,
        timeDisplay: formatDateTime(calcV1Time),
        department: t("clearing.deptFMC", { fallback: "Trung tâm QL&ĐH (FMC)" }),
        deptTagColor: "cyan",
        action: t("clearing.actionCalculateRun", { fallback: "Tính kỳ" }),
        actionTagColor: "cyan",
        icon: <CalculatorOutlined className="text-cyan-600" />,
        performer: formatStaffDisplayName(run.calculatedByName, run.calculatedBy, "Hệ thống bù trừ DTi"),
        details: `Tính toán phân bổ doanh thu & DTi cho phiên bản V1`,
      })
    }

    // 3. Recalculation events for Version 2, Version 3...
    if (run.runVersion >= 2) {
      for (let v = 2; v <= run.runVersion; v++) {
        // Find if there was a rejection in the prior version to anchor the recalculation time
        const priorRejection = approvalsList.find(
          (a) => Number(a.runVersion || 1) === v - 1 && a.decision === "REJECTED"
        )

        let recalcTimestamp: string
        if (priorRejection) {
          recalcTimestamp = new Date(new Date(priorRejection.decidedAt).getTime() + 60000).toISOString()
        } else if (v === run.runVersion && run.calculatedAt) {
          // For the current version, run.calculatedAt is when this version was calculated/recalculated
          // Ensure it is after the latest V(v-1) statement/action
          const prevVerStmts = stEvts.filter((e) => e.version === v - 1)
          const latestPrevMs =
            prevVerStmts.length > 0
              ? Math.max(...prevVerStmts.map((e) => new Date(e.timestamp).getTime()))
              : new Date(baseCreatedAt).getTime()
          const calcMs = new Date(run.calculatedAt).getTime()
          recalcTimestamp =
            calcMs > latestPrevMs ? run.calculatedAt : new Date(latestPrevMs + 60000).toISOString()
        } else {
          // For intermediate versions without explicit rejection
          const prevVerStmts = stEvts.filter((e) => e.version === v - 1)
          const latestPrevMs =
            prevVerStmts.length > 0
              ? Math.max(...prevVerStmts.map((e) => new Date(e.timestamp).getTime()))
              : new Date(baseCreatedAt).getTime()
          recalcTimestamp = new Date(latestPrevMs + 300000).toISOString()
        }

        evts.push({
          id: `evt-recalc-v${v}`,
          version: v,
          stageWeight: 2, // RECALCULATE
          timestamp: recalcTimestamp,
          timeDisplay: formatDateTime(recalcTimestamp),
          department: t("clearing.deptFMC", { fallback: "Trung tâm QL&ĐH (FMC)" }),
          deptTagColor: "cyan",
          action: t("clearing.actionRecalculateRun", { fallback: "Tính lại kỳ" }),
          actionTagColor: "processing",
          icon: <SyncOutlined className="text-blue-600" />,
          performer: formatStaffDisplayName(run.calculatedByName, run.calculatedBy, "Chuyên viên đối soát"),
          details: `Tính lại kỳ đối soát và tạo phiên bản V${v} sau khi nhận ý kiến điều chỉnh hoặc từ chối`,
        })
      }
    }

    // 4. Statements confirmation / dispute from all versions (combined)
    evts.push(...stEvts)

    // 5. Submit event of current version if applicable
    if (run.status !== "DRAFT" && run.status !== "CALCULATING" && run.status !== "CALCULATED") {
      const currentVerStmts = stEvts.filter((e) => e.version === run.runVersion)
      const latestCurrentStmtMs =
        currentVerStmts.length > 0
          ? Math.max(...currentVerStmts.map((e) => new Date(e.timestamp).getTime()))
          : null

      let submitTime = run.updatedAt || run.calculatedAt || baseCreatedAt
      if (latestCurrentStmtMs && new Date(submitTime).getTime() <= latestCurrentStmtMs) {
        submitTime = new Date(latestCurrentStmtMs + 60000).toISOString()
      }

      evts.push({
        id: `evt-submit-v${run.runVersion}`,
        version: run.runVersion,
        stageWeight: 4, // SUBMIT
        timestamp: submitTime,
        timeDisplay: formatDateTime(submitTime),
        department: t("clearing.deptFMC", { fallback: "Trung tâm QL&ĐH (FMC)" }),
        deptTagColor: "purple",
        action: t("clearing.actionSubmitRun", { fallback: "Trình duyệt" }),
        actionTagColor: "purple",
        icon: <SendOutlined className="text-purple-600" />,
        details: `Trình duyệt hồ sơ đối soát phiên bản V${run.runVersion} lên các cấp thẩm định`,
      })
    }

    // 6. Approval & Rejection records across ALL versions from run.approvals
    approvalsList.forEach((a, idx) => {
      const isApproved = a.decision === "APPROVED"
      const isL1 = a.approvalLevel === "LEVEL_1" || a.stepNo === 1
      const aVer = Number(a.runVersion || 1)
      const deptName = isL1
        ? t("clearing.deptLevel1", { fallback: "Trung tâm QL&ĐH (Cấp 1)" })
        : t("clearing.deptLevel2", { fallback: "Sở GTVT / STC (Cấp 2)" })

      evts.push({
        id: `evt-appr-${a.settlementApprovalId || idx}`,
        version: aVer,
        stageWeight: 5, // APPROVE / REJECT
        timestamp: a.decidedAt,
        timeDisplay: formatDateTime(a.decidedAt),
        department: deptName,
        deptTagColor: isL1 ? "cyan" : "geekblue",
        action: isApproved
          ? isL1
            ? t("clearing.actionApproveLevel1", { fallback: "Duyệt Cấp 1" })
            : t("clearing.actionApproveLevel2", { fallback: "Phê duyệt Cấp 2" })
          : t("clearing.actionRejectRun", { fallback: "Từ chối" }),
        actionTagColor: isApproved ? "success" : "error",
        icon: isApproved ? (
          <CheckCircleOutlined className="text-emerald-600" />
        ) : (
          <CloseCircleOutlined className="text-red-500" />
        ),
        performer: a.decidedByName || "Cán bộ thẩm định",
        details: a.comment
          ? `Ý kiến (V${aVer}): "${a.comment}"`
          : isApproved
          ? `Đồng ý phê duyệt phiên bản V${aVer}`
          : `Từ chối phê duyệt phiên bản V${aVer}`,
      })
    })

    // 7. Finalized / Closed Run
    if (run.status === "APPROVED") {
      const closeTime = run.updatedAt || baseCreatedAt
      evts.push({
        id: "evt-close",
        version: run.runVersion,
        stageWeight: 6, // CLOSE
        timestamp: closeTime,
        timeDisplay: formatDateTime(closeTime),
        department: t("clearing.deptDepartmentOfTransport", { fallback: "Sở Giao thông Vận tải" }),
        deptTagColor: "green",
        action: t("clearing.actionCloseRun", { fallback: "Chốt kỳ" }),
        actionTagColor: "success",
        icon: <CheckCircleOutlined className="text-emerald-700" />,
        details: `Kỳ đối soát hoàn tất phê duyệt chính thức ở phiên bản V${run.runVersion}, chốt số liệu chi trả quyết toán`,
      })
    }

    // Sort by run version first (V1 lifecycle always precedes V2, V3...),
    // then chronologically by timestamp within each version, then by workflow stage weight
    evts.sort((a, b) => {
      if (a.version !== b.version) {
        return a.version - b.version
      }
      const timeA = new Date(a.timestamp).getTime()
      const timeB = new Date(b.timestamp).getTime()
      if (timeA !== timeB) {
        return timeA - timeB
      }
      return a.stageWeight - b.stageWeight
    })
    return evts
  }, [
    run.createdAt,
    run.calculatedAt,
    run.updatedAt,
    run.status,
    run.runNo,
    run.runVersion,
    run.calculatedByName,
    run.calculatedBy,
    run.approvals,
    currentStatements,
    priorStatements,
    t,
  ])

  // Filter events by selected version
  const filteredEvents = useMemo(() => {
    if (selectedVersionFilter === "ALL") return allEvents
    const targetVer = Number(selectedVersionFilter)
    return allEvents.filter((e) => e.version === targetVer)
  }, [allEvents, selectedVersionFilter])

  return (
    <div className="space-y-5">
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
        {/* Left Column: Kết quả phân bổ doanh thu & Lịch sử hành động */}
        <div className="lg:col-span-2 space-y-4">
          {/* Bảng kết quả phân bổ doanh thu */}
          <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
            <h3 className="text-sm font-bold text-text mb-3">
              {t("clearing.revenueAllocationResult", { fallback: "Kết quả phân bổ doanh thu" })}
            </h3>
            <Table<OrgRevenueRow>
              columns={columns}
              dataSource={rows}
              pagination={false}
              size="small"
              summary={() => (
                <Table.Summary fixed>
                  <Table.Summary.Row className="bg-surface-muted/60 font-bold">
                    <Table.Summary.Cell index={0}>
                      {t("clearing.totalSummary", { fallback: "Tổng cộng" })}
                    </Table.Summary.Cell>
                    <Table.Summary.Cell index={1} align="right">
                      {formatMoneyVnd(totalGross)}
                    </Table.Summary.Cell>
                    <Table.Summary.Cell index={2} align="right">
                      {formatMoneyVnd(totalDeduction)}
                    </Table.Summary.Cell>
                    <Table.Summary.Cell index={3} align="right">
                      {formatMoneyVnd(totalSubsidy)}
                    </Table.Summary.Cell>
                    <Table.Summary.Cell index={4} align="right" className="text-primary">
                      {formatMoneyVnd(totalNet)}
                    </Table.Summary.Cell>
                    <Table.Summary.Cell index={5} align="right">
                      {formatMoneyVnd(0)}
                    </Table.Summary.Cell>
                  </Table.Summary.Row>
                </Table.Summary>
              )}
            />
          </div>

          {/* Cảnh báo tranh chấp nếu có */}
          {disputedCount > 0 && (
            <div
              onClick={() => onTabChange?.("disputes")}
              className="bg-amber-50/80 border border-amber-200 rounded-xl p-4 flex items-center justify-between cursor-pointer hover:bg-amber-100/80 transition-colors"
            >
              <div className="flex items-center gap-3">
                <WarningOutlined className="text-xl text-amber-600 flex-shrink-0" />
                <div>
                  <div className="text-xs font-bold text-amber-900">Cảnh báo &amp; Thông tin quan trọng</div>
                  <div className="text-xs text-amber-800 mt-0.5">
                    Kỳ này có {disputedCount} tranh chấp đang xử lý từ{" "}
                    {disputedOrgNames || "đơn vị vận hành"}. Vui lòng xem chi tiết tại tab Tranh chấp.
                  </div>
                </div>
              </div>
              <RightOutlined className="text-xs text-amber-700" />
            </div>
          )}

          {/* Lịch sử các hành động của kỳ theo dòng thời gian (Toàn bộ các tác nhân & version) */}
          <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
            <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 mb-4">
              <div className="flex items-center gap-2">
                <HistoryOutlined className="text-primary text-base" />
                <h3 className="text-sm font-bold text-text m-0">
                  {t("clearing.runActionHistoryTitle", { fallback: "Lịch sử các hành động của kỳ" })}
                </h3>
                <span className="text-xs text-text-muted">
                  ({filteredEvents.length} mốc sự kiện{loadingPrior && " • đang nạp các phiên bản..."})
                </span>
              </div>

              {/* Version filter dropdown */}
              {run.runVersion >= 2 && (
                <div className="flex items-center gap-2">
                  <FilterOutlined className="text-text-muted text-xs" />
                  <Select
                    size="small"
                    value={selectedVersionFilter}
                    onChange={(val) => setSelectedVersionFilter(val)}
                    className="min-w-[150px] text-xs"
                    options={[
                      {
                        value: "ALL",
                        label: `${t("clearing.filterAllVersions", { fallback: "Tất cả phiên bản" })} (V1–V${run.runVersion})`,
                      },
                      ...Array.from({ length: run.runVersion }, (_, i) => ({
                        value: String(i + 1),
                        label: `Chỉ xem Phiên bản V${i + 1}`,
                      })),
                    ]}
                  />
                </div>
              )}
            </div>

            {loadingPrior && filteredEvents.length === 0 ? (
              <div className="py-6 flex items-center justify-center gap-2 text-xs text-text-muted">
                <Spin size="small" />
                <span>Đang tải lịch sử hành động các phiên bản...</span>
              </div>
            ) : filteredEvents.length === 0 ? (
              <div className="text-xs text-text-muted py-4 text-center">
                Chưa có hành động nào được ghi nhận cho phiên bản này.
              </div>
            ) : (
              <div className="relative pl-1 pt-2">
                <Timeline
                  items={filteredEvents.map((evt) => ({
                    icon: evt.icon,
                    color:
                      evt.actionTagColor === "error"
                        ? "red"
                        : evt.actionTagColor === "success"
                        ? "green"
                        : "blue",
                    content: (
                      <div className="pb-3 text-xs">
                        <div className="flex flex-wrap items-center gap-1.5 sm:gap-2 mb-1">
                          {/* Thời gian */}
                          <span className="font-mono font-bold text-text bg-surface-muted px-2 py-0.5 rounded border border-border/60">
                            {evt.timeDisplay}
                          </span>
                          <span className="text-text-muted">•</span>

                          {/* Phiên bản tag */}
                          <Tag color="cyan" className="!font-bold !text-xs !m-0 !px-1.5 !py-0.5">
                            V{evt.version}
                          </Tag>
                          <span className="text-text-muted">•</span>

                          {/* Bộ phận */}
                          <Tag color={evt.deptTagColor} className="!font-semibold !text-xs !m-0">
                            {evt.department}
                          </Tag>
                          <span className="text-text-muted">•</span>

                          {/* Hành động */}
                          <Tag color={evt.actionTagColor} className="!font-bold !text-xs !m-0">
                            {evt.action}
                          </Tag>

                          {/* Người thực hiện nếu có */}
                          {evt.performer && (
                            <span className="text-text-muted text-[11px]">
                              ({evt.performer})
                            </span>
                          )}
                        </div>

                        {/* Chi tiết hành động / Lý do / Ghi chú */}
                        {evt.details && (
                          <div className="text-xs text-text-muted mt-1 leading-relaxed pl-1.5 border-l-2 border-border/80">
                            {evt.details}
                          </div>
                        )}
                      </div>
                    ),
                  }))}
                />
              </div>
            )}
          </div>
        </div>

        {/* Right Column: Tiến độ xác nhận sao kê & Thông tin kỳ */}
        <div className="space-y-4">
          {/* Biểu đồ phân bổ tiền giữa các bên */}
          <div className="bg-surface rounded-xl border border-border p-4 shadow-sm text-center">
            <div className="flex items-center justify-between mb-3 text-left">
              <div className="flex items-center gap-1.5 min-w-0">
                <PieChartOutlined className="text-primary text-sm flex-shrink-0" />
                <h3 className="text-sm font-bold text-text m-0 truncate">
                  {t("clearing.moneyDistributionByParties", {
                    fallback: "Phân bổ tiền giữa các bên",
                  })}
                </h3>
              </div>
              <Tag color="blue" className="!text-[11px] !m-0 !font-semibold">
                {operatorShares.length} {t("clearing.parties", { fallback: "bên" })}
              </Tag>
            </div>

            {/* Donut SVG Chart */}
            <div className="py-2 flex flex-col items-center justify-center">
              <div className="relative flex items-center justify-center">
                <svg viewBox="0 0 120 120" className="w-36 h-36 transform -rotate-90">
                  <circle
                    cx="60"
                    cy="60"
                    r={donutRadius}
                    fill="transparent"
                    stroke="#e5e7eb"
                    strokeWidth="14"
                  />
                  {operatorShares.map((item) => {
                    const strokeDasharray = `${(item.percent / 100) * donutCircumference} ${donutCircumference}`
                    const strokeDashoffset = -((item.offsetPercent / 100) * donutCircumference)
                    return (
                      <circle
                        key={item.orgCode}
                        cx="60"
                        cy="60"
                        r={donutRadius}
                        fill="transparent"
                        stroke={item.color}
                        strokeWidth="14"
                        strokeDasharray={strokeDasharray}
                        strokeDashoffset={strokeDashoffset}
                        className="transition-all duration-500 ease-out"
                      />
                    )
                  })}
                </svg>
                <div className="absolute inset-0 flex flex-col items-center justify-center pointer-events-none text-center px-2">
                  <span className="text-[10px] font-semibold text-text-muted uppercase tracking-wider">
                    {t("clearing.totalAllocated", { fallback: "Tổng phân bổ" })}
                  </span>
                  <span className="text-xs font-black text-text tracking-tight mt-0.5">
                    {formatMoneyVnd(totalNet)}
                  </span>
                </div>
              </div>

              {/* Operator Breakdown List */}
              <div className="w-full mt-4 space-y-2 text-left">
                {operatorShares.map((op) => (
                  <div
                    key={op.orgCode}
                    className="p-2 rounded-lg bg-surface-muted/50 border border-border/70 hover:border-border transition-colors"
                  >
                    <div className="flex items-center justify-between text-xs">
                      <div className="flex items-center gap-1.5 min-w-0">
                        <span
                          className="w-2.5 h-2.5 rounded-full flex-shrink-0"
                          style={{ backgroundColor: op.color }}
                        />
                        <span className="font-bold text-text truncate">{op.orgName}</span>
                      </div>
                      <div className="text-right flex-shrink-0 ml-2">
                        <span className="font-bold text-text">{formatMoneyVnd(op.netVnd)}</span>
                        <span className="text-text-muted text-[11px] ml-1 font-semibold">
                          ({op.percent.toFixed(1)}%)
                        </span>
                      </div>
                    </div>
                    <div className="w-full bg-border/40 h-1.5 rounded-full overflow-hidden mt-1.5">
                      <div
                        className="h-full rounded-full transition-all duration-500"
                        style={{ width: `${op.percent}%`, backgroundColor: op.color }}
                      />
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </div>

          {/* Thông tin kỳ */}
          <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
            <div className="flex items-center gap-2 mb-3">
              <FileTextOutlined className="text-emerald-600 text-sm" />
              <h3 className="text-sm font-bold text-text m-0">
                {t("clearing.runInfo", { fallback: "Thông tin kỳ" })}
              </h3>
            </div>
            <div className="space-y-2 text-xs">
              <div className="flex justify-between py-1 border-b border-border/50">
                <span className="text-text-muted">
                  {t("clearing.colRunNo", { fallback: "Mã kỳ" })}
                </span>
                <span className="font-semibold text-text">{run.runNo || "-"}</span>
              </div>
              <div className="flex justify-between py-1 border-b border-border/50">
                <span className="text-text-muted">
                  {t("clearing.colPeriod", { fallback: "Tháng đối soát" })}
                </span>
                <span className="font-semibold text-text">
                  {formatPeriodMonth(run.periodStart, run.runNo) || "-"}
                </span>
              </div>
              <div className="flex justify-between py-1 border-b border-border/50">
                <span className="text-text-muted">
                  {t("clearing.colRunType", { fallback: "Loại kỳ" })}
                </span>
                <span className="font-semibold text-text">
                  {run.hasSubsidy || (run.totalSubsidyVnd ?? 0) > 0
                    ? t("clearing.hasSubsidy", { fallback: "Có trợ giá (Q93)" })
                    : t("clearing.noSubsidy", { fallback: "Không trợ giá" })}
                </span>
              </div>
              <div className="flex justify-between py-1 border-b border-border/50">
                <span className="text-text-muted">
                  {t("clearing.periodStartEnd", { fallback: "Ngày bắt đầu – kết thúc" })}
                </span>
                <span className="font-semibold text-text">
                  {formatDate(run.periodStart)} – {formatDate(run.periodEnd)}
                </span>
              </div>
              <div className="flex justify-between py-1 border-b border-border/50">
                <span className="text-text-muted">
                  {t("clearing.createdBy", { fallback: "Người lập" })}
                </span>
                <span className="font-semibold text-text">
                  {formatStaffDisplayName(
                    run.calculatedByName,
                    run.calculatedBy,
                    user?.roles?.includes("CLEARING_OPERATOR")
                      ? user.fullName || user.email
                      : null
                  )}
                </span>
              </div>
              <div className="flex justify-between py-1 border-b border-border/50">
                <span className="text-text-muted">
                  {t("clearing.createdDate", { fallback: "Ngày tạo" })}
                </span>
                <span className="font-semibold text-text">{formatDateTime(run.createdAt)}</span>
              </div>
              <div className="flex justify-between py-1">
                <span className="text-text-muted">
                  {t("clearing.colLastUpdated", { fallback: "Cập nhật gần nhất" })}
                </span>
                <span className="font-semibold text-text">
                  {formatDateTime(run.updatedAt ?? run.calculatedAt ?? run.createdAt)}
                </span>
              </div>
            </div>

            {/* Current status banner */}
            <div className="mt-4 p-3 bg-blue-50 border border-blue-200 rounded-lg flex items-start gap-2">
              <InfoCircleOutlined className="text-blue-600 mt-0.5 text-xs flex-shrink-0" />
              <div className="text-xs text-blue-900 leading-snug">
                {run.status === "PENDING_APPROVAL" && "Kỳ đang chờ Trung tâm QL&ĐH thẩm định cấp 1."}
                {run.status === "LEVEL_1_APPROVED" &&
                  "Kỳ đang chờ duyệt cấp 2 (Sở Giao thông Vận tải và Sở Tài chính)"}
                {run.status === "APPROVED" && "Kỳ đã hoàn tất phê duyệt chính thức."}
                {run.status === "CALCULATED" &&
                  "Kỳ đã tính toán xong, đang chờ đối soát sao kê từ các đơn vị vận hành."}
                {run.status === "DRAFT" &&
                  "Kỳ đang ở bản nháp, vui lòng bấm Tính kỳ để tính toán số liệu."}
                {run.status === "REJECTED" &&
                  (run.notes ? `Kỳ bị từ chối: ${run.notes}` : "Kỳ đang bị từ chối.")}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}
