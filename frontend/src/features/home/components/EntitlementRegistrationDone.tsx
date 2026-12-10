"use client"

import Link from "next/link"
import { Alert, Button, Checkbox, Descriptions } from "antd"
import { CheckCircleFilled, EditOutlined, QrcodeOutlined } from "@ant-design/icons"
import { useEffect, useMemo, useState } from "react"
import { type EvidenceImageItem } from "../../../components/review/useEvidenceImageSources"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listMyIdentities, myIdentityPhotoDownloadUrl } from "../../../services/identityService"
import { myEntitlementEvidenceDownloadUrl } from "../../../services/entitlementService"
import type { PassengerIdentityApplicationDto } from "../../../types/identity"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { entitlementDisplayName } from "../../entitlement/lib/entitlementDisplayName"
import { DetailRows, FiledProof, InfoSection, StatusPill, proofLabel, type DetailRow } from "../../entitlement/components/FiledApplication"
import { PurchaseStepShell } from "../../tickets/components/PurchaseStepShell"
import { PendingReviewNotice } from "../../tickets/components/PendingReviewNotice"
import { AutoElderlyConcessionPanel } from "../../profile/components/AutoElderlyConcessionPanel"

type LocalProof = {
  label: string
  file: File
  group: "identity" | "proof" | "face"
}

type LocalImage = EvidenceImageItem & { group: LocalProof["group"] }

// Defaults live outside the component: a new [] or {} on every render would restart the preview effect forever.
const NO_PROOF: LocalProof[] = []
const NO_DETAILS: Partial<Record<LocalProof["group"], DetailRow[]>> = {}
const NO_KEPT: readonly LocalProof["group"][] = []

type Props = {
  applications: EntitlementApplicationDto[]
  onRegisterAnother?: () => void
  /** Photos and papers are still on this device. The button below is the only submit. */
  awaitingFile?: boolean
  filing?: boolean
  onFile?: () => void
  /** Still on the confirm screen: one step back, where the passenger can change what they entered. */
  onBack?: () => void
  onLeave?: () => void
  /** The pencil on a group of photos on the confirm screen: go back to the step that holds them. */
  onEdit?: (target: LocalProof["group"]) => void
  /** Parts that passed staff review and are kept from the rejected application: shown as kept, not edited (SPECS 4.18 Q129). */
  keptParts?: readonly LocalProof["group"][]
  /** The text fields entered on each step, shown above the photos so the passenger can check them before filing. */
  details?: Partial<Record<LocalProof["group"], DetailRow[]>>
  localProof?: LocalProof[]
  entitlementCode?: string
}

function isAutoElderly(row: EntitlementApplicationDto): boolean {
  return row.entitlementCode === "FREE_ELDERLY" && row.approvalStatus === "APPROVED" && row.sourceChannel === "AUTO_DOB"
}

function latestApplication(rows: EntitlementApplicationDto[]): EntitlementApplicationDto | null {
  return rows.find((row) => row.approvalStatus === "PENDING") ?? rows[0] ?? null
}

