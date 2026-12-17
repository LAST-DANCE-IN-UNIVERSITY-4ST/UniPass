"use client"

import { useMemo } from "react"
import { Descriptions, Modal, Typography } from "antd"
import { AuthenticatedEvidenceImages } from "../../../components/review/AuthenticatedEvidenceImages"
import type { EvidenceImageItem } from "../../../components/review/EvidenceImageModal"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { myIdentityPhotoDownloadUrl } from "../../../services/identityService"
import type { PassengerIdentityApplicationDto } from "../../../types/identity"
import { formatUserWhen } from "../lib/formatUserWhen"

type Props = {
  detail: PassengerIdentityApplicationDto | null
  onClose: () => void
}

export function ProfileIdentityDetailModal({ detail, onClose }: Props) {
  const { t } = useTranslation()

  const images = useMemo<EvidenceImageItem[]>(() => {
    if (!detail) return []
    const items: EvidenceImageItem[] = []
    if (detail.hasPhotoFront) {
      items.push({
        url: myIdentityPhotoDownloadUrl(detail.passengerIdentityId, "front"),
        label: t("identity.photoFront", { fallback: "Ảnh CCCD mặt trước" }),
      })
    }
    if (detail.hasPhotoBack) {
      items.push({
        url: myIdentityPhotoDownloadUrl(detail.passengerIdentityId, "back"),
        label: t("identity.photoBack", { fallback: "Ảnh CCCD mặt sau" }),
      })
    }
    return items
  }, [detail, t])

  return (
    <Modal
      open={detail !== null}
      title={t("profile.verifyHistoryIdentityDetailTitle", {
        fallback: "Chi tiết hồ sơ danh tính",
      })}
      footer={null}
      onCancel={onClose}
      width={720}
      destroyOnHidden
    >
      {detail ? (
        <>
          <Descriptions column={1} bordered size="small" styles={{ label: { width: "11rem", fontWeight: 500 } }}>
            <Descriptions.Item label={t("identity.identityType", { fallback: "Loại giấy tờ" })}>
              {detail.identityType}
            </Descriptions.Item>
            <Descriptions.Item label={t("identity.idNumber", { fallback: "Số CCCD" })}>
              ····{detail.idNumberLast4}
            </Descriptions.Item>
            <Descriptions.Item label={t("identity.status", { fallback: "Trạng thái" })}>
              <ReviewStatusTag status={detail.reviewStatus} />
            </Descriptions.Item>
            {detail.createdAt ? (
              <Descriptions.Item label={t("identity.createdAt", { fallback: "Nộp lúc" })}>
                {formatUserWhen(detail.createdAt)}
              </Descriptions.Item>
            ) : null}
            {detail.verifiedAt ? (
              <Descriptions.Item label={t("identity.verifiedAt", { fallback: "Xác thực lúc" })}>
                {formatUserWhen(detail.verifiedAt)}
              </Descriptions.Item>
            ) : null}
            {detail.verifiedMethod ? (
              <Descriptions.Item label={t("identity.verifiedMethod", { fallback: "Phương thức" })}>
                {detail.verifiedMethod}
              </Descriptions.Item>
            ) : null}
            {detail.rejectReason ? (
              <Descriptions.Item label={t("identity.rejectReason", { fallback: "Lý do từ chối" })}>
                {detail.rejectReason}
              </Descriptions.Item>
            ) : null}
            <Descriptions.Item label={t("identity.applicationId", { fallback: "Mã hồ sơ" })}>
              <Typography.Text copyable className="text-xs">
                {detail.passengerIdentityId}
              </Typography.Text>
            </Descriptions.Item>
          </Descriptions>
          <AuthenticatedEvidenceImages images={images} />
        </>
      ) : null}
    </Modal>
  )
}