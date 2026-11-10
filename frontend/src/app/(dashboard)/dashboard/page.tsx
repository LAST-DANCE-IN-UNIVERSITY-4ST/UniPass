"use client"

import React, { useMemo, useState } from "react"
import { Tabs, Tag } from "antd"
import type { TabsProps } from "antd"
import {
  BarChartOutlined,
  HomeOutlined,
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

export default function DashboardPage() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const roleBadge = roleCopy(t, user?.roles)
  const displayName = user?.fullName || user?.email || t("dashboard.roleStaff", { fallback: "Cán bộ hệ thống" })
  const [activeTab, setActiveTab] = useState("stats")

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
    ],
    [t],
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
