"use client"

import { EyeOutlined } from "@ant-design/icons"
import { Button, Modal } from "antd"
import { Fragment, useEffect, useMemo, useState, type ReactNode } from "react"
import { EvidenceImageFrame } from "../../../components/review/EvidenceImageFrame"
import { useEvidenceImageSources, type EvidenceImageItem } from "../../../components/review/useEvidenceImageSources"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listMyIdentities, myIdentityPhotoDownloadUrl } from "../../../services/identityService"
import { myEntitlementEvidenceDownloadUrl } from "../../../services/entitlementService"
import type { PassengerIdentityApplicationDto } from "../../../types/identity"
import type { EntitlementApplicationDto, EntitlementEvidenceDto } from "../../../types/entitlement"
import { entitlementDisplayName } from "../lib/entitlementDisplayName"

export function proofLabel(file: EntitlementEvidenceDto, t: (key: string, options?: { fallback: string }) => string): string {
  if (file.documentType === "FACE_PHOTO") {
    return t("entitlement.proofFace", { fallback: "Ảnh khuôn mặt" })
  }
  if (file.documentType.endsWith("_EXTRA")) {
    return t("entitlement.proofBack", { fallback: "Mặt sau giấy tờ" })
  }
  return t("entitlement.proofFront", { fallback: "Mặt trước giấy tờ" })
}

export type DetailRow = { label: string; value?: string | null }

/** A real review status, never implied by the step the passenger reached: pending stays pending until staff decide. */
export function StatusPill({ status }: { status: string | null | undefined }) {
  const { t } = useTranslation()
  const tone =
    status === "APPROVED" ? "bg-success-soft text-success" : status === "REJECTED" ? "bg-danger-soft text-danger" : "bg-warning-soft text-text"
  const label =
    status === "APPROVED"
      ? t("profile.benefits.approved", { fallback: "Đã duyệt" })
      : status === "REJECTED"
        ? t("profile.benefits.rejected", { fallback: "Bị từ chối" })
        : t("profile.benefits.pending", { fallback: "Chờ duyệt" })
  return <span className={`inline-flex shrink-0 rounded-full px-2.5 py-0.5 text-xs font-semibold ${tone}`}>{label}</span>
}

export function DetailRows({ rows }: { rows: DetailRow[] }) {
  const shown = rows.filter((row) => row.value)
  if (shown.length === 0) return null
  return (
    <dl className="m-0 mb-2 grid grid-cols-[auto_1fr] gap-x-3 gap-y-1 text-sm">
      {shown.map((row) => (
        <Fragment key={row.label}>
          <dt className="text-text-muted">{row.label}</dt>
          <dd className="m-0 break-words font-medium text-text">{row.value}</dd>
        </Fragment>
      ))}
    </dl>
  )
}

export function InfoSection({ title, right, children }: { title: string; right?: ReactNode; children?: ReactNode }) {
  return (
    <section className="rounded-2xl border border-border bg-surface p-3">
      <div className="mb-2 flex items-center justify-between gap-2">
        <h3 className="m-0 text-sm font-semibold text-text">{title}</h3>
        {right}
      </div>
      {children}
    </section>
  )
}

export function FiledProof({ images }: { images: EvidenceImageItem[] }) {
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

/** The application as filed: type and status, the citizen ID with its own real status, the proof and the face photos. */
export function FiledApplicationDetails({ application }: { application: EntitlementApplicationDto }) {
  const { t } = useTranslation()
  const [identity, setIdentity] = useState<PassengerIdentityApplicationDto | null>(null)

  useEffect(() => {
    let cancelled = false
    void listMyIdentities()
      .then((rows) => {
        if (!cancelled) setIdentity(rows.find((row) => row.hasPhotoFront || row.hasPhotoBack) ?? rows[0] ?? null)
      })
      .catch(() => {
        if (!cancelled) setIdentity(null)
      })
    return () => {
      cancelled = true
    }
  }, [])

  const images = useMemo(() => {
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
    for (const file of application.evidenceFiles ?? []) {
      const item = {
        url: myEntitlementEvidenceDownloadUrl(application.passengerEntitlementId, file.evidenceId),
        signed: true,
        label: proofLabel(file, t),
      }
      if (file.documentType === "FACE_PHOTO") face.push(item)
      else proof.push(item)
    }
    return { identity: identityImages, proof, face }
  }, [application, identity, t])

  return (
    <div className="flex flex-col gap-3">
      <InfoSection title={entitlementDisplayName(application.entitlementCode, t)} right={<StatusPill status={application.approvalStatus} />}>
        <DetailRows rows={[{ label: t("entitlement.fullName", { fallback: "Họ và tên" }), value: application.passengerFullName }]} />
      </InfoSection>
      <InfoSection
        title={t("home.freeFlow.groupIdentity", { fallback: "Căn cước" })}
        right={identity ? <StatusPill status={identity.reviewStatus} /> : null}
      >
        {identity ? <DetailRows rows={[{ label: t("identity.idNumber", { fallback: "Số CCCD" }), value: `•••• ${identity.idNumberLast4}` }]} /> : null}
        <FiledProof images={images.identity} />
      </InfoSection>
      {images.proof.length > 0 ? (
        <InfoSection title={t("home.freeFlow.groupProof", { fallback: "Minh chứng" })}>
          <FiledProof images={images.proof} />
        </InfoSection>
      ) : null}
      {images.face.length > 0 ? (
        <InfoSection title={t("home.freeFlow.groupFace", { fallback: "Ảnh khuôn mặt" })}>
          <FiledProof images={images.face} />
        </InfoSection>
      ) : null}
    </div>
  )
}

/** An eye button that opens the filed application in a dialog: most people do not need to see it, so it is not shown at once. */
export function FiledApplicationViewButton({ application, className }: { application: EntitlementApplicationDto; className?: string }) {
  const { t } = useTranslation()
  const [open, setOpen] = useState(false)
  const label = t("home.freeFlow.viewFiled", { fallback: "Xem hồ sơ đã nộp" })
  return (
    <>
      <Button type="text" shape="circle" icon={<EyeOutlined />} aria-label={label} title={label} className={className} onClick={() => setOpen(true)} />
      <Modal open={open} title={label} footer={null} onCancel={() => setOpen(false)} destroyOnHidden width="min(32rem, calc(100vw - 2rem))">
        <FiledApplicationDetails application={application} />
      </Modal>
    </>
  )
}
