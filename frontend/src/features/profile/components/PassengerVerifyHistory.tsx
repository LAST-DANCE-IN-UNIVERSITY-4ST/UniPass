"use client"

import { useEffect, useState } from "react"
import Link from "next/link"
import { Alert, Button, Card, Modal, Space, Tabs, Typography } from "antd"
import { EyeOutlined, FileProtectOutlined } from "@ant-design/icons"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listMyEntitlements } from "../../../services/entitlementService"
import { listMyIdentities } from "../../../services/identityService"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import type { PassengerIdentityApplicationDto } from "../../../types/identity"
import { PurchaseFaceStep } from "../../tickets/components/PurchaseFaceStep"
import { ProfileEntitlementDetailModal } from "./ProfileEntitlementDetailModal"
import { ProfileEntitlementHistoryTable } from "./ProfileEntitlementHistoryTable"
import { ProfileIdentityDetailModal } from "./ProfileIdentityDetailModal"

type Props = {
  /** Bump to reload both history tabs after submit / status change. */
  refreshKey?: number
  /** On profile: always show the card even when both lists are empty. */
  alwaysShow?: boolean
  className?: string
}

export function PassengerVerifyHistory({ refreshKey = 0, alwaysShow = false, className }: Props) {
  const { t } = useTranslation()
  const [identityRows, setIdentityRows] = useState<PassengerIdentityApplicationDto[]>([])
  const [entitlementRows, setEntitlementRows] = useState<EntitlementApplicationDto[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [identityDetail, setIdentityDetail] = useState<PassengerIdentityApplicationDto | null>(null)
  const [entitlementDetail, setEntitlementDetail] = useState<EntitlementApplicationDto | null>(null)
  const [facePhotoFor, setFacePhotoFor] = useState<string | null>(null)
  const [entitlementReload, setEntitlementReload] = useState(0)

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      setLoading(true)
      setError(null)
      const [identityResult, entitlementResult] = await Promise.allSettled([
        listMyIdentities(),
        listMyEntitlements(),
      ])
      if (cancelled) return

      if (identityResult.status === "fulfilled") {
        setIdentityRows(identityResult.value)
      } else {
        setIdentityRows([])
      }
      if (entitlementResult.status === "fulfilled") {
        setEntitlementRows(entitlementResult.value)
      } else {
        setEntitlementRows([])
      }

      const failed = [identityResult, entitlementResult].find((r) => r.status === "rejected")
      if (failed && failed.status === "rejected") {
        const reason = failed.reason
        setError(
          reason instanceof ApiError
            ? reason.message
            : t("profile.verifyHistoryLoadError", {
                fallback: "Không tải được lịch sử hồ sơ.",
              }),
        )
      }
      setLoading(false)
    })()
    return () => {
      cancelled = true
    }
  }, [refreshKey, entitlementReload, t])

  if (!alwaysShow && !loading && !error && identityRows.length === 0 && entitlementRows.length === 0) {
    return null
  }

  return (
    <>
      <Card
        id="passenger-verify-history"
        className={`rounded-lg border-border bg-surface w-full [&_.ant-card-body]:px-4 [&_.ant-card-body]:py-4 sm:[&_.ant-card-body]:px-6 ${className ?? ""}`}
        title={
          <Space size={8}>
            <FileProtectOutlined className="text-base text-primary" />
            <span className="font-semibold text-text">
              {t("profile.documentsSectionTitle", {
                fallback: "Ảnh & minh chứng đã nộp",
              })}
            </span>
          </Space>
        }
        loading={loading}
      >
        {error ? <Alert type="error" showIcon message={error} className="mb-3" /> : null}
        <Tabs
          defaultActiveKey="identity"
          items={[
            {
              key: "identity",
              label: t("profile.verifyHistoryIdentityTab", { fallback: "Danh tính" }),
              children: (
                <HistoryList
                  emptyText={t("profile.verifyHistoryIdentityEmpty", {
                    fallback: "Chưa có hồ sơ danh tính.",
                  })}
                  rows={identityRows.map((row) => ({
                    key: String(row.passengerIdentityId),
                    title: `${row.identityType} ····${row.idNumberLast4}`,
                    status: row.reviewStatus,
                    rejectReason: row.rejectReason,
                    createdAt: row.createdAt,
                    onView: () => setIdentityDetail(row),
                  }))}
                  viewLabel={t("profile.verifyHistoryViewDetail", { fallback: "Xem chi tiết" })}
                />
              ),
            },
            {
              key: "entitlement",
              label: t("profile.verifyHistoryEntitlementTab", { fallback: "Miễn giảm / Ưu tiên" }),
              children:
                entitlementRows.length === 0 ? (
                  <div className="flex flex-col gap-3">
                    <Typography.Text type="secondary">
                      {t("profile.benefits.empty", {
                        fallback:
                          "Chưa có hồ sơ miễn giảm. Nộp hồ sơ khi mua vé trên trang chủ.",
                      })}
                    </Typography.Text>
                    <Link href="/home#buy">
                      <Button type="primary" size="small">
                        {t("profile.benefits.apply", { fallback: "Đăng ký trên Trang chủ" })}
                      </Button>
                    </Link>
                  </div>
                ) : (
                  <ProfileEntitlementHistoryTable rows={entitlementRows} onViewDetail={setEntitlementDetail} />
                ),
            },
          ]}
        />
      </Card>

      <ProfileIdentityDetailModal detail={identityDetail} onClose={() => setIdentityDetail(null)} />
      <ProfileEntitlementDetailModal
        detail={entitlementDetail}
        faceOnFile={entitlementRows.some(
          (row) =>
            row.approvalStatus !== "REJECTED" &&
            (row.evidenceFiles ?? []).some((file) => file.documentType === "FACE_PHOTO"),
        )}
        onClose={() => setEntitlementDetail(null)}
        onAddFace={setFacePhotoFor}
      />
      <Modal open={facePhotoFor !== null} footer={null} width={720} destroyOnHidden onCancel={() => setFacePhotoFor(null)}>
        {facePhotoFor ? (
          <PurchaseFaceStep
            passengerEntitlementId={facePhotoFor}
            onContinue={() => {
              setFacePhotoFor(null)
              setEntitlementReload((n) => n + 1)
            }}
          />
        ) : null}
      </Modal>
    </>
  )
}

type HistoryListRow = {
  key: string
  title: string
  status: string
  rejectReason?: string | null
  createdAt?: string | null
  onView: () => void
}

function HistoryList({
  rows,
  emptyText,
  viewLabel,
}: {
  rows: HistoryListRow[]
  emptyText: string
  viewLabel: string
}) {
  if (rows.length === 0) {
    return <Typography.Text type="secondary">{emptyText}</Typography.Text>
  }

  return (
    <ul className="m-0 list-none divide-y divide-border p-0" role="list">
      {rows.map((row) => (
        <li key={row.key} className="flex items-start gap-2 py-3 first:pt-0">
          <span className="min-w-0 flex-1 text-sm font-medium text-text">
            <span className="block truncate">{row.title}</span>
            {row.status === "REJECTED" && row.rejectReason ? (
              <span className="mt-1 block whitespace-normal text-xs font-normal text-danger">
                {row.rejectReason}
              </span>
            ) : null}
          </span>
          <ReviewStatusTag status={row.status} />
          <Button
            type="text"
            size="large"
            icon={<EyeOutlined className="text-base" />}
            aria-label={viewLabel}
            title={viewLabel}
            className="!h-10 !w-10 shrink-0 !text-primary"
            onClick={row.onView}
          />
        </li>
      ))}
    </ul>
  )
}