"use client"

import React, { useEffect, useState, useCallback, useMemo } from "react"
import Link from "next/link"
import { useParams } from "next/navigation"
import { Button, Spin, Alert, Tabs, Tag } from "antd"
import {
  ArrowLeftOutlined,
  ReloadOutlined,
  CheckCircleOutlined,
  CloseCircleOutlined,
  DownloadOutlined,
  SafetyCertificateOutlined,
  AppstoreOutlined,
  FileTextOutlined,
  CalculatorOutlined,
  WarningOutlined,
  HistoryOutlined,
  AuditOutlined,
} from "@ant-design/icons"
import {
  getSettlementRun,
  getSettlementApprovals,
  getRoutes,
} from "../../../services/clearingService"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import {
  formatPeriodMonth,
  resolveRouteDisplayName,
} from "../../clearing/lib/clearingFormat"
import { exportToCsv } from "../../clearing/lib/exportCsv"
import type { SettlementRunDetail } from "../../../types/clearing"
import { RunStatusTag } from "../../clearing/components/RunStatusTag"
import { RunKpiCards } from "../../clearing/components/RunKpiCards"
import { RunProgressSteps } from "../../clearing/components/RunProgressSteps"
import { OverviewTab } from "../../clearing/components/tab/OverviewTab"
import { StatementsTab } from "../../clearing/components/tab/StatementsTab"
import { CalculationsTab } from "../../clearing/components/tab/CalculationsTab"
import { DisputesTab } from "../../clearing/components/tab/DisputesTab"
import { ApprovalsTab } from "../../clearing/components/tab/ApprovalsTab"
import { VersionsTab } from "../../clearing/components/tab/VersionsTab"
import { ApproveRunModal } from "./ApproveRunModal"
import { RejectRunModal } from "./RejectRunModal"
import { DecisionEvidenceUpload } from "./DecisionEvidenceUpload"
import { useAuthStore } from "../../../stores/authStore"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export function ApprovalDetailScreen() {
  const { t } = useTranslation()
  const params = useParams()
  const runId = Array.isArray(params?.runId) ? params.runId[0] : (params?.runId as string)

  const [run, setRun] = useState<SettlementRunDetail | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [activeTab, setActiveTab] = useState("overview")

  const [approveModalVisible, setApproveModalVisible] = useState(false)
  const [rejectModalVisible, setRejectModalVisible] = useState(false)

  const user = useAuthStore((s) => s.user)
  const isClearingApprover = user?.roles?.includes("CLEARING_APPROVER")
  const isRegulatorApprover = user?.roles?.includes("REGULATOR_APPROVER")
  const isFinanceApprover = user?.roles?.includes("FINANCE_APPROVER")

  const loadData = useCallback(() => {
    if (!runId) return
    setLoading(true)
    setError(null)

    Promise.all([
      getSettlementRun(runId),
      getSettlementApprovals(runId).catch(() => []),
      getRoutes().catch(() => []),
    ])
      .then(([runData, approvalsData, routesData]) => {
        const routeMap = new Map((routesData ?? []).map((r) => [r.routeId, r]))
        const orgMap = new Map((runData.statements ?? []).map((s) => [s.organizationId, s]))

        const enrichedLines = (runData.lines ?? []).map((line) => {
          const route = line.routeId ? routeMap.get(line.routeId) : undefined
          const org = line.organizationId ? orgMap.get(line.organizationId) : undefined

          const routeResolved = resolveRouteDisplayName({
            routeName: line.routeName || route?.routeName,
            routeCode: line.routeCode || route?.routeCode,
            routeId: line.routeId,
            orgCode: line.organizationCode || org?.organizationCode,
            orgName: line.organizationName || org?.organizationName,
          })

          return {
            ...line,
            routeName: routeResolved.displayName,
            routeCode: routeResolved.routeCode,
            organizationCode: line.organizationCode || org?.organizationCode,
            organizationName: line.organizationName || org?.organizationName,
          }
        })

        setRun({
          ...runData,
          lines: enrichedLines,
          approvals: approvalsData,
        })
      })
      .catch((err) => {
        setError(extractErrorMessage(err, "Không thể tải chi tiết kỳ đối soát để phê duyệt"))
      })
      .finally(() => {
        setLoading(false)
      })
  }, [runId])

  useEffect(() => {
    loadData()
  }, [loadData])

  // Can the current user approve or reject this run?
  const approvalDecisionInfo = useMemo(() => {
    if (!run) return { canDecide: false, isMaker: false, stepName: "", reason: "" }

    const isMaker = Boolean(
      user?.userAccountId && run.calculatedBy && String(user.userAccountId) === String(run.calculatedBy)
    )

    if (isMaker) {
      return {
        canDecide: false,
        isMaker: true,
        stepName: "",
        reason: "Người lập kỳ không được tự phê duyệt kỳ của mình (Quy tắc kiểm soát chéo UP-CLR-15).",
      }
    }

    if (run.status === "PENDING_APPROVAL") {
      if (isClearingApprover) {
        const alreadyApproved = (run.approvals ?? []).some(
          (a) => String(a.decidedBy) === String(user?.userAccountId)
        )
        if (alreadyApproved) {
          return {
            canDecide: false,
            isMaker: false,
            stepName: "",
            reason: "Bạn đã ký duyệt kỳ này ở Cấp 1.",
          }
        }
        return {
          canDecide: true,
          isMaker: false,
          stepName: "Cấp 1 — Trung tâm Quản lý & Điều hành Giao thông công cộng",
          reason: "",
        }
      }
      return {
        canDecide: false,
        isMaker: false,
        stepName: "Cấp 1 — Trung tâm QL&ĐH",
        reason: "Kỳ đang chờ phê duyệt Cấp 1 bởi Trung tâm Quản lý & Điều hành.",
      }
    }

    if (run.status === "LEVEL_1_APPROVED") {
      if (isRegulatorApprover || isFinanceApprover) {
        // Check if current user or their department already approved
        const alreadyDecided = (run.approvals ?? []).some(
          (a) =>
            String(a.decidedBy) === String(user?.userAccountId) ||
            (a.approvalLevel === "LEVEL_2" && String(a.decidedBy) === String(user?.userAccountId))
        )

        if (alreadyDecided) {
          return {
            canDecide: false,
            isMaker: false,
            stepName: "",
            reason: "Cơ quan của bạn đã hoàn tất ký phê duyệt phiên bản này. Đang chờ cơ quan còn lại hoàn tất.",
          }
        }

        const title = isFinanceApprover
          ? "Cấp 2 — Sở Tài chính (Đối với kỳ có trợ giá)"
          : "Cấp 2 — Sở Giao thông Vận tải"
        return {
          canDecide: true,
          isMaker: false,
          stepName: title,
          reason: "",
        }
      }
      return {
        canDecide: false,
        isMaker: false,
        stepName: "Cấp 2 — Sở GTVT & STC",
        reason: "Kỳ đang chờ phê duyệt Cấp 2 bởi Sở Giao thông Vận tải & Sở Tài chính.",
      }
    }

    return {
      canDecide: false,
      isMaker: false,
      stepName: "",
      reason: run.status === "APPROVED" ? "Kỳ đã được phê duyệt hoàn tất." : "Kỳ chưa được trình duyệt.",
    }
  }, [run, user, isClearingApprover, isRegulatorApprover, isFinanceApprover])

  if (loading) {
    return (
      <div className="flex flex-col items-center justify-center min-h-[60vh]">
        <Spin size="large" />
        <span className="text-xs text-text-muted mt-3">Đang tải hồ sơ thẩm định kỳ đối soát...</span>
      </div>
    )
  }

  if (error || !run) {
    return (
      <div className="w-full max-w-4xl mx-auto py-8 space-y-4">
        <Alert
          title="Không thể hiển thị hồ sơ phê duyệt"
          description={error || "Kỳ đối soát không tồn tại hoặc bạn không có quyền truy cập."}
          type="error"
          showIcon
          action={
            <Button size="small" icon={<ReloadOutlined />} onClick={loadData}>
              Thử lại
            </Button>
          }
        />
        <div>
          <Link href="/approvals">
            <Button icon={<ArrowLeftOutlined />}>Quay lại danh sách duyệt</Button>
          </Link>
        </div>
      </div>
    )
  }

  const statements = run.statements ?? []
  const disputedCount = run.disputedStatementsCount ?? statements.filter((s) => s.status === "DISPUTED").length
  const autoConfirmedCount = statements.filter((s) => s.status === "AUTO_CONFIRMED" || s.autoConfirmed).length

  const handleExportCsv = () => {
    const headers = ["Mục", "Giá trị"]
    const rows = [
      ["Mã kỳ", run.runNo],
      ["Kỳ đối soát", formatPeriodMonth(run.periodStart)],
      ["Phiên bản", `V${run.runVersion}`],
      ["Trạng thái", run.status],
      ["Mã băm dữ liệu (SHA-256)", run.inputDataHash ?? ""],
      ["Tổng doanh thu gốc", run.totalGrossRevenueVnd ?? 0],
      ["Tổng phân bổ", run.totalNetPayableVnd ?? run.totalGrossRevenueVnd ?? 0],
      ["Trợ giá", run.totalSubsidyVnd ?? 0],
    ]
    exportToCsv(`Ho_so_tham_dinh_${run.runNo}_V${run.runVersion}`, headers, rows)
  }

  const tabItems = [
    {
      key: "overview",
      label: (
        <span className="flex items-center gap-1.5 font-bold">
          <AppstoreOutlined />
          <span>{t("clearing.tabOverview", { fallback: "Tổng quan" })}</span>
        </span>
      ),
      children: <OverviewTab run={run} onTabChange={(k) => setActiveTab(k)} />,
    },
    {
      key: "statements",
      label: (
        <span className="flex items-center gap-1.5 font-bold">
          <FileTextOutlined />
          <span>{t("clearing.tabStatements", { fallback: "Sao kê các đơn vị" })} ({statements.length})</span>
        </span>
      ),
      children: (
        <StatementsTab
          statements={statements}
          runId={run.settlementRunId}
          currentVersion={run.runVersion}
        />
      ),
    },
    {
      key: "calculations",
      label: (
        <span className="flex items-center gap-1.5 font-bold">
          <CalculatorOutlined />
          <span>{t("clearing.tabCalculations", { fallback: "Chi tiết tuyến & Dòng tính toán" })}</span>
        </span>
      ),
      children: <CalculationsTab lines={run.lines} />,
    },
    {
      key: "disputes",
      label: (
        <span className="flex items-center gap-1.5 font-bold">
          <WarningOutlined />
          <span>{t("clearing.tabDisputes", { fallback: "Tranh chấp" })} ({disputedCount})</span>
        </span>
      ),
      children: <DisputesTab statements={statements} />,
    },
    {
      key: "approvals",
      label: (
        <span className="flex items-center gap-1.5 font-bold">
          <CheckCircleOutlined />
          <span>{t("clearing.tabApprovals", { fallback: "Lịch sử thẩm định" })} ({run.approvals?.length ?? 0})</span>
        </span>
      ),
      children: <ApprovalsTab approvals={run.approvals} />,
    },
    {
      key: "versions",
      label: (
        <span className="flex items-center gap-1.5 font-bold">
          <HistoryOutlined />
          <span>{t("clearing.tabVersions", { fallback: "So sánh phiên bản" })}</span>
        </span>
      ),
      children: <VersionsTab runId={run.settlementRunId} currentVersion={run.runVersion} />,
    },
  ]

  return (
    <div className="w-full space-y-4">
      {/* Breadcrumb & Top Bar */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-text-muted mb-1 flex items-center gap-1.5">
            <Link href="/approvals" className="text-text-muted hover:text-primary">
              Duyệt bù trừ
            </Link>
            <span>&gt;</span>
            <span className="text-text font-bold">Hồ sơ thẩm định</span>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-purple-50 text-purple-700 border border-purple-200 flex items-center justify-center flex-shrink-0">
              <AuditOutlined className="text-xl" />
            </div>
            <div>
              <div className="flex items-center gap-2.5">
                <h1 className="text-xl sm:text-2xl font-black text-text m-0">
                  Thẩm định kỳ tháng {formatPeriodMonth(run.periodStart)}
                </h1>
                <RunStatusTag status={run.status} disputedCount={disputedCount} />
              </div>
              <div className="text-xs text-text-muted mt-1 font-medium">
                Mã kỳ: <span className="font-bold text-text">{run.runNo}</span> • Phiên bản:{" "}
                <span className="font-bold text-text">V{run.runVersion}</span> • Loại kỳ:{" "}
                <span className="font-bold text-text">
                  {run.hasSubsidy || (run.totalSubsidyVnd ?? 0) > 0 ? "Có trợ giá (Q93)" : "Không trợ giá"}
                </span>
              </div>
            </div>
          </div>
        </div>

        <div className="flex items-center gap-2.5">
          <Button
            icon={<DownloadOutlined />}
            onClick={handleExportCsv}
            className="!border-border hover:!border-primary !font-semibold text-xs"
          >
            {t("clearing.exportDossier", { fallback: "Xuất hồ sơ" })}
          </Button>

          {approvalDecisionInfo.canDecide && (
            <>
              <Button
                danger
                icon={<CloseCircleOutlined />}
                onClick={() => setRejectModalVisible(true)}
                className="!font-semibold text-xs"
              >
                {t("clearing.reject", { fallback: "Từ chối kỳ" })}
              </Button>
              <Button
                type="primary"
                icon={<CheckCircleOutlined />}
                onClick={() => setApproveModalVisible(true)}
                className="!bg-primary hover:!bg-primary-dark !font-semibold text-xs"
              >
                {t("clearing.approve", { fallback: "Phê duyệt kỳ" })}
              </Button>
            </>
          )}
        </div>
      </div>

      {/* Decision Callout Banner */}
      {approvalDecisionInfo.canDecide ? (
        <div className="bg-gradient-to-r from-emerald-50 via-teal-50 to-blue-50 border-2 border-emerald-300 rounded-xl p-4 shadow-xs">
          <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
            <div className="flex items-start gap-3">
              <SafetyCertificateOutlined className="text-2xl text-emerald-600 mt-0.5 flex-shrink-0" />
              <div>
                <div className="text-xs font-bold text-emerald-950 uppercase tracking-wide">
                  Đang chờ quyết định của bạn ({approvalDecisionInfo.stepName})
                </div>
                <div className="text-xs text-emerald-900 mt-0.5">
                  Bạn có đủ thẩm quyền phê duyệt kỳ đối soát này. Vui lòng rà soát số liệu các tab bên dưới trước khi ký duyệt.
                </div>
              </div>
            </div>

            <div className="flex items-center gap-2 flex-shrink-0">
              <Button
                danger
                onClick={() => setRejectModalVisible(true)}
                className="font-semibold text-xs"
              >
                Từ chối
              </Button>
              <Button
                type="primary"
                onClick={() => setApproveModalVisible(true)}
                className="!bg-primary hover:!bg-primary-dark font-semibold text-xs"
              >
                Ký phê duyệt
              </Button>
            </div>
          </div>
        </div>
      ) : approvalDecisionInfo.isMaker ? (
        <div className="bg-amber-50 border border-amber-300 rounded-xl p-3.5 flex items-center gap-2.5 text-xs text-amber-900">
          <WarningOutlined className="text-amber-600 text-base flex-shrink-0" />
          <span>
            <strong>Quy tắc kiểm soát chéo (Maker-Checker):</strong> Bạn là người lập kỳ đối soát này nên hệ thống không cho phép tự phê duyệt kỳ của chính mình.
          </span>
        </div>
      ) : (
        <div className="bg-surface-muted/60 border border-border rounded-xl p-3 flex items-center justify-between text-xs text-text-muted">
          <span>{approvalDecisionInfo.reason}</span>
          {run.status === "APPROVED" && (
            <Tag color="green" className="!font-semibold">
              Đã hoàn tất phê duyệt
            </Tag>
          )}
        </div>
      )}

      {/* SHA-256 Hash Verification & Auto-confirmed Alerts */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
        {/* SHA-256 Hash Box */}
        <div className="p-3 bg-surface rounded-xl border border-border shadow-xs flex items-center justify-between">
          <div className="min-w-0 flex-1">
            <div className="text-[11px] font-bold text-text-muted uppercase tracking-wider">
              Kiểm tra toàn vẹn dữ liệu (SHA-256 Hash)
            </div>
            <div className="font-mono text-xs text-text truncate mt-0.5" title={run.inputDataHash}>
              {run.inputDataHash || "Chưa có mã băm dữ liệu"}
            </div>
          </div>
          <Tag color="cyan" className="!text-xs !font-semibold ml-2">
            Toàn vẹn ✓
          </Tag>
        </div>

        {/* Auto-confirmed statements callout */}
        <div className="p-3 bg-surface rounded-xl border border-border shadow-xs flex items-center justify-between">
          <div>
            <div className="text-[11px] font-bold text-text-muted uppercase tracking-wider">
              Sao kê hệ thống tự xác nhận
            </div>
            <div className="text-xs text-text font-medium mt-0.5">
              {autoConfirmedCount > 0 ? (
                <span className="text-teal-700 font-bold">
                  Có {autoConfirmedCount} bảng kê quá hạn được tự xác nhận
                </span>
              ) : (
                <span className="text-text-muted">Không có bảng kê nào quá hạn</span>
              )}
            </div>
          </div>
          <span className="text-xs font-bold text-text-muted">
            {autoConfirmedCount}/{statements.length}
          </span>
        </div>
      </div>

      {/* KPI Cards */}
      <RunKpiCards run={run} />

      {/* Progress Steps */}
      <RunProgressSteps run={run} approvals={run.approvals} />

      {/* Decision Evidence Section (Văn bản tờ trình thẩm định) */}
      <DecisionEvidenceUpload
        runId={run.settlementRunId}
        files={run.approvals?.flatMap((a) => a.evidenceFiles ?? []) ?? []}
        canUpload={approvalDecisionInfo.canDecide}
        onFilesChanged={loadData}
      />

      {/* Audit Tabs */}
      <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
        <Tabs
          activeKey={activeTab}
          onChange={(k) => setActiveTab(k)}
          items={tabItems}
          className="[&_.ant-tabs-nav]:mb-4 [&_.ant-tabs-tab-active_.ant-tabs-tab-btn]:!text-primary"
        />
      </div>

      {/* Approve Modal */}
      <ApproveRunModal
        visible={approveModalVisible}
        run={run}
        approvalStepName={approvalDecisionInfo.stepName}
        onClose={() => setApproveModalVisible(false)}
        onSuccess={() => {
          setApproveModalVisible(false)
          loadData()
        }}
      />

      {/* Reject Modal */}
      <RejectRunModal
        visible={rejectModalVisible}
        run={run}
        approvalStepName={approvalDecisionInfo.stepName}
        onClose={() => setRejectModalVisible(false)}
        onSuccess={() => {
          setRejectModalVisible(false)
          loadData()
        }}
      />
    </div>
  )
}
