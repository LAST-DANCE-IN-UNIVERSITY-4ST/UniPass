"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Button, Card, Descriptions, Modal, Tabs, Typography } from "antd"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { AuthenticatedEvidenceImages } from "../../../components/review/AuthenticatedEvidenceImages"
import type { EvidenceImageItem } from "../../../components/review/EvidenceImageModal"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listMyEntitlements, myEntitlementEvidenceDownloadUrl } from "../../../services/entitlementService"
import { listMyIdentities, myIdentityPhotoDownloadUrl } from "../../../services/identityService"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import type { PassengerIdentityApplicationDto } from "../../../types/identity"

type Props = {
  /** Bump to reload both history tabs after submit / status change. */
  refreshKey?: number
}

/** User-facing date/time: `11/11/2026 09:32` (Asia/Ho_Chi_Minh). Date-only stays `11/11/2026`. */
function formatUserWhen(raw?: string | null): string {
  if (!raw) return "—"
  const value = raw.trim()
  if (!value) return "—"
  if (/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    const [y, m, d] = value.split("-")
    return `${d}/${m}/${y}`
  }
  const parsed = new Date(value)
  if (Number.isNaN(parsed.getTime())) return value
  return parsed.toLocaleString("vi-VN", {
    timeZone: "Asia/Ho_Chi_Minh",
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  })
}

