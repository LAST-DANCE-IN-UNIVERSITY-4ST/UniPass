"use client"

import React, { useMemo, useState } from "react"
import Link from "next/link"
import { Tabs, Tag } from "antd"
import type { TabsProps } from "antd"
import {
  AppstoreOutlined,
  CalculatorOutlined,
  CheckCircleOutlined,
  FileTextOutlined,
  ArrowRightOutlined,
  HomeOutlined,
  BarChartOutlined,
  UnorderedListOutlined,
} from "@ant-design/icons"
import { useAuthStore } from "../../../stores/authStore"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { PageHero } from "../../../components/layout/PageHero"
import { SettlementTaskCardList } from "../../../features/clearing/components/SettlementTaskCardList"
import { StaffTapDashboardPanel } from "../../../features/dashboard/components/StaffTapDashboardPanel"
import type { Translate } from "../../../lib/i18n/i18nContext"

function roleCopy(t: Translate, roles: readonly string[] = []) {
  if (roles.includes("CLEARING_OPERATOR")) {
    return {
      name: t("dashboard.roleOperator", { fallback: "Người lập kỳ" }),
      desc: t("dashboard.roleOperatorDesc", { fallback: "Trung tâm Quản lý và Điều hành giao thông công cộng" }),
    }
  }
  if (roles.includes("CLEARING_APPROVER")) {
    return {
      name: t("dashboard.roleApprover", { fallback: "Người duyệt cấp 1 — Trung tâm QL&ĐH" }),
      desc: t("dashboard.roleApproverDesc", { fallback: "Thẩm định số liệu bù trừ phân bổ" }),
    }
  }
  if (roles.includes("REGULATOR_APPROVER")) {
    return {
      name: t("dashboard.roleRegulator", { fallback: "Người duyệt cấp 2 — Sở GTVT" }),
      desc: t("dashboard.roleRegulatorDesc", { fallback: "Cơ quan quản lý nhà nước chuyên ngành" }),
    }
  }
  if (roles.includes("FINANCE_APPROVER")) {
    return {
      name: t("dashboard.roleFinance", { fallback: "Người duyệt cấp 2 — Sở Tài chính" }),
      desc: t("dashboard.roleFinanceDesc", { fallback: "Thẩm định trợ giá và kinh phí ngân sách" }),
    }
  }
  if (roles.includes("OPERATOR_ACCOUNTANT")) {
    return {
      name: t("dashboard.roleAccountant", { fallback: "Kế toán nhà vận hành" }),
      desc: t("dashboard.roleAccountantDesc", { fallback: "Đối soát lượt lên, cự ly và xác nhận sao kê doanh thu" }),
    }
  }
  if (roles.includes("OPERATOR_STAFF")) {
    return {
      name: t("dashboard.roleGate", { fallback: "Nhân viên vận hành cổng" }),
      desc: t("dashboard.roleGateDesc", { fallback: "Soát vé và giám sát quẹt thẻ tại cổng" }),
    }
  }
  return {
    name: roles[0] || t("dashboard.roleStaff", { fallback: "Cán bộ hệ thống" }),
    desc: t("dashboard.roleStaffDesc", { fallback: "Hệ thống bù trừ vé liên thông UniPass" }),
  }
}

