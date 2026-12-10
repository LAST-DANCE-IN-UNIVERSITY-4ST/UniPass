"use client"

import React from "react"
import { Table } from "antd"
import type { TableColumnsType } from "antd"
import type { OperatorStatementSummary } from "../../../types/clearing"
import { formatMoneyVnd } from "../lib/clearingFormat"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export interface OrgRevenueTableProps {
  statements: OperatorStatementSummary[]
  // The Tổng cộng row; off on the statement screen, which shows one operator only (UNI-99-ui SPECS Q10)
  showTotalRow?: boolean
}

type RevenueField =
  | "singleRideRevenueVnd"
  | "dayPassRevenueVnd"
  | "weekPassRevenueVnd"
  | "monthPassRevenueVnd"
  | "freeRevenueVnd"
  | "totalRevenueVnd"

const REVENUE_FIELDS: readonly RevenueField[] = [
  "singleRideRevenueVnd",
  "dayPassRevenueVnd",
  "weekPassRevenueVnd",
  "monthPassRevenueVnd",
  "freeRevenueVnd",
  "totalRevenueVnd",
]

// Reads one revenue number the API returned; a statement without it counts as 0 (UNI-99-ui SPECS §1B).
const amountOf = (statement: OperatorStatementSummary, field: RevenueField): number =>
  statement[field] ?? 0

/**
 * Revenue of each operator split by ticket kind: single ride, day, week, month pass, free, and the total. Every number comes from
 * the API; this table only adds the column totals (UNI-99-ui SPECS §1B, Q4 to Q9).
 */
export function OrgRevenueTable({ statements, showTotalRow = true }: OrgRevenueTableProps) {
  const { t } = useTranslation()

  const columnTitles: Record<RevenueField, string> = {
    singleRideRevenueVnd: t("clearing.colRevenueSingleRide", { fallback: "Doanh thu vé lượt" }),
    dayPassRevenueVnd: t("clearing.colRevenueDayPass", { fallback: "Doanh thu vé ngày" }),
    weekPassRevenueVnd: t("clearing.colRevenueWeekPass", { fallback: "Doanh thu vé tuần" }),
    monthPassRevenueVnd: t("clearing.colRevenueMonthPass", { fallback: "Doanh thu vé tháng" }),
    freeRevenueVnd: t("clearing.colRevenueFree", { fallback: "Doanh thu vé miễn phí" }),
    totalRevenueVnd: t("clearing.colRevenueTotal", { fallback: "Tổng doanh thu" }),
  }

  const columns: TableColumnsType<OperatorStatementSummary> = [
    {
      title: t("clearing.colOperator", { fallback: "Đơn vị vận hành" }),
      key: "organization",
      render: (_, record) => (
        <div className="flex items-center gap-2">
          <div
            className={`w-6 h-6 rounded-full flex items-center justify-center text-xs font-bold ${
              record.organizationCode === "METRO"
                ? "bg-purple-100 text-purple-700"
                : "bg-amber-100 text-amber-700"
            }`}
          >
            {record.organizationCode.charAt(0)}
          </div>
          <span className="font-semibold text-text">
            {record.organizationName || record.organizationCode}
          </span>
        </div>
      ),
    },
    ...REVENUE_FIELDS.map((field) => ({
      title: columnTitles[field],
      key: field,
      align: "right" as const,
      render: (_: unknown, record: OperatorStatementSummary) => (
        <span className={field === "totalRevenueVnd" ? "font-bold text-primary" : "font-medium"}>
          {formatMoneyVnd(amountOf(record, field))}
        </span>
      ),
    })),
  ]

  const columnTotal = (field: RevenueField): number =>
    statements.reduce((acc, statement) => acc + amountOf(statement, field), 0)

  return (
    <Table<OperatorStatementSummary>
      columns={columns}
      dataSource={statements}
      rowKey={(record) => String(record.operatorStatementId)}
      pagination={false}
      size="small"
      scroll={{ x: 900 }}
      summary={
        showTotalRow
          ? () => (
              <Table.Summary fixed>
                <Table.Summary.Row className="bg-surface-muted/60 font-bold">
                  <Table.Summary.Cell index={0}>
                    {t("clearing.totalSummary", { fallback: "Tổng cộng" })}
                  </Table.Summary.Cell>
                  {REVENUE_FIELDS.map((field, index) => (
                    <Table.Summary.Cell
                      key={field}
                      index={index + 1}
                      align="right"
                      className={field === "totalRevenueVnd" ? "text-primary" : undefined}
                    >
                      {formatMoneyVnd(columnTotal(field))}
                    </Table.Summary.Cell>
                  ))}
                </Table.Summary.Row>
              </Table.Summary>
            )
          : undefined
      }
    />
  )
}
