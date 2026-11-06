"use client"

import React from "react"
import { Tag } from "antd"
import type { StatementRouteItem, SettlementLine } from "../../../types/clearing"
import { SettlementBreakdownTreeTable } from "../../clearing/components/SettlementBreakdownTreeTable"

interface StatementRouteBreakdownTableProps {
  routeItems?: StatementRouteItem[]
  orgCode?: string
  orgName?: string
  lines?: SettlementLine[]
  runId?: string
}

/**
 * Bảng Chi tiết sản lượng & doanh thu theo tuyến của màn Chi tiết sao kê.
 * Tái sử dụng SettlementBreakdownTreeTable dùng chung với tab Tính toán,
 * giới hạn phạm vi hiển thị chỉ các tuyến thuộc đơn vị vận hành này (scopedOrgCode).
 * Dữ liệu được gọi trực tiếp từ API backend qua prop lines.
 */
export function StatementRouteBreakdownTable({
  orgCode,
  orgName,
  lines = [],
}: StatementRouteBreakdownTableProps) {
  const isMetroOrg =
    (orgCode || "").toUpperCase().includes("METRO") ||
    (orgName && orgName.toLowerCase().includes("metro"))

  const titleNode = (
    <div className="flex items-center gap-2">
      <h3 className="text-base font-bold text-text m-0">
        Chi tiết sản lượng &amp; doanh thu theo tuyến
      </h3>
      <Tag color={isMetroOrg ? "purple" : "orange"} className="!text-xs !font-bold !m-0">
        {isMetroOrg ? "Tuyến Đường sắt Metro" : "Tuyến Xe buýt Transerco"}
      </Tag>
    </div>
  )

  const subtitleNode = (
    <span>
      Dữ liệu phân cấp Cha (Mã vé) • Con (Tuyến lùi vào trong) - Chỉ bao gồm các tuyến vận hành của{" "}
      <span className="font-semibold text-text">
        {orgName || (isMetroOrg ? "Hà Nội Metro" : "Transerco")}
      </span>
    </span>
  )

  return (
    <SettlementBreakdownTreeTable
      lines={lines}
      scopedOrgCode={orgCode}
      scopedOrgName={orgName}
      title={titleNode}
      subtitle={subtitleNode}
      showOperatorFilter={false}
      showRouteFilter={true}
      emptyDescription={`Đơn vị ${orgName || orgCode || ""} chưa có dữ liệu phân bổ tuyến trong kỳ thanh toán này.`}
    />
  )
}
