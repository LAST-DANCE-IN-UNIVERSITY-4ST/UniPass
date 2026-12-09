"use client"

import { useMemo, useState } from "react"
import { Button, Pagination, Tag } from "antd"
import { EyeOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { entitlementDisplayName } from "../../entitlement/lib/entitlementDisplayName"
import { sortEntitlementHistory } from "../lib/entitlementHistoryDates"

const STATUS_TONE: Record<string, string> = { APPROVED: "success", PENDING: "processing", REJECTED: "error" }

type Props = {
  rows: EntitlementApplicationDto[]
  onViewDetail: (row: EntitlementApplicationDto) => void
}

/** One line per application: subject, status, eye icon for full detail in the modal. */
export function ProfileEntitlementHistoryTable({ rows, onViewDetail }: Props) {
  const { t } = useTranslation()
  const [page, setPage] = useState(1)
  const pageSize = 15

  const statusLabel = (status: string) =>
    status === "APPROVED"
      ? t("profile.benefits.approved", { fallback: "Đã duyệt" })
      : status === "PENDING"
        ? t("profile.benefits.pending", { fallback: "Chờ duyệt" })
        : status === "REJECTED"
          ? t("profile.benefits.rejected", { fallback: "Bị từ chối" })
          : status

  const data = useMemo(() => sortEntitlementHistory(rows), [rows])
  const pageData = useMemo(
    () => data.slice((page - 1) * pageSize, page * pageSize),
    [data, page, pageSize],
  )

  const viewLabel = t("profile.benefits.viewDetail", { fallback: "Xem chi tiết hồ sơ" })

  return (
    <div>
      <ul className="m-0 list-none divide-y divide-border p-0" role="list">
        {pageData.map((row) => (
          <li key={row.passengerEntitlementId} className="flex items-start gap-2 py-3 first:pt-0">
            <span className="min-w-0 flex-1 text-sm font-medium text-text">
              <span className="block truncate">{entitlementDisplayName(row.entitlementCode, t)}</span>
              {row.approvalStatus === "REJECTED" && row.rejectReason ? (
                <span className="mt-1 block whitespace-normal text-xs font-normal text-danger">
                  {t("entitlement.rejectReason", { fallback: "Lý do từ chối" })}: {row.rejectReason}
                </span>
              ) : null}
            </span>
            <Tag color={STATUS_TONE[row.approvalStatus] ?? "default"} className="!m-0 shrink-0 text-xs font-semibold">
              {statusLabel(row.approvalStatus)}
            </Tag>
            <Button
              type="text"
              size="large"
              icon={<EyeOutlined className="text-base" />}
              aria-label={viewLabel}
              title={viewLabel}
              className="!h-10 !w-10 shrink-0 !text-primary"
              onClick={() => onViewDetail(row)}
            />
          </li>
        ))}
      </ul>
      {data.length > pageSize ? (
        <Pagination
          className="mt-3 flex justify-center"
          size="small"
          simple
          current={page}
          pageSize={pageSize}
          total={data.length}
          onChange={(next) => setPage(next)}
        />
      ) : null}
    </div>
  )
}