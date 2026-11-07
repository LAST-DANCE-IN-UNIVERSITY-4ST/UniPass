"use client"

import React from "react"
import Link from "next/link"
import { Tag } from "antd"
import {
  CalculatorOutlined,
  FileTextOutlined,
  CheckCircleOutlined,
  ArrowRightOutlined,
  HomeOutlined,
} from "@ant-design/icons"
import { useAuthStore } from "../../../stores/authStore"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { PageHero } from "../../../components/layout/PageHero"
import { SettlementTaskCardList } from "../../../features/clearing/components/SettlementTaskCardList"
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

  const isOperator = user?.roles?.includes("CLEARING_OPERATOR")
  const isApprover =
    user?.roles?.includes("CLEARING_APPROVER") ||
    user?.roles?.includes("REGULATOR_APPROVER") ||
    user?.roles?.includes("FINANCE_APPROVER")

  return (
    <div className="w-full space-y-5">
      <PageHero
        icon={HomeOutlined}
        title={t("dashboard.greeting", { name: displayName, fallback: "Xin chào, {{name}}" })}
        subtitle={`${roleBadge.desc}. ${t("dashboard.welcome", { fallback: "Trung tâm điều hành và phân bổ doanh thu vé liên thông xe buýt – metro Hà Nội." })}`}
        badge={<Tag className="!m-0 !border-none !bg-surface/20 !text-text-inverse">{roleBadge.name}</Tag>}
      />

      {/* Direct actionable settlement tasks (M1) */}
      <SettlementTaskCardList showTitle={true} compact={false} />

      {/* Quick Access Modules Navigation */}
      <div>
        <h3 className="text-sm font-bold text-text mb-3">Lối tắt nghiệp vụ theo vai trò</h3>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {isOperator && (
            <Link
              href="/settlement"
              className="group bg-surface rounded-xl border border-border p-4 shadow-sm hover:border-primary hover:shadow-md transition-all flex flex-col justify-between"
            >
              <div>
                <div className="flex items-center justify-between mb-2">
                  <div className="w-10 h-10 rounded-lg bg-emerald-50 text-emerald-600 flex items-center justify-center">
                    <CalculatorOutlined className="text-lg" />
                  </div>
                  <ArrowRightOutlined className="text-text-muted group-hover:text-primary transition-colors text-xs" />
                </div>
                <div className="font-bold text-text text-sm group-hover:text-primary transition-colors">
                  Chốt kỳ bù trừ
                </div>
                <div className="text-xs text-text-muted mt-1 leading-relaxed">
                  Lập kỳ bù trừ tháng, phân bổ doanh thu DTi và theo dõi tiến trình 6 bước chốt sổ.
                </div>
              </div>
              <div className="mt-3 pt-2 text-[11px] font-semibold text-primary">
                Truy cập màn hình kỳ bù trừ →
              </div>
            </Link>
          )}

          <Link
            href="/statements"
            className="group bg-surface rounded-xl border border-border p-4 shadow-sm hover:border-primary hover:shadow-md transition-all flex flex-col justify-between"
          >
            <div>
              <div className="flex items-center justify-between mb-2">
                <div className="w-10 h-10 rounded-lg bg-blue-50 text-blue-600 flex items-center justify-center">
                  <FileTextOutlined className="text-lg" />
                </div>
                <ArrowRightOutlined className="text-text-muted group-hover:text-primary transition-colors text-xs" />
              </div>
              <div className="font-bold text-text text-sm group-hover:text-primary transition-colors">
                Sao kê đơn vị vận hành
              </div>
              <div className="text-xs text-text-muted mt-1 leading-relaxed">
                Chi tiết sản lượng lượt lên, cự ly km theo tuyến và xác nhận hoặc gửi khiếu nại đối soát.
              </div>
            </div>
            <div className="mt-3 pt-2 text-[11px] font-semibold text-primary">
              Truy cập bảng kê sao kê →
            </div>
          </Link>

          {isApprover && (
            <Link
              href="/approvals"
              className="group bg-surface rounded-xl border border-border p-4 shadow-sm hover:border-primary hover:shadow-md transition-all flex flex-col justify-between"
            >
              <div>
                <div className="flex items-center justify-between mb-2">
                  <div className="w-10 h-10 rounded-lg bg-purple-50 text-purple-600 flex items-center justify-center">
                    <CheckCircleOutlined className="text-lg" />
                  </div>
                  <ArrowRightOutlined className="text-text-muted group-hover:text-primary transition-colors text-xs" />
                </div>
                <div className="font-bold text-text text-sm group-hover:text-primary transition-colors">
                  Duyệt bù trừ hai cấp
                </div>
                <div className="text-xs text-text-muted mt-1 leading-relaxed">
                  Thẩm định tính toàn vẹn SHA-256 hash và phê duyệt hoặc từ chối kỳ đối soát.
                </div>
              </div>
              <div className="mt-3 pt-2 text-[11px] font-semibold text-primary">
                Truy cập hồ sơ thẩm định →
              </div>
            </Link>
          )}
        </div>
      </div>
    </div>
  )
}
