"use client"

import React from "react"
import Link from "next/link"
import { Tag } from "antd"
import {
  CalculatorOutlined,
  FileTextOutlined,
  CheckCircleOutlined,
  ArrowRightOutlined,
} from "@ant-design/icons"
import { useAuthStore } from "../../../stores/authStore"
import { SettlementTaskCardList } from "../../../features/clearing/components/SettlementTaskCardList"

function getRoleDisplayBadge(roles: readonly string[] = []) {
  if (roles.includes("CLEARING_OPERATOR")) {
    return { name: "Người lập kỳ (Clearing Operator)", color: "emerald", desc: "Trung tâm Quản lý & Điều hành Giao thông công cộng" }
  }
  if (roles.includes("CLEARING_APPROVER")) {
    return { name: "Người duyệt Cấp 1 (Trung tâm QL&ĐH)", color: "blue", desc: "Thẩm định toàn diện số liệu bù trừ phân bổ" }
  }
  if (roles.includes("REGULATOR_APPROVER")) {
    return { name: "Người duyệt Cấp 2 — Sở GTVT", color: "purple", desc: "Cơ quan quản lý nhà nước chuyên ngành" }
  }
  if (roles.includes("FINANCE_APPROVER")) {
    return { name: "Người duyệt Cấp 2 — Sở Tài chính", color: "cyan", desc: "Thẩm định trợ giá và kinh phí ngân sách" }
  }
  if (roles.includes("OPERATOR_ACCOUNTANT")) {
    return { name: "Kế toán nhà vận hành", color: "amber", desc: "Đối soát lượt lên, cự ly và xác nhận sao kê doanh thu" }
  }
  if (roles.includes("OPERATOR_STAFF")) {
    return { name: "Nhân viên vận hành cổng", color: "geekblue", desc: "Soát vé và giám sát quẹt thẻ tại cổng ga/xe" }
  }
  return { name: roles[0] || "Cán bộ hệ thống", color: "default", desc: "Hệ thống bù trừ vé liên thông UniPass" }
}

export default function DashboardPage() {
  const user = useAuthStore((s) => s.user)
  const roleBadge = getRoleDisplayBadge(user?.roles)

  const isOperator = user?.roles?.includes("CLEARING_OPERATOR")
  const isApprover =
    user?.roles?.includes("CLEARING_APPROVER") ||
    user?.roles?.includes("REGULATOR_APPROVER") ||
    user?.roles?.includes("FINANCE_APPROVER")

  return (
    <div className="w-full space-y-5">
      {/* Hero Welcome Banner */}
      <div className="relative overflow-hidden rounded-2xl bg-gradient-to-r from-emerald-900 via-teal-800 to-cyan-900 text-white p-6 sm:p-7 shadow-md">
        <div className="relative z-10 max-w-2xl">
          <div className="flex items-center gap-2 mb-2">
            <span className="text-xs font-semibold text-emerald-200 uppercase tracking-wider">
              Hệ thống UniPass
            </span>
            <span className="text-emerald-400">•</span>
            <Tag color={roleBadge.color} className="!font-bold !text-xs !border-none !text-white bg-white/20">
              {roleBadge.name}
            </Tag>
          </div>

          <h1 className="text-2xl sm:text-3xl font-black text-white tracking-tight m-0">
            Xin chào, {user?.fullName || user?.email || "Cán bộ"}
          </h1>
          <p className="text-xs sm:text-sm text-emerald-100 mt-2 font-medium leading-relaxed m-0">
            {roleBadge.desc}. Chào mừng bạn đến với trung tâm điều hành và phân bổ doanh thu vé liên thông Bus – Metro Hà Nội.
          </p>
        </div>

        <div className="absolute right-0 bottom-0 top-0 w-1/3 bg-white/5 skew-x-12 pointer-events-none" />
      </div>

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