export function EntitlementRegistrationDone({
  applications,
  onRegisterAnother,
  awaitingFile = false,
  filing = false,
  onFile,
  onBack,
  onLeave,
  onEdit,
  details = NO_DETAILS,
  keptParts = NO_KEPT,
  localProof = NO_PROOF,
  entitlementCode,
}: Props) {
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

  const [localImages, setLocalImages] = useState<LocalImage[]>([])
  useEffect(() => {
    // Create the preview addresses in this effect. Creating them during render and revoking them in an effect
    // drops the address before the picture loads (React runs the effect twice in development).
    const images = localProof.map((item) => ({
      url: URL.createObjectURL(item.file),
      label: item.label,
      group: item.group,
    }))
    setLocalImages(images)
    return () => {
      for (const image of images) URL.revokeObjectURL(image.url)
    }
  }, [localProof])
  const filedImages = useMemo(() => {
    const identityImages: EvidenceImageItem[] = []
    const proof: EvidenceImageItem[] = []
    const face: EvidenceImageItem[] = []
    if (identity?.hasPhotoFront) {
      identityImages.push({
        url: myIdentityPhotoDownloadUrl(identity.passengerIdentityId, "front"),
        label: t("entitlement.proofCccdFront", { fallback: "Căn cước mặt trước" }),
      })
    }
    if (identity?.hasPhotoBack) {
      identityImages.push({
        url: myIdentityPhotoDownloadUrl(identity.passengerIdentityId, "back"),
        label: t("entitlement.proofCccdBack", { fallback: "Căn cước mặt sau" }),
      })
    }
    for (const file of latest?.evidenceFiles ?? []) {
      const item = {
        url: myEntitlementEvidenceDownloadUrl(latest!.passengerEntitlementId, file.evidenceId),
        signed: true,
        label: proofLabel(file, t),
      }
      if (file.documentType === "FACE_PHOTO") face.push(item)
      else proof.push(item)
    }
    return { identity: identityImages, proof, face }
  }, [identity, latest, t])
  const proofImages = useMemo<EvidenceImageItem[]>(
    () => [...filedImages.identity, ...filedImages.proof, ...filedImages.face],
    [filedImages],
  )

  const [submitTermsAccepted, setSubmitTermsAccepted] = useState(false)

  if (awaitingFile) {
    const chosenType = entitlementCode ? entitlementDisplayName(entitlementCode, t) : null
    const groups = [
      { key: "identity", title: t("home.freeFlow.groupIdentity", { fallback: "Căn cước" }) },
      { key: "proof", title: t("home.freeFlow.groupProof", { fallback: "Minh chứng" }) },
      { key: "face", title: t("home.freeFlow.groupFace", { fallback: "Ảnh khuôn mặt" }) },
    ] as const
    return (
      <PurchaseStepShell
        icon={CheckCircleFilled}
        title={t("home.freeFlow.confirmTitle", { fallback: "Xác nhận hồ sơ" })}
        footer={
          <>
            {onBack ? (
              <Button type="default" size="large" disabled={filing} className="h-12 rounded-full font-semibold" onClick={onBack}>
                {t("common.back", { fallback: "Quay lại" })}
              </Button>
            ) : null}
            <Button
              type="primary"
              size="large"
              loading={filing}
              disabled={!submitTermsAccepted}
              className="h-12 rounded-full font-semibold"
              onClick={onFile}
            >
              {t("home.freeFlow.submitApplication", { fallback: "Nộp hồ sơ" })}
            </Button>
          </>
        }
      >
        {chosenType ? (
          <p className="m-0 inline-flex w-fit rounded-full bg-primary-soft px-3.5 py-1 text-sm font-semibold text-primary">{chosenType}</p>
        ) : null}
        {groups.map((group) => {
          if (keptParts.includes(group.key)) {
            return (
              <InfoSection
                key={group.key}
                title={group.title}
                right={
                  <span className="inline-flex shrink-0 rounded-full bg-success-soft px-2.5 py-0.5 text-xs font-semibold text-success">
                    {t("home.freeFlow.partKept", { fallback: "Đã đạt" })}
                  </span>
                }
              />
            )
          }
          const items = localImages.filter((image) => image.group === group.key)
          const rows = details[group.key] ?? []
          const onServer = group.key === "identity" && items.length === 0 && identity !== null
          if (items.length === 0 && rows.every((row) => !row.value) && !onServer) return null
          const edit = onEdit ? (
            <Button
              type="text"
              size="small"
              icon={<EditOutlined />}
              disabled={filing}
              aria-label={`${t("common.edit", { fallback: "Sửa" })} ${group.title}`}
              onClick={() => onEdit(group.key)}
            />
          ) : null
          return (
            <InfoSection key={group.key} title={group.title} right={edit}>
              <DetailRows rows={rows} />
              {onServer && identity ? (
                <>
                  <div className="mb-2 flex items-center justify-between gap-2 text-sm">
                    <span className="font-medium text-text">{`•••• ${identity.idNumberLast4}`}</span>
                    <StatusPill status={identity.reviewStatus} />
                  </div>
                  <FiledProof images={filedImages.identity} />
                </>
              ) : null}
              <div className="flex gap-2 overflow-x-auto">
                {items.map((img) => (
                  // Local file preview. The evidence loader is for files already stored on the server.
                  // eslint-disable-next-line @next/next/no-img-element
                  <img key={img.url} src={img.url} alt={img.label ?? ""} className="h-24 w-auto shrink-0 rounded-lg border border-border object-contain" />
                ))}
              </div>
            </InfoSection>
          )
        })}
        <div className="rounded-xl border border-border bg-surface-muted p-3">
          <Checkbox
            checked={submitTermsAccepted}
            disabled={filing}
            onChange={(event) => setSubmitTermsAccepted(event.target.checked)}
          >
            <span className="text-sm text-text">
              {t("entitlement.submitTermsConsent", {
                fallback:
                  "Tôi đã đọc và đồng ý: Sau khi nộp, bạn không tự hủy được hồ sơ. Bạn cần chờ nhân viên duyệt xong (tối đa 03 ngày làm việc) mới nộp được hồ sơ khác. Hãy kiểm tra kỹ thông tin và giấy tờ trước khi nộp.",
              })}
            </span>
          </Checkbox>
        </div>
      </PurchaseStepShell>
    )
  }

  const pendingFiled = applications.find((row) => row.approvalStatus === "PENDING")
  if (pendingFiled) {
    return <PendingReviewNotice application={pendingFiled} onLeave={onLeave} />
  }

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
  } else if (latest?.approvalStatus === "REJECTED") {
    title = t("entitlement.rejectedNotice", {
      subject: typeLabel ?? "",
      fallback: "Hồ sơ {{subject}} bị từ chối",
    })
    statusMessage = latest.rejectReason
      ? t("entitlement.rejectedReason", {
          reason: latest.rejectReason,
          fallback: "Lý do: {{reason}}. Kiểm tra lại giấy tờ rồi nộp hồ sơ mới.",
        })
      : t("entitlement.rejectedResubmit", {
          fallback: "Nhân viên từ chối hồ sơ. Kiểm tra lại giấy tờ rồi nộp hồ sơ mới.",
        })
  } else if (approvedPriority) {
    title = t("entitlement.upgrade.priorityTitle", { fallback: "Đã duyệt giảm giá vé tháng" })
    statusMessage = t("entitlement.upgrade.currentHint", {
      fallback: "Vé tháng đang giảm giá vẫn dùng được. Có thể nộp thêm hồ sơ miễn vé.",
    })
  }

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
                : latest.approvalStatus === "REJECTED"
                  ? t("profile.benefits.rejected", { fallback: "Bị từ chối" })
                  : t("profile.benefits.pending", { fallback: "Chờ duyệt" })}
            </Descriptions.Item>
            {latest.approvalStatus === "REJECTED" && latest.rejectReason ? (
              <Descriptions.Item label={t("entitlement.rejectReason", { fallback: "Lý do từ chối" })}>
                {latest.rejectReason}
              </Descriptions.Item>
            ) : null}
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