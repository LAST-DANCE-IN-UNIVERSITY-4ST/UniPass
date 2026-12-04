"use client"

import { useMemo } from "react"
import Link from "next/link"
import { Button, Descriptions, Modal, Space, Typography } from "antd"
import { AuthenticatedEvidenceImages } from "../../../components/review/AuthenticatedEvidenceImages"
import type { EvidenceImageItem } from "../../../components/review/EvidenceImageModal"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { myEntitlementEvidenceDownloadUrl } from "../../../services/entitlementService"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { formatUserWhen } from "../lib/formatUserWhen"
import { entitlementSubmittedAt } from "../lib/entitlementHistoryDates"

type Props = {
  detail: EntitlementApplicationDto | null
  onClose: () => void
  onAddFace?: (passengerEntitlementId: string) => void
}

export function ProfileEntitlementDetailModal({ detail, onClose, onAddFace }: Props) {
  const { t } = useTranslation()

  const images = useMemo<EvidenceImageItem[]>(() => {
    if (!detail) return []
    return (detail.evidenceFiles ?? []).map((f, i) => ({
      url: myEntitlementEvidenceDownloadUrl(detail.passengerEntitlementId, f.evidenceId),
      signed: true,
      label: `${t("entitlement.evidence", { fallback: "Minh chứng" })} ${i + 1} (${f.documentType})`,
    }))
  }, [detail, t])

  const needsFace =
    detail?.approvalStatus === "PENDING" &&
    !(detail.evidenceFiles ?? []).some((f) => f.documentType === "FACE_PHOTO")

  return (
    <Modal
      open={detail !== null}
      title={t("profile.verifyHistoryEntitlementDetailTitle", {
        fallback: "Chi tiết hồ sơ miễn giảm",
      })}
      footer={
        detail ? (
          <Space wrap className="flex justify-end">
            {needsFace && onAddFace ? (
              <Button
                type="primary"
                onClick={() => {
                  onAddFace(detail.passengerEntitlementId)
                  onClose()
                }}
              >
                {t("profile.benefits.addFace", { fallback: "Bổ sung ảnh khuôn mặt" })}
              </Button>
            ) : null}
            {detail.approvalStatus === "REJECTED" ? (
              <Link href="/home#buy">
                <Button>{t("profile.benefits.resubmit", { fallback: "Nộp lại hồ sơ" })}</Button>
              </Link>
            ) : null}
            <Button onClick={onClose}>{t("common.close", { fallback: "Đóng" })}</Button>
          </Space>
        ) : null
      }
      onCancel={onClose}
      width={720}
      destroyOnHidden
    >
      {detail ? (
        <>
          <Descriptions column={1} bordered size="small" styles={{ label: { width: "11rem", fontWeight: 500 } }}>
            <Descriptions.Item label={t("entitlement.type", { fallback: "Đối tượng" })}>
              {t(`entitlement.code.${detail.entitlementCode}`, {
                fallback: detail.entitlementCode,
              })}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.class", { fallback: "Nhóm" })}>
              {detail.entitlementClass}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.issuer", { fallback: "Nơi cấp / trường" })}>
              {detail.issuerName?.trim() || "—"}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.issuerReference", { fallback: "Mã / số giấy tờ" })}>
              {detail.issuerReference?.trim() || "—"}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.documentExpiry", { fallback: "Hạn giấy tờ" })}>
              {detail.documentExpiry?.trim() || "—"}
            </Descriptions.Item>
            <Descriptions.Item label={t("profile.benefits.colSubmitted", { fallback: "Ngày nộp" })}>
              {formatUserWhen(entitlementSubmittedAt(detail))}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.validFrom", { fallback: "Hiệu lực từ" })}>
              {formatUserWhen(detail.validFrom)}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.validTo", { fallback: "Hiệu lực đến" })}>
              {formatUserWhen(detail.validTo)}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.status", { fallback: "Trạng thái" })}>
              <ReviewStatusTag status={detail.approvalStatus} />
            </Descriptions.Item>
            {detail.matchNote ? (
              <Descriptions.Item label={t("profile.entitlementMatchNote", { fallback: "Đối chiếu căn cước" })}>
                <span className="whitespace-pre-wrap text-sm">{detail.matchNote}</span>
              </Descriptions.Item>
            ) : null}
            {detail.reviewedAt ? (
              <Descriptions.Item label={t("entitlement.reviewedAt", { fallback: "Duyệt lúc" })}>
                {formatUserWhen(detail.reviewedAt)}
              </Descriptions.Item>
            ) : null}
            {detail.rejectReason ? (
              <Descriptions.Item label={t("entitlement.rejectReason", { fallback: "Lý do từ chối" })}>
                {detail.rejectReason}
              </Descriptions.Item>
            ) : null}
            <Descriptions.Item label={t("entitlement.applicationId", { fallback: "Mã hồ sơ" })}>
              <Typography.Text copyable className="text-xs">
                {detail.passengerEntitlementId}
              </Typography.Text>
            </Descriptions.Item>
          </Descriptions>
          <AuthenticatedEvidenceImages images={images} />
        </>
      ) : null}
    </Modal>
  )
}