"use client"

import React, { useState, useMemo } from "react"
import { Button, Dropdown, Tabs, App } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import type { MenuProps } from "antd"
import {
  CalendarOutlined,
  DownOutlined,
  CalculatorOutlined,
  ReloadOutlined,
  SendOutlined,
  AppstoreOutlined,
  FileTextOutlined,
  WarningOutlined,
  CheckCircleOutlined,
  HistoryOutlined,
  StopOutlined,
} from "@ant-design/icons"
import type { SettlementRunDetail, OperatorStatementSummary } from "../../../types/clearing"
import { formatPeriodMonth } from "../lib/clearingFormat"
import { RunStatusTag } from "./RunStatusTag"
import { PrintReportButton } from "./PrintReportButton"
import { loadStatementEvidence } from "../lib/loadStatementEvidence"
import { buildRunReportDoc } from "../lib/runReportDocs"
import { RunKpiCards } from "./RunKpiCards"
import { RunProgressSteps } from "./RunProgressSteps"
import { OverviewTab } from "./tab/OverviewTab"
import { StatementsTab } from "./tab/StatementsTab"
import { CalculationsTab } from "./tab/CalculationsTab"
import { DisputesTab } from "./tab/DisputesTab"
import { ApprovalsTab } from "./tab/ApprovalsTab"
import { VersionsTab } from "./tab/VersionsTab"
import {
  prepareAndCalculateSettlementRun,
  prepareAndRecalculateSettlementRun,
  submitSettlementRun,
  voidSettlementRun,
} from "../../../services/clearingService"
import { extractErrorMessage } from "../lib/clearingErrorMessage"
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
      await prepareAndCalculateSettlementRun(run.settlementRunId)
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
          await prepareAndRecalculateSettlementRun(run.settlementRunId)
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

  // Asks first, then voids the run; the server decides if it is allowed (UNI-88 B1, B3, Q5).
  const handleVoid = () => {
    modal.confirm({
      title: t("clearing.voidRunConfirmTitle", { fallback: "Hủy kỳ bù trừ này?" }),
      content: t("clearing.voidRunConfirmContent", {
        fallback:
          "Kỳ sẽ chuyển sang trạng thái Đã hủy và không thao tác tiếp được. Các phân bổ vé thời gian của kỳ được nhả ra để tạo lại kỳ cùng tháng. Sao kê, dòng kỳ và lượt duyệt vẫn được giữ lại để kiểm toán. Không hoàn tác được.",
      }),
      okText: t("clearing.voidRunOk", { fallback: "Hủy kỳ" }),
      cancelText: t("clearing.voidRunKeep", { fallback: "Giữ lại" }),
      okButtonProps: { danger: true },
      onOk: async () => {
        try {
          setActionLoading(true)
          await voidSettlementRun(run.settlementRunId)
          message.success(t("clearing.voidRunSuccess", { fallback: "Đã hủy kỳ bù trừ" }))
          onReload()
        } catch (err) {
          message.error(extractErrorMessage(err, t("clearing.voidRunFailed", { fallback: "Hủy kỳ thất bại" })))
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

  // The server tells whether the caller may void this run now (switch on, SETTLEMENT:VOID held, run not VOID).
  if (run.voidable) {
    actionMenuItems.push({
      key: "void",
      icon: <StopOutlined />,
      danger: true,
      label: t("clearing.voidRun", { fallback: "Hủy kỳ" }),
      onClick: handleVoid,
    })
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
    <div className="w-full min-w-0 space-y-4">
      <PageHero
        icon={CalendarOutlined}
        breadcrumbTitle={t("clearing.runDetailCrumb", { fallback: "Chi tiết kỳ bù trừ" })}
        title={t("clearing.runMonthTitle", {
          period: formatPeriodMonth(run.periodStart, run.runNo) || "—",
          fallback: "Kỳ bù trừ tháng {{period}}",
        })}
        subtitle={t("clearing.runDetailMeta", {
          version: run.runVersion ?? 1,
          kind:
            run.hasSubsidy || (run.totalSubsidyVnd ?? 0) > 0
              ? t("clearing.withSubsidy", { fallback: "Có trợ giá" })
              : t("clearing.withoutSubsidy", { fallback: "Không trợ giá" }),
          runNo: run.runNo ?? "—",
          fallback: "Phiên bản V{{version}} · {{kind}} · Mã kỳ {{runNo}}",
        })}
        badge={<RunStatusTag status={run.status} disputedCount={disputedCount} />}
        actions={
          <div className="flex items-center gap-2.5">
          <PrintReportButton
            label={t("report.printStatements", { fallback: "In báo cáo sao kê" })}
            fileName={`Bao_cao_ky_${run.runNo}_V${run.runVersion}`}
            buildDefinition={async (meta, tr) =>
              buildRunReportDoc({ run, evidenceByStatement: await loadStatementEvidence(run.statements ?? []), meta }, tr)
            }
          />

          {(isOperator || run.voidable) && actionMenuItems.length > 0 && (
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
        }
      />

      {/* 5 Thẻ KPI tổng quan (Ẩn đối với kế toán nhà vận hành theo Spec §3) */}
      {!isAccountant && <RunKpiCards run={run} />}

      {/* Tiến trình 6 bước */}
      <RunProgressSteps run={run} approvals={run.approvals} />

      {/* 6 Tabs */}
      <div className="min-w-0 max-w-full rounded-xl border border-border bg-surface p-4 shadow-sm">
        <Tabs
          activeKey={activeTab}
          onChange={(k) => setActiveTab(k)}
          items={tabItems}
          className="min-w-0 [&_.ant-tabs-nav]:mb-4 [&_.ant-tabs-content-holder]:min-w-0 [&_.ant-tabs-tabpane]:min-w-0 [&_.ant-tabs-tab-active_.ant-tabs-tab-btn]:!text-primary"
        />
      </div>
    </div>
  )
}

