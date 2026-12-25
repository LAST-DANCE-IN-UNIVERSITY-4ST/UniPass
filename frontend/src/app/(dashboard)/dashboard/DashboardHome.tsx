"use client"

import Link from "next/link"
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
import { getNavItemsForUser } from "../../../components/layout/navConfig"
import { SettlementTaskCardList } from "../../../features/clearing/components/SettlementTaskCardList"
import { StaffDashboardScreen } from "../../../features/dashboard/components/StaffDashboardScreen"
import { visibleStatsPages } from "../../../features/dashboard/lib/statsPageAccess"
import { roleLabel } from "../../../features/profile/lib/accessLabel"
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
  if (roles.includes("OPERATOR_MANAGER")) {
    return {
      name: roleLabel(t, "OPERATOR_MANAGER"),
      desc: t("dashboard.roleManagerDesc", { fallback: "Theo dõi thống kê và xử lý cảnh báo gian lận của đơn vị" }),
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
  if (user?.userType !== "STAFF") return null
  const navItems = getNavItemsForUser(user)
  if (!navItems.some((item) => item.key === "dashboard")) return null
  const roleBadge = roleCopy(t, user.roles)
  const displayName = user.fullName || user.email || t("dashboard.roleStaff", { fallback: "Cán bộ hệ thống" })
  const operatorTasks = navItems.filter((item) => item.key === "gate" || item.key === "fraud-review")
  const hasSettlementTasks = user.permissions?.some((permission) =>
    ["STATEMENT:CONFIRM", "SETTLEMENT:RUN", "SETTLEMENT:APPROVE"].includes(permission)
  )

  const tabItems: TabsProps["items"] = []
  if (visibleStatsPages(user.roles, user.permissions).length) {
    tabItems.push({
      key: "stats",
      label: (
        <span className="inline-flex items-center gap-1.5">
          <BarChartOutlined />
          {t("dashboard.tabStats", { fallback: "Thống kê" })}
        </span>
      ),
      children: (
        <div className="pt-2">
          <StaffDashboardScreen />
        </div>
      ),
    })
  }
  tabItems.push({
    key: "tasks",
    label: (
      <span className="inline-flex items-center gap-1.5">
        <UnorderedListOutlined />
        {t("dashboard.tabTasks", { fallback: "Công việc" })}
      </span>
    ),
    children: (
      <div className="space-y-4 pt-2">
        {operatorTasks.length > 0 && (
          <div className={operatorTasks.length > 1 ? "grid gap-3 sm:grid-cols-2" : undefined}>
            {operatorTasks.map(({ key, href, icon: Icon, labelKey, fallbackLabel }) => (
              <Link
                key={key}
                href={href}
                className="flex items-center gap-3 rounded-xl border border-border bg-surface p-4 font-semibold text-text shadow-sm hover:border-primary hover:text-primary"
              >
                <span aria-hidden className="text-xl text-primary"><Icon /></span>
                {t(labelKey, { fallback: fallbackLabel })}
              </Link>
            ))}
          </div>
        )}
        {(hasSettlementTasks || operatorTasks.length === 0) && (
          <SettlementTaskCardList tasks={hasSettlementTasks ? undefined : []} />
        )}
      </div>
    ),
  })

  return (
    <div className="w-full space-y-5">
      <PageHero
        icon={HomeOutlined}
        title={t("dashboard.greeting", { name: displayName, fallback: "Xin chào, {{name}}" })}
        subtitle={`${roleBadge.desc}. ${t("dashboard.welcome", { fallback: "Trung tâm điều hành và phân bổ doanh thu vé liên thông xe buýt – metro Hà Nội." })}`}
        badge={<Tag className="!m-0 !border-none !bg-surface/20 !text-text-inverse">{roleBadge.name}</Tag>}
      />

      <Tabs
        key={user.userAccountId}
        items={tabItems}
        className="dashboard-tabs [&_.ant-tabs-nav]:mb-0 [&_.ant-tabs-tab]:px-3"
        size="middle"
      />
    </div>
  )
}
