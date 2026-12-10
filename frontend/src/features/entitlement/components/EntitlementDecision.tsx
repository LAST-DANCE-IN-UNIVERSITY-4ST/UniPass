"use client"

import { useMemo, useState, type ReactNode } from "react"
import { Button, Input } from "antd"
import { CheckOutlined, CloseOutlined, SafetyCertificateFilled, WarningOutlined } from "@ant-design/icons"
import { AuthenticatedEvidenceImages } from "../../../components/review/AuthenticatedEvidenceImages"
import type { EvidenceImageItem } from "../../../components/review/useEvidenceImageSources"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { apiBasePath } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { ReviewPart } from "../../../services/entitlementService"
import type { EntitlementApplicationDto, EntitlementEvidenceDto } from "../../../types/entitlement"

const FACE_PHOTO = "FACE_PHOTO"

type Verdict = "ok" | "bad"

type Props = {
  row: EntitlementApplicationDto
  /** Decided applications show each part with its result, without the buttons. */
  readOnly?: boolean
  /** Shown above the buttons when approval is not possible yet, e.g. no face photo. */
  approveBlockedReason?: string
  acting?: boolean
  onApprove?: () => void
  onReject?: (parts: { part: ReviewPart; reason: string }[]) => void
}

/** The result staff gave one file: ACCEPTED, REJECTED or not reviewed. */
function partResult(files: EntitlementEvidenceDto[]): { status: string | null; reason: string | null } {
  const rejected = files.find((file) => file.reviewStatus === "REJECTED")
  if (rejected) return { status: "REJECTED", reason: rejected.rejectReason ?? null }
  if (files.length > 0 && files.every((file) => file.reviewStatus === "ACCEPTED")) return { status: "APPROVED", reason: null }
  return { status: null, reason: null }
}

/** Two big buttons, Đạt and Không đạt; the chosen one is filled. */
function VerdictToggle({ value, onChange, disabled, label }: { value?: Verdict; onChange: (next: Verdict) => void; disabled?: boolean; label: string }) {
  const { t } = useTranslation()
  const base = "flex h-10 flex-1 items-center justify-center gap-2 rounded-xl border-2 text-sm font-semibold transition-colors disabled:cursor-not-allowed disabled:opacity-60"
  return (
    <div role="radiogroup" aria-label={label} className="flex gap-2">
      <button
        type="button"
        role="radio"
        aria-checked={value === "ok"}
        disabled={disabled}
        onClick={() => onChange("ok")}
        className={`${base} ${value === "ok" ? "border-success bg-success-soft text-success" : "border-border bg-surface text-text hover:border-success"}`}
      >
        <CheckOutlined aria-hidden />
        {t("review.partOk", { fallback: "Đạt" })}
      </button>
      <button
        type="button"
        role="radio"
        aria-checked={value === "bad"}
        disabled={disabled}
        onClick={() => onChange("bad")}
        className={`${base} ${value === "bad" ? "border-danger bg-danger-soft text-danger" : "border-border bg-surface text-text hover:border-danger"}`}
      >
        <CloseOutlined aria-hidden />
        {t("review.partBad", { fallback: "Không đạt" })}
      </button>
    </div>
  )
}

/** One part of the application in its own frame: its photos, then the decision or the result. */
function PartFrame({ title, right, children }: { title: string; right?: ReactNode; children: ReactNode }) {
  return (
    <section className="flex flex-col gap-3 rounded-2xl border border-border bg-surface p-4">
      <div className="flex items-center justify-between gap-2">
        <h4 className="m-0 text-base font-bold text-text">{title}</h4>
        {right}
      </div>
      {children}
    </section>
  )
}

/**
 * Staff judge a concession application part by part: citizen ID, proof paper and face photo each in their own frame with Đạt or
 * Không đạt and, when it fails, a note for the passenger. Approve needs every part to pass; reject needs at least one part that
 * failed, each with its note. A citizen ID verified earlier is shown as verified and not judged again (UNI-97 SPECS 4.18 Q125 to Q127).
 */
