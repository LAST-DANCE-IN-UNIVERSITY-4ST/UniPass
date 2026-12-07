"use client"

import Link from "next/link"
import { Alert, Button, Descriptions } from "antd"
import { CheckCircleFilled, QrcodeOutlined } from "@ant-design/icons"
import { useEffect, useMemo, useState } from "react"
import { EvidenceImageFrame } from "../../../components/review/EvidenceImageFrame"
import { useEvidenceImageSources, type EvidenceImageItem } from "../../../components/review/useEvidenceImageSources"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listMyIdentities, myIdentityPhotoDownloadUrl } from "../../../services/identityService"
import { myEntitlementEvidenceDownloadUrl } from "../../../services/entitlementService"
import type { PassengerIdentityApplicationDto } from "../../../types/identity"
import type { EntitlementApplicationDto, EntitlementEvidenceDto } from "../../../types/entitlement"
import { entitlementDisplayName } from "../../entitlement/lib/entitlementDisplayName"
import { PurchaseStepShell } from "../../tickets/components/PurchaseStepShell"
import { AutoElderlyConcessionPanel } from "../../profile/components/AutoElderlyConcessionPanel"

type Props = {
  applications: EntitlementApplicationDto[]
  onRegisterAnother?: () => void
}

function isAutoElderly(row: EntitlementApplicationDto): boolean {
  return row.entitlementCode === "FREE_ELDERLY" && row.approvalStatus === "APPROVED" && row.sourceChannel === "AUTO_DOB"
}

function latestApplication(rows: EntitlementApplicationDto[]): EntitlementApplicationDto | null {
  return rows.find((row) => row.approvalStatus === "PENDING") ?? rows[0] ?? null
}

function proofLabel(file: EntitlementEvidenceDto, t: (key: string, options?: { fallback: string }) => string): string {
  if (file.documentType === "FACE_PHOTO") {
    return t("entitlement.proofFace", { fallback: "Ảnh khuôn mặt" })
  }
  if (file.documentType.endsWith("_EXTRA")) {
    return t("entitlement.proofBack", { fallback: "Mặt sau giấy tờ" })
  }
  return t("entitlement.proofFront", { fallback: "Mặt trước giấy tờ" })
}

function FiledProof({ images }: { images: EvidenceImageItem[] }) {
  const { sources, handleImageLoad, handleImageError } = useEvidenceImageSources(images, images.length > 0)
  if (images.length === 0) return null
  return (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
      {sources.map((img) => (
        <EvidenceImageFrame
          key={img.key}
          source={img}
          alt={img.label ?? ""}
          imageClassName="h-40 w-full object-contain"
          onLoad={handleImageLoad}
          onError={handleImageError}
        />
      ))}
    </div>
  )
}

