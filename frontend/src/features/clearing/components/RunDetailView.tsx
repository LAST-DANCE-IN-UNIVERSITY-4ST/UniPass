"use client"

import React, { useState, useMemo } from "react"
import Link from "next/link"
import { Button, Dropdown, Tabs, App } from "antd"
import type { MenuProps } from "antd"
import {
  CalendarOutlined,
  DownOutlined,
  DownloadOutlined,
  CalculatorOutlined,
  ReloadOutlined,
  SendOutlined,
  AppstoreOutlined,
  FileTextOutlined,
  WarningOutlined,
  CheckCircleOutlined,
  HistoryOutlined,
} from "@ant-design/icons"
import type { SettlementRunDetail, OperatorStatementSummary } from "../../../types/clearing"
import { formatPeriodMonth } from "../lib/clearingFormat"
import { RunStatusTag } from "./RunStatusTag"
import { RunKpiCards } from "./RunKpiCards"
import { RunProgressSteps } from "./RunProgressSteps"
import { OverviewTab } from "./tab/OverviewTab"
import { StatementsTab } from "./tab/StatementsTab"
import { CalculationsTab } from "./tab/CalculationsTab"
import { DisputesTab } from "./tab/DisputesTab"
import { ApprovalsTab } from "./tab/ApprovalsTab"
import { VersionsTab } from "./tab/VersionsTab"
import {
  calculateSettlementRun,
  recalculateSettlementRun,
  submitSettlementRun,
} from "../../../services/clearingService"
import { extractErrorMessage } from "../lib/clearingErrorMessage"
import { exportToCsv } from "../lib/exportCsv"
import { useAuthStore } from "../../../stores/authStore"
import { useTranslation } from "../../../lib/i18n/i18nContext"

interface RunDetailViewProps {
  run: SettlementRunDetail
  onReload: () => void
}