export function EntitlementDecision({ row, readOnly = false, approveBlockedReason, acting = false, onApprove, onReject }: Props) {
  const { t } = useTranslation()
  const [verdicts, setVerdicts] = useState<Partial<Record<ReviewPart, Verdict>>>({})
  const [notes, setNotes] = useState<Partial<Record<ReviewPart, string>>>({})

  // The image lists keep the same identity between renders: the loader starts again whenever the list changes, so building them
  // on every render (a toggle, a typed note) left the pictures spinning forever.
  const { proofFiles, faceFiles, idImages, proofImages, faceImages } = useMemo(() => {
    const base = `${apiBasePath()}/entitlements/${row.passengerEntitlementId}`
    const files = row.evidenceFiles ?? []
    const proof = files.filter((file) => file.documentType !== FACE_PHOTO)
    const face = files.filter((file) => file.documentType === FACE_PHOTO)
    const download = (file: EntitlementEvidenceDto) => `${base}/evidence/${file.evidenceId}/download`
    return {
      proofFiles: proof,
      faceFiles: face,
      idImages: [
        { url: `${base}/id-photo/front`, label: t("entitlement.proofCccdFront", { fallback: "Căn cước mặt trước" }) },
        { url: `${base}/id-photo/back`, label: t("entitlement.proofCccdBack", { fallback: "Căn cước mặt sau" }) },
      ] as EvidenceImageItem[],
      proofImages: proof.map((file) => ({
        url: download(file),
        signed: true,
        label: file.documentType.endsWith("_EXTRA")
          ? t("entitlement.proofBack", { fallback: "Mặt sau giấy tờ" })
          : t("entitlement.proofFront", { fallback: "Mặt trước giấy tờ" }),
      })) as EvidenceImageItem[],
      faceImages: face.map((file, index) => ({
        url: download(file),
        signed: true,
        label: `${t("review.faceUploaded", { fallback: "Ảnh khách tải lên" })} ${index + 1}`,
      })) as EvidenceImageItem[],
    }
  }, [row.passengerEntitlementId, row.evidenceFiles, t])
  const identityStatus = row.passengerIdentityReviewStatus ?? null
  const identityJudged = !readOnly && identityStatus === "PENDING"

  // The parts staff must judge on this application, in the order they appear.
  const parts = useMemo(() => {
    const list: ReviewPart[] = []
    if (identityJudged) list.push("IDENTITY")
    if (proofFiles.length > 0) list.push("PROOF")
    if (faceFiles.length > 0) list.push("FACE")
    return list
  }, [identityJudged, proofFiles.length, faceFiles.length])

  const allJudged = parts.every((part) => verdicts[part])
  const failed = parts.filter((part) => verdicts[part] === "bad")
  const notesComplete = failed.every((part) => (notes[part] ?? "").trim().length > 0)
  const canApprove = !readOnly && parts.every((part) => verdicts[part] === "ok") && !approveBlockedReason
  const canReject = !readOnly && failed.length > 0 && allJudged && notesComplete

  const setVerdict = (part: ReviewPart, next: Verdict) => setVerdicts((current) => ({ ...current, [part]: next }))

  const decisionOf = (part: ReviewPart, title: string) =>
    readOnly ? null : (
      <div className="flex flex-col gap-2">
        <VerdictToggle value={verdicts[part]} onChange={(next) => setVerdict(part, next)} disabled={acting} label={title} />
        {verdicts[part] === "bad" ? (
          <Input.TextArea
            rows={2}
            maxLength={300}
            showCount
            disabled={acting}
            value={notes[part] ?? ""}
            onChange={(event) => setNotes((current) => ({ ...current, [part]: event.target.value }))}
            placeholder={t("review.partNotePlaceholder", { fallback: "Ghi chú cho khách: sai ở đâu, cần nộp lại thế nào" })}
            aria-label={`${t("review.partNote", { fallback: "Ghi chú" })} ${title}`}
          />
        ) : null}
      </div>
    )

  const resultTag = (list: EntitlementEvidenceDto[]) => {
    const result = partResult(list)
    return result.status ? <ReviewStatusTag status={result.status} /> : null
  }
  const resultNote = (list: EntitlementEvidenceDto[]) => {
    const result = partResult(list)
    return readOnly && result.reason ? <p className="m-0 text-sm text-danger">{result.reason}</p> : null
  }

  const identityTitle = t("review.partIdentity", { fallback: "Căn cước" })
  const proofTitle = t("review.partProof", { fallback: "Giấy tờ minh chứng" })
  const faceTitle = t("review.partFace", { fallback: "Ảnh khuôn mặt" })

  return (
    <div className="flex flex-col gap-4">
      <PartFrame
        title={identityTitle}
        right={
          identityStatus === "APPROVED" ? (
            <span className="inline-flex items-center gap-1 rounded-full bg-success-soft px-2.5 py-0.5 text-xs font-semibold text-success">
              <SafetyCertificateFilled aria-hidden />
              {t("review.identityVerified", { fallback: "Đã xác thực" })}
            </span>
          ) : identityStatus && identityStatus !== "PENDING" ? (
            <ReviewStatusTag status={identityStatus} />
          ) : null
        }
      >
        {identityStatus === "APPROVED" || identityStatus === "PENDING" ? <AuthenticatedEvidenceImages images={idImages} /> : null}
        {identityJudged ? decisionOf("IDENTITY", identityTitle) : null}
      </PartFrame>

      {proofFiles.length > 0 ? (
        <PartFrame title={proofTitle} right={readOnly ? resultTag(proofFiles) : null}>
          <AuthenticatedEvidenceImages images={proofImages} />
          {resultNote(proofFiles)}
          {decisionOf("PROOF", proofTitle)}
        </PartFrame>
      ) : null}

      {faceFiles.length > 0 ? (
        <PartFrame title={faceTitle} right={readOnly ? resultTag(faceFiles) : null}>
          <AuthenticatedEvidenceImages images={faceImages} />
          {resultNote(faceFiles)}
          {decisionOf("FACE", faceTitle)}
        </PartFrame>
      ) : null}

      {readOnly ? null : (
        <footer className="flex flex-wrap items-center justify-end gap-3 border-t border-border pt-4">
          {approveBlockedReason ? (
            <p className="m-0 mr-auto flex items-center gap-2 text-sm font-semibold text-warning">
              <WarningOutlined aria-hidden />
              {approveBlockedReason}
            </p>
          ) : !allJudged ? (
            <p className="m-0 mr-auto text-sm text-text-muted">{t("review.judgeEveryPart", { fallback: "Chọn Đạt hoặc Không đạt cho từng phần." })}</p>
          ) : failed.length > 0 && !notesComplete ? (
            <p className="m-0 mr-auto text-sm text-text-muted">{t("review.noteEveryFailed", { fallback: "Ghi chú cho từng phần không đạt." })}</p>
          ) : null}
          <Button
            danger
            size="large"
            icon={<CloseOutlined aria-hidden />}
            disabled={!canReject || acting}
            loading={acting && failed.length > 0}
            onClick={() => onReject?.(failed.map((part) => ({ part, reason: (notes[part] ?? "").trim() })))}
          >
            {t("review.reject", { fallback: "Từ chối" })}
          </Button>
          <Button
            type="primary"
            size="large"
            icon={<CheckOutlined aria-hidden />}
            disabled={!canApprove || acting}
            loading={acting && failed.length === 0}
            onClick={() => onApprove?.()}
          >
            {t("review.approve", { fallback: "Duyệt hồ sơ" })}
          </Button>
        </footer>
      )}
    </div>
  )
}