export function PassengerVerifyHistory({ refreshKey = 0 }: Props) {
  const { t } = useTranslation()
  const [identityRows, setIdentityRows] = useState<PassengerIdentityApplicationDto[]>([])
  const [entitlementRows, setEntitlementRows] = useState<EntitlementApplicationDto[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [identityDetail, setIdentityDetail] = useState<PassengerIdentityApplicationDto | null>(null)
  const [entitlementDetail, setEntitlementDetail] = useState<EntitlementApplicationDto | null>(null)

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
  }, [refreshKey, t])

  const identityImages = useMemo<EvidenceImageItem[]>(() => {
    if (!identityDetail) return []
    const images: EvidenceImageItem[] = []
    if (identityDetail.hasPhotoFront) {
      images.push({
        url: myIdentityPhotoDownloadUrl(identityDetail.passengerIdentityId, "front"),
        label: t("identity.photoFront", { fallback: "Ảnh CCCD mặt trước" }),
      })
    }
    if (identityDetail.hasPhotoBack) {
      images.push({
        url: myIdentityPhotoDownloadUrl(identityDetail.passengerIdentityId, "back"),
        label: t("identity.photoBack", { fallback: "Ảnh CCCD mặt sau" }),
      })
    }
    return images
  }, [identityDetail, t])

  const entitlementImages = useMemo<EvidenceImageItem[]>(() => {
    if (!entitlementDetail) return []
    return (entitlementDetail.evidenceFiles ?? []).map((f, i) => ({
      url: myEntitlementEvidenceDownloadUrl(entitlementDetail.passengerEntitlementId, f.evidenceId),
      signed: true,
      label: `${t("entitlement.evidence", { fallback: "Minh chứng" })} ${i + 1} (${f.documentType})`,
    }))
  }, [entitlementDetail, t])

  if (!loading && !error && identityRows.length === 0 && entitlementRows.length === 0) {
    return null
  }

  return (
    <>
      <Card
        size="small"
        className="rounded-lg border-border bg-surface w-full"
        title={
          <span className="font-semibold text-text">
            {t("profile.verifyHistoryTitle", { fallback: "Lịch sử" })}
          </span>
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
              children: (
                <HistoryList
                  emptyText={t("profile.verifyHistoryEntitlementEmpty", {
                    fallback: "Chưa có hồ sơ miễn giảm.",
                  })}
                  rows={entitlementRows.map((row) => ({
                    key: row.passengerEntitlementId,
                    title: t(`entitlement.code.${row.entitlementCode}`, {
                      fallback: row.entitlementCode,
                    }),
                    status: row.approvalStatus,
                    rejectReason: row.rejectReason,
                    createdAt: row.validFrom,
                    onView: () => setEntitlementDetail(row),
                  }))}
                  viewLabel={t("profile.verifyHistoryViewDetail", { fallback: "Xem chi tiết" })}
                />
              ),
            },
          ]}
        />
      </Card>

      {identityDetail ? (
        <Modal
          open
          title={t("profile.verifyHistoryIdentityDetailTitle", {
            fallback: "Chi tiết hồ sơ danh tính",
          })}
          footer={null}
          onCancel={() => setIdentityDetail(null)}
          width={720}
          destroyOnHidden
        >
          <Descriptions
            column={1}
            bordered
            size="small"
            styles={{ label: { width: "11rem", fontWeight: 500 } }}
          >
            <Descriptions.Item label={t("identity.identityType", { fallback: "Loại giấy tờ" })}>
              {identityDetail.identityType}
            </Descriptions.Item>
            <Descriptions.Item label={t("identity.idNumber", { fallback: "Số CCCD" })}>
              ····{identityDetail.idNumberLast4}
            </Descriptions.Item>
            <Descriptions.Item label={t("identity.status", { fallback: "Trạng thái" })}>
              <ReviewStatusTag status={identityDetail.reviewStatus} />
            </Descriptions.Item>
            {identityDetail.createdAt ? (
              <Descriptions.Item label={t("identity.createdAt", { fallback: "Nộp lúc" })}>
                {formatUserWhen(identityDetail.createdAt)}
              </Descriptions.Item>
            ) : null}
            {identityDetail.verifiedAt ? (
              <Descriptions.Item label={t("identity.verifiedAt", { fallback: "Xác thực lúc" })}>
                {formatUserWhen(identityDetail.verifiedAt)}
              </Descriptions.Item>
            ) : null}
            {identityDetail.verifiedMethod ? (
              <Descriptions.Item label={t("identity.verifiedMethod", { fallback: "Phương thức" })}>
                {identityDetail.verifiedMethod}
              </Descriptions.Item>
            ) : null}
            {identityDetail.rejectReason ? (
              <Descriptions.Item label={t("identity.rejectReason", { fallback: "Lý do từ chối" })}>
                {identityDetail.rejectReason}
              </Descriptions.Item>
            ) : null}
            <Descriptions.Item label={t("identity.applicationId", { fallback: "Mã hồ sơ" })}>
              <Typography.Text copyable className="text-xs">
                {identityDetail.passengerIdentityId}
              </Typography.Text>
            </Descriptions.Item>
          </Descriptions>
          <AuthenticatedEvidenceImages images={identityImages} />
        </Modal>
      ) : null}

      {entitlementDetail ? (
        <Modal
          open
          title={t("profile.verifyHistoryEntitlementDetailTitle", {
            fallback: "Chi tiết hồ sơ miễn giảm",
          })}
          footer={null}
          onCancel={() => setEntitlementDetail(null)}
          width={720}
          destroyOnHidden
        >
          <Descriptions
            column={1}
            bordered
            size="small"
            styles={{ label: { width: "11rem", fontWeight: 500 } }}
          >
            <Descriptions.Item label={t("entitlement.type", { fallback: "Đối tượng" })}>
              {t(`entitlement.code.${entitlementDetail.entitlementCode}`, {
                fallback: entitlementDetail.entitlementCode,
              })}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.class", { fallback: "Nhóm" })}>
              {entitlementDetail.entitlementClass}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.issuer", { fallback: "Nơi cấp / trường" })}>
              {entitlementDetail.issuerName?.trim() || "—"}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.issuerReference", { fallback: "Mã / số giấy tờ" })}>
              {entitlementDetail.issuerReference?.trim() || "—"}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.documentExpiry", { fallback: "Hạn giấy tờ" })}>
              {entitlementDetail.documentExpiry?.trim() || "—"}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.validFrom", { fallback: "Hiệu lực từ" })}>
              {formatUserWhen(entitlementDetail.validFrom)}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.validTo", { fallback: "Hiệu lực đến" })}>
              {formatUserWhen(entitlementDetail.validTo)}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.status", { fallback: "Trạng thái" })}>
              <ReviewStatusTag status={entitlementDetail.approvalStatus} />
            </Descriptions.Item>
            {entitlementDetail.reviewedAt ? (
              <Descriptions.Item label={t("entitlement.reviewedAt", { fallback: "Duyệt lúc" })}>
                {formatUserWhen(entitlementDetail.reviewedAt)}
              </Descriptions.Item>
            ) : null}
            {entitlementDetail.rejectReason ? (
              <Descriptions.Item label={t("entitlement.rejectReason", { fallback: "Lý do từ chối" })}>
                {entitlementDetail.rejectReason}
              </Descriptions.Item>
            ) : null}
            <Descriptions.Item label={t("entitlement.applicationId", { fallback: "Mã hồ sơ" })}>
              <Typography.Text copyable className="text-xs">
                {entitlementDetail.passengerEntitlementId}
              </Typography.Text>
            </Descriptions.Item>
          </Descriptions>
          <AuthenticatedEvidenceImages images={entitlementImages} />
        </Modal>
      ) : null}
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
    <ul className="list-none space-y-2 p-0 text-sm text-text">
      {rows.map((row) => (
        <li
          key={row.key}
          className="flex flex-wrap items-center justify-between gap-2 rounded border border-border px-3 py-2"
        >
          <span className="inline-flex flex-wrap items-center gap-2">
            {row.title}
            <ReviewStatusTag status={row.status} />
            {row.rejectReason ? (
              <span className="text-text-muted">({row.rejectReason})</span>
            ) : null}
            {row.createdAt ? (
              <span className="text-xs text-text-muted">{formatUserWhen(row.createdAt)}</span>
            ) : null}
          </span>
          <Button size="small" onClick={row.onView}>
            {viewLabel}
          </Button>
        </li>
      ))}
    </ul>
  )
}