function RoleShortcutsPanel({
  t,
  isOperator,
  isApprover,
}: {
  t: Translate
  isOperator: boolean
  isApprover: boolean
}) {
  return (
    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
      {isOperator && (
        <Link
          href="/settlement"
          className="group flex flex-col justify-between rounded-xl border border-border bg-surface p-4 shadow-sm transition-all hover:border-primary hover:shadow-md"
        >
          <div>
            <div className="mb-2 flex items-center justify-between">
              <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-emerald-50 text-emerald-600">
                <CalculatorOutlined className="text-lg" />
              </div>
              <ArrowRightOutlined className="text-xs text-text-muted transition-colors group-hover:text-primary" />
            </div>
            <div className="text-sm font-bold text-text transition-colors group-hover:text-primary">
              {t("dashboard.shortcutSettlement", { fallback: "Chốt kỳ bù trừ" })}
            </div>
            <div className="mt-1 text-xs leading-relaxed text-text-muted">
              {t("dashboard.shortcutSettlementDesc", {
                fallback: "Lập kỳ bù trừ tháng, phân bổ doanh thu DTi và theo dõi tiến trình 6 bước chốt sổ.",
              })}
            </div>
          </div>
          <div className="mt-3 pt-2 text-[11px] font-semibold text-primary">
            {t("dashboard.shortcutSettlementCta", { fallback: "Truy cập màn hình kỳ bù trừ →" })}
          </div>
        </Link>
      )}

      <Link
        href="/statements"
        className="group flex flex-col justify-between rounded-xl border border-border bg-surface p-4 shadow-sm transition-all hover:border-primary hover:shadow-md"
      >
        <div>
          <div className="mb-2 flex items-center justify-between">
            <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-blue-50 text-blue-600">
              <FileTextOutlined className="text-lg" />
            </div>
            <ArrowRightOutlined className="text-xs text-text-muted transition-colors group-hover:text-primary" />
          </div>
          <div className="text-sm font-bold text-text transition-colors group-hover:text-primary">
            {t("dashboard.shortcutStatements", { fallback: "Sao kê đơn vị vận hành" })}
          </div>
          <div className="mt-1 text-xs leading-relaxed text-text-muted">
            {t("dashboard.shortcutStatementsDesc", {
              fallback: "Chi tiết sản lượng lượt lên, cự ly km theo tuyến và xác nhận hoặc gửi khiếu nại đối soát.",
            })}
          </div>
        </div>
        <div className="mt-3 pt-2 text-[11px] font-semibold text-primary">
          {t("dashboard.shortcutStatementsCta", { fallback: "Truy cập bảng kê sao kê →" })}
        </div>
      </Link>

      {isApprover && (
        <Link
          href="/approvals"
          className="group flex flex-col justify-between rounded-xl border border-border bg-surface p-4 shadow-sm transition-all hover:border-primary hover:shadow-md"
        >
          <div>
            <div className="mb-2 flex items-center justify-between">
              <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-purple-50 text-purple-600">
                <CheckCircleOutlined className="text-lg" />
              </div>
              <ArrowRightOutlined className="text-xs text-text-muted transition-colors group-hover:text-primary" />
            </div>
            <div className="text-sm font-bold text-text transition-colors group-hover:text-primary">
              {t("dashboard.shortcutApprovals", { fallback: "Duyệt bù trừ hai cấp" })}
            </div>
            <div className="mt-1 text-xs leading-relaxed text-text-muted">
              {t("dashboard.shortcutApprovalsDesc", {
                fallback: "Thẩm định tính toàn vẹn SHA-256 hash và phê duyệt hoặc từ chối kỳ đối soát.",
              })}
            </div>
          </div>
          <div className="mt-3 pt-2 text-[11px] font-semibold text-primary">
            {t("dashboard.shortcutApprovalsCta", { fallback: "Truy cập hồ sơ thẩm định →" })}
          </div>
        </Link>
      )}
    </div>
  )
}

export default function DashboardPage() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const roleBadge = roleCopy(t, user?.roles)
  const displayName = user?.fullName || user?.email || t("dashboard.roleStaff", { fallback: "Cán bộ hệ thống" })
  const [activeTab, setActiveTab] = useState("stats")

  const isOperator = Boolean(user?.roles?.includes("CLEARING_OPERATOR"))
  const isApprover = Boolean(
    user?.roles?.includes("CLEARING_APPROVER") ||
      user?.roles?.includes("REGULATOR_APPROVER") ||
      user?.roles?.includes("FINANCE_APPROVER"),
  )

  const tabItems: TabsProps["items"] = useMemo(
    () => [
      {
        key: "stats",
        label: (
          <span className="inline-flex items-center gap-1.5">
            <BarChartOutlined />
            {t("dashboard.tabStats", { fallback: "Thống kê" })}
          </span>
        ),
        children: (
          <div className="pt-2">
            <StaffTapDashboardPanel />
          </div>
        ),
      },
      {
        key: "tasks",
        label: (
          <span className="inline-flex items-center gap-1.5">
            <UnorderedListOutlined />
            {t("dashboard.tabTasks", { fallback: "Công việc" })}
          </span>
        ),
        children: (
          <div className="pt-2">
            <SettlementTaskCardList showTitle={true} compact={false} />
          </div>
        ),
      },
      {
        key: "shortcuts",
        label: (
          <span className="inline-flex items-center gap-1.5">
            <AppstoreOutlined />
            {t("dashboard.tabShortcuts", { fallback: "Lối tắt" })}
          </span>
        ),
        children: (
          <div className="space-y-3 pt-2">
            <p className="m-0 text-xs text-text-muted">
              {t("dashboard.shortcutsHint", {
                fallback: "Các lối tắt nghiệp vụ phù hợp với vai trò đăng nhập hiện tại.",
              })}
            </p>
            <RoleShortcutsPanel t={t} isOperator={isOperator} isApprover={isApprover} />
          </div>
        ),
      },
    ],
    [t, isOperator, isApprover],
  )

  return (
    <div className="w-full space-y-5">
      <PageHero
        icon={HomeOutlined}
        title={t("dashboard.greeting", { name: displayName, fallback: "Xin chào, {{name}}" })}
        subtitle={`${roleBadge.desc}. ${t("dashboard.welcome", { fallback: "Trung tâm điều hành và phân bổ doanh thu vé liên thông xe buýt – metro Hà Nội." })}`}
        badge={<Tag className="!m-0 !border-none !bg-surface/20 !text-text-inverse">{roleBadge.name}</Tag>}
      />

      <Tabs
        activeKey={activeTab}
        onChange={setActiveTab}
        items={tabItems}
        className="dashboard-tabs [&_.ant-tabs-nav]:mb-0 [&_.ant-tabs-tab]:px-3"
        size="middle"
      />
    </div>
  )
}