export function RunDetailView({ run, onReload }: RunDetailViewProps) {
  const { t } = useTranslation()
  const { message, modal } = App.useApp()
  const [activeTab, setActiveTab] = useState("overview")
  const [actionLoading, setActionLoading] = useState(false)
  const user = useAuthStore((s) => s.user)
  const isOperator = Boolean(
    user?.permissions?.includes("SETTLEMENT:RUN") || user?.roles?.includes("CLEARING_OPERATOR")
  )
  const isAccountant = Boolean(
    user?.roles?.includes("OPERATOR_ACCOUNTANT") && !user?.roles?.includes("CLEARING_OPERATOR")
  )

  const statements: OperatorStatementSummary[] = useMemo(() => {
    const list = run.statements ?? []
    if (run.runVersion) {
      const v = list.filter((s) => !s.runVersion || s.runVersion === run.runVersion)
      if (v.length > 0) return v
    }
    return list
  }, [run.statements, run.runVersion])
  const isStatementConfirmed = (s: (typeof statements)[number]) => {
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
  const disputedCount = run.disputedStatementsCount ?? statements.filter((s) => s.status === "DISPUTED").length
  const calculatedConfirmed = statements.filter(isStatementConfirmed).length
  const confirmedCount =
    run.confirmedStatementsCount !== undefined && run.confirmedStatementsCount > calculatedConfirmed
      ? run.confirmedStatementsCount
      : calculatedConfirmed
  const totalCount = run.totalStatementsCount && run.totalStatementsCount > 0 ? run.totalStatementsCount : statements.length
  const allStatementsConfirmed = totalCount > 0 && confirmedCount === totalCount

  // Action handlers
  const handleCalculate = async () => {
    try {
      setActionLoading(true)
      await calculateSettlementRun(run.settlementRunId)
      message.success("Tính toán kỳ đối soát thành công")
      onReload()
    } catch (err) {
      message.error(extractErrorMessage(err, "Tính kỳ thất bại"))
    } finally {
      setActionLoading(false)
    }
  }

  const handleRecalculate = () => {
    modal.confirm({
      title: "Xác nhận tính lại kỳ bù trừ?",
      content:
        "Thao tác này sẽ tạo phiên bản mới (V" +
        (run.runVersion + 1) +
        "), các sao kê cũ sẽ chuyển sang trạng thái Đã thay thế và yêu cầu đơn vị vận hành đối soát lại.",
      okText: "Tính lại ngay",
      cancelText: "Hủy",
      okButtonProps: { className: "!bg-primary hover:!bg-primary-dark" },
      onOk: async () => {
        try {
          setActionLoading(true)
          await recalculateSettlementRun(run.settlementRunId)
          message.success("Tính lại kỳ đối soát thành công. Đã tạo phiên bản V" + (run.runVersion + 1))
          onReload()
        } catch (err) {
          message.error(extractErrorMessage(err, "Tính lại kỳ thất bại"))
        } finally {
          setActionLoading(false)
        }
      },
    })
  }

  const handleSubmit = async () => {
    if (!allStatementsConfirmed) {
      message.warning(`Còn ${totalCount - confirmedCount} bảng kê chưa được xác nhận`)
      return
    }

    modal.confirm({
      title: "Trình duyệt kỳ đối soát?",
      content: "Chuyển kỳ sang trạng thái Chờ duyệt (PENDING_APPROVAL) để Trung tâm QL&ĐH thẩm định cấp 1.",
      okText: "Trình duyệt",
      cancelText: "Hủy",
      okButtonProps: { className: "!bg-primary hover:!bg-primary-dark" },
      onOk: async () => {
        try {
          setActionLoading(true)
          await submitSettlementRun(run.settlementRunId)
          message.success("Trình duyệt kỳ đối soát thành công")
          onReload()
        } catch (err) {
          message.error(extractErrorMessage(err, "Trình duyệt thất bại"))
        } finally {
          setActionLoading(false)
        }
      },
    })
  }

  // Dropdown action items for clearing operator
  const actionMenuItems: MenuProps["items"] = []

  if (isOperator) {
    if (run.status === "DRAFT") {
      actionMenuItems.push({
        key: "calculate",
        icon: <CalculatorOutlined />,
        label: t("clearing.calculate", { fallback: "Tính kỳ" }),
        onClick: handleCalculate,
      })
    }

    if (run.status === "REJECTED" || (run.status === "CALCULATED" && disputedCount > 0)) {
      actionMenuItems.push({
        key: "recalculate",
        icon: <ReloadOutlined />,
        label: `${t("clearing.recalculate", { fallback: "Tính lại kỳ" })} (V${run.runVersion + 1})`,
        onClick: handleRecalculate,
      })
    } else if (run.status === "CALCULATED") {
      actionMenuItems.push({
        key: "recalculate-disabled",
        icon: <ReloadOutlined />,
        label: `${t("clearing.recalculate", { fallback: "Tính lại kỳ" })} (Chỉ khi có khiếu nại)`,
        disabled: true,
      })
    }

    if (run.status === "CALCULATED") {
      actionMenuItems.push({
        key: "submit",
        icon: <SendOutlined />,
        label: allStatementsConfirmed
          ? t("clearing.submit", { fallback: "Trình duyệt" })
          : `${t("clearing.submit", { fallback: "Trình duyệt" })} (Còn ${totalCount - confirmedCount} sao kê)`,
        disabled: !allStatementsConfirmed,
        onClick: handleSubmit,
      })
    }
  }

  const handleExportReport = () => {
    const headers = ["Mục", "Giá trị"]
    const rows = [
      ["Mã kỳ", run.runNo],
      ["Kỳ đối soát", formatPeriodMonth(run.periodStart)],
      ["Phiên bản", `V${run.runVersion}`],
      ["Trạng thái", run.status],
      ["Tổng doanh thu", run.totalGrossRevenueVnd ?? 0],
      ["Tổng phân bổ", run.totalNetPayableVnd ?? run.totalGrossRevenueVnd ?? 0],
      ["Tổng trợ giá", run.totalSubsidyVnd ?? 0],
      ["Khấu trừ / chênh lệch", run.totalDeductionVnd ?? 0],
    ]
    exportToCsv(`Bao_cao_ky_${run.runNo}_V${run.runVersion}`, headers, rows)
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
          <span>
            {t("clearing.tabStatements", { fallback: "Sao kê" })} ({statements.length})
          </span>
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
          <span>{t("clearing.tabCalculations", { fallback: "Tính toán" })}</span>
        </span>
      ),
      children: (
        <CalculationsTab
          lines={run.lines}
          statements={statements}
          runId={run.settlementRunId}
        />
      ),
    },
    {
      key: "disputes",
      label: (
        <span className="flex items-center gap-1.5 font-bold">
          <WarningOutlined />
          <span>
            {t("clearing.tabDisputes", { fallback: "Tranh chấp" })} ({disputedCount})
          </span>
        </span>
      ),
      children: <DisputesTab statements={statements} />,
    },
    {
      key: "approvals",
      label: (
        <span className="flex items-center gap-1.5 font-bold">
          <CheckCircleOutlined />
          <span> {t("clearing.tabApprovals", { fallback: "Phê duyệt" })} ({run.approvals?.length ?? 0})</span>
        </span>
      ),
      children: <ApprovalsTab approvals={run.approvals} />,
    },
    {
      key: "versions",
      label: (
        <span className="flex items-center gap-1.5 font-bold">
          <HistoryOutlined />
          <span>{t("clearing.tabVersions", { fallback: "Lịch sử phiên bản" })}</span>
        </span>
      ),
      children: <VersionsTab runId={run.settlementRunId} currentVersion={run.runVersion} />,
    },
  ]

  return (
    <div className="w-full space-y-4">
      {/* Breadcrumb & Top bar */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-text-muted mb-1 flex items-center gap-1.5">
            <Link href="/settlement" className="text-text-muted hover:text-primary">
              Chốt kỳ bù trừ
            </Link>
            <span>&gt;</span>
            <span className="text-text font-bold">Chi tiết kỳ bù trừ</span>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-emerald-50 text-primary border border-emerald-200 flex items-center justify-center flex-shrink-0">
              <CalendarOutlined className="text-xl" />
            </div>
            <div>
              <div className="flex items-center gap-2.5">
                <h1 className="text-xl sm:text-2xl font-black text-text m-0">
                  Kỳ bù trừ tháng {formatPeriodMonth(run.periodStart, run.runNo) || "—"}
                </h1>
                <RunStatusTag status={run.status} disputedCount={disputedCount} />
              </div>
              <div className="text-xs text-text-muted mt-1 font-medium">
                Phiên bản: <span className="font-bold text-text">V{run.runVersion ?? 1}</span> • Loại kỳ:{" "}
                <span className="font-bold text-text">
                  {run.hasSubsidy || (run.totalSubsidyVnd ?? 0) > 0 ? "Có trợ giá (Q93)" : "Không trợ giá"}
                </span>
                {run.runNo && (
                  <>
                    {" "}• Mã kỳ: <span className="font-bold text-text">{run.runNo}</span>
                  </>
                )}
              </div>
            </div>
          </div>
        </div>

        {/* Action buttons (Tải báo cáo & Thao tác) */}
        <div className="flex items-center gap-2.5">
          <Button
            icon={<DownloadOutlined />}
            onClick={handleExportReport}
            className="!border-border hover:!border-primary !font-semibold text-xs"
          >
            {t("clearing.downloadReport", { fallback: "Tải báo cáo" })}
          </Button>

          {isOperator && actionMenuItems.length > 0 && (
            <Dropdown
              menu={{ items: actionMenuItems }}
              trigger={["click"]}
              placement="bottomRight"
              disabled={actionLoading}
            >
              <Button
                type="primary"
                loading={actionLoading}
                className="!bg-primary hover:!bg-primary-dark !font-semibold inline-flex items-center gap-1"
              >
                <span>{t("clearing.actions", { fallback: "Thao tác" })}</span>
                <DownOutlined className="text-xs" />
              </Button>
            </Dropdown>
          )}
        </div>
      </div>

      {/* 5 Thẻ KPI tổng quan (Ẩn đối với kế toán nhà vận hành theo Spec §3) */}
      {!isAccountant && <RunKpiCards run={run} />}

      {/* Tiến trình 6 bước */}
      <RunProgressSteps run={run} approvals={run.approvals} />

      {/* 6 Tabs */}
      <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
        <Tabs
          activeKey={activeTab}
          onChange={(k) => setActiveTab(k)}
          items={tabItems}
          className="[&_.ant-tabs-nav]:mb-4 [&_.ant-tabs-tab-active_.ant-tabs-tab-btn]:!text-primary"
        />
      </div>
    </div>
  )
}