export function EntitlementRegistrationDone({ applications, onRegisterAnother }: Props) {
  const { t } = useTranslation()
  const [identity, setIdentity] = useState<PassengerIdentityApplicationDto | null>(null)
  const autoElderly = applications.some(isAutoElderly)
  const latest = useMemo(() => latestApplication(applications), [applications])
  const typeLabel = latest ? entitlementDisplayName(latest.entitlementCode, t) : null

  useEffect(() => {
    let cancelled = false
    void listMyIdentities()
      .then((rows) => {
        if (!cancelled) setIdentity(rows.find((row) => row.hasPhotoFront || row.hasPhotoBack) ?? null)
      })
      .catch(() => {
        if (!cancelled) setIdentity(null)
      })
    return () => {
      cancelled = true
    }
  }, [])

  const approvedFree = applications.find((row) => row.entitlementClass === "FREE" && row.approvalStatus === "APPROVED")
  const approvedPriority = applications.find((row) => row.entitlementClass === "PRIORITY" && row.approvalStatus === "APPROVED")
  const pendingFree = applications.find((row) => row.entitlementClass === "FREE" && row.approvalStatus === "PENDING")
  let title = t("home.freeFlow.confirmTitle", { fallback: "Đã ghi nhận hồ sơ" })
  let statusMessage = t("home.freeFlow.confirmPending", {
    fallback: "Hồ sơ đang chờ duyệt.",
  })
  if (autoElderly || approvedFree) {
    title = t("home.freeFlow.confirmFreeTitle", { fallback: "Bạn được miễn vé" })
    statusMessage = t("home.freeFlow.confirmFree", {
      fallback: "Mở mã QR để lên xe. Không cần mua vé.",
    })
  } else if (pendingFree && approvedPriority) {
    title = t("entitlement.upgrade.pendingTitle", { fallback: "Đã nhận hồ sơ miễn vé" })
    statusMessage = t("entitlement.upgrade.pendingKeep", {
      fallback: "Vé tháng giảm giá vẫn dùng được trong lúc chờ duyệt miễn vé.",
    })
  } else if (approvedPriority) {
    title = t("entitlement.upgrade.priorityTitle", { fallback: "Đã duyệt giảm giá vé tháng" })
    statusMessage = t("entitlement.upgrade.currentHint", {
      fallback: "Vé tháng đang giảm giá vẫn dùng được. Có thể nộp thêm hồ sơ miễn vé.",
    })
  }

  const proofImages = useMemo<EvidenceImageItem[]>(() => {
    const items: EvidenceImageItem[] = []
    if (identity?.hasPhotoFront) {
      items.push({
        url: myIdentityPhotoDownloadUrl(identity.passengerIdentityId, "front"),
        label: t("entitlement.proofCccdFront", { fallback: "Căn cước mặt trước" }),
      })
    }
    if (identity?.hasPhotoBack) {
      items.push({
        url: myIdentityPhotoDownloadUrl(identity.passengerIdentityId, "back"),
        label: t("entitlement.proofCccdBack", { fallback: "Căn cước mặt sau" }),
      })
    }
    for (const file of latest?.evidenceFiles ?? []) {
      items.push({
        url: myEntitlementEvidenceDownloadUrl(latest!.passengerEntitlementId, file.evidenceId),
        signed: true,
        label: proofLabel(file, t),
      })
    }
    return items
  }, [identity, latest, t])

  return (
    <div className="flex flex-col gap-4">
      {autoElderly ? <AutoElderlyConcessionPanel onRequestOtherBenefit={onRegisterAnother} /> : null}
      <PurchaseStepShell
        icon={CheckCircleFilled}
        title={title}
        subtitle={statusMessage}
        footer={
          <>
            {autoElderly || approvedFree || pendingFree ? (
              <Link href="/tickets">
                <Button type="primary" size="large" icon={<QrcodeOutlined />} className="h-12 rounded-full font-semibold">
                  {t("ticket.purchase.freeOpenQr", { fallback: "Mở mã QR đi xe" })}
                </Button>
              </Link>
            ) : null}
            {onRegisterAnother && !autoElderly && !approvedFree && !pendingFree ? (
              <Button type="primary" size="large" className="h-12 rounded-full font-semibold" onClick={onRegisterAnother}>
                {t("entitlement.upgrade.action", { fallback: "Nộp hồ sơ miễn vé" })}
              </Button>
            ) : null}
          </>
        }
      >
        {latest ? (
          <Descriptions bordered size="small" column={1} className="rounded-xl">
            <Descriptions.Item label={t("entitlement.type", { fallback: "Đối tượng" })}>{typeLabel}</Descriptions.Item>
            <Descriptions.Item label={t("home.freeFlow.proofUploaded", { fallback: "Minh chứng đã tải" })}>
              {proofImages.length > 0 ? (
                <FiledProof images={proofImages} />
              ) : (
                t("home.freeFlow.proofOnFile", { fallback: "Căn cước và ảnh khuôn mặt đã nộp. Nhân viên xem trực tiếp trên hồ sơ." })
              )}
            </Descriptions.Item>
            <Descriptions.Item label={t("entitlement.status", { fallback: "Trạng thái" })}>
              {latest.approvalStatus === "APPROVED"
                ? t("profile.benefits.approved", { fallback: "Đã duyệt" })
                : t("profile.benefits.pending", { fallback: "Chờ duyệt" })}
            </Descriptions.Item>
          </Descriptions>
        ) : (
          <Alert
            type="info"
            showIcon
            message={t("home.freeFlow.noApplicationYet", {
              fallback: "Chưa có hồ sơ. Quay lại bước minh chứng nếu bạn cần nộp giấy tờ.",
            })}
          />
        )}
      </PurchaseStepShell>
    </div>
  )
}