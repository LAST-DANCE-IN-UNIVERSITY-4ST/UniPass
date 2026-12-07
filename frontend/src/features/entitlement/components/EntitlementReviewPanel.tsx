"use client"

import { useCallback, useEffect, useRef, useState } from "react"
import { App, Input, Tag } from "antd"
import { CheckCircleFilled, ExclamationCircleFilled } from "@ant-design/icons"
import { AuthenticatedEvidenceImages } from "../../../components/review/AuthenticatedEvidenceImages"
import { ReviewInfoGrid } from "../../../components/review/ReviewInfoGrid"
import { ReviewWorkbench, type ReviewItem } from "../../../components/review/ReviewWorkbench"
import type { EvidenceImageItem } from "../../../components/review/useEvidenceImageSources"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { apiBasePath, ensureCsrfToken } from "../../../lib/api/apiClient"
import { entitlementDisplayName } from "../lib/entitlementDisplayName"
import { approveEntitlement, listReviewEntitlements, rejectEntitlement } from "../../../services/entitlementService"
import { useNotificationStore } from "../../../stores/notificationStore"
import type { EntitlementApplicationDto } from "../../../types/entitlement"

/**
 * The result of the automatic check of the proof against the citizen ID: a headline (KHỚP or CẦN KIỂM TRA KỸ) and one line per check,
 * "✓" for a match and "!" for a difference, so the eye goes to what differs (UNI-90 Q28).
 */
function MatchNote({ note }: { note: string }) {
  const [headline, ...lines] = note.split("\n")
  const ok = headline.startsWith("KHỚP")
  const hasLines = lines.length > 0
  return (
    <div className="flex flex-col gap-2">
      {hasLines ? (
        <Tag color={ok ? "success" : "warning"} className="!m-0 w-fit font-semibold">
          {ok ? "Khớp: có thể duyệt nhanh" : "Cần kiểm tra kỹ: có điểm không khớp"}
        </Tag>
      ) : null}
      {(hasLines ? lines : [headline]).map((line) => {
        const warn = line.startsWith("!")
        const text = line.replace(/^[✓!]\s*/, "")
        return (
          <span key={line} className={`flex items-start gap-2 ${warn ? "text-warning" : "text-text"}`}>
            {hasLines ? (
              warn ? <ExclamationCircleFilled className="mt-0.5 shrink-0" aria-hidden /> : <CheckCircleFilled className="mt-0.5 shrink-0 text-success" aria-hidden />
            ) : null}
            <span>{text}</span>
          </span>
        )
      })}
    </div>
  )
}

/** DocumentType of a face photo kept as evidence of an application. */
const FACE_PHOTO = "FACE_PHOTO"

/**
 * The portrait on the citizen ID next to the face photos kept as evidence of the application, so the staff compare the two by eye.
 * The photos are stored, no software matches them (UNI-90).
 */
function FaceCompare({ row }: { row: EntitlementApplicationDto }) {
  const { t } = useTranslation()
  const base = `${apiBasePath()}/entitlements/${row.passengerEntitlementId}`
  const idImages: EvidenceImageItem[] = [
    { url: `${base}/id-photo/front`, signed: true, label: t("review.idPortrait", { fallback: "Ảnh trên căn cước" }) },
  ]
  const faceImages: EvidenceImageItem[] = (row.evidenceFiles ?? [])
    .filter((file) => file.documentType === FACE_PHOTO)
    .map((file, index) => ({
      url: `${base}/evidence/${file.evidenceId}/download`,
      signed: true,
      label: `${t("review.faceUploaded", { fallback: "Ảnh khách tải lên" })} ${index + 1}`,
    }))
  if (faceImages.length === 0) return null

  return (
    <section>
      <h4 className="m-0 text-sm font-bold text-text">{t("review.faceCompareTitle", { fallback: "Đối chiếu khuôn mặt" })}</h4>
      <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
        <AuthenticatedEvidenceImages images={idImages} />
        <AuthenticatedEvidenceImages images={faceImages} />
      </div>
    </section>
  )
}

/** Staff review of fare concession applications (free or reduced fares): the proof photos decide, so these always wait for a person. */
export function EntitlementReviewPanel() {
  const { t, locale } = useTranslation()
  const { message: toast } = App.useApp()
  const [rows, setRows] = useState<EntitlementApplicationDto[]>([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)
  // Date of birth the reviewer typed for a FREE_ELDERLY application, by application id (yyyy-MM-dd).
  const [dobEdits, setDobEdits] = useState<Record<string, string>>({})
  const liveTick = useNotificationStore((s) => s.liveTick)
  const prevPending = useRef<number | null>(null)

  const load = useCallback(async () => {
    try {
      const data = await listReviewEntitlements(undefined)
      setRows(data)
      setLoadError(null)
      return data
    } catch {
      setLoadError(t("review.loadError", { fallback: "Chưa tải được danh sách hồ sơ. Vui lòng thử lại." }))
      return null
    } finally {
      setLoading(false)
    }
  }, [t])

  useEffect(() => {
    void load()
    // The proof photos are downloaded with the CSRF token; fetch it once up front.
    void ensureCsrfToken().catch(() => undefined)
  }, [load])

  useEffect(() => {
    if (liveTick <= 0) return
    void load().then((data) => {
      if (!data) return
      const pending = data.filter((row) => row.approvalStatus === "PENDING").length
      if (prevPending.current != null && pending > prevPending.current) {
        toast.info(t("review.liveNew", { fallback: "Có hồ sơ mới. Danh sách đã được cập nhật." }))
      }
      prevPending.current = pending
    })
    // eslint-disable-next-line react-hooks/exhaustive-deps -- reload only when a live signal arrives
  }, [liveTick])

  const formatWhen = useCallback(
    (iso: string | null | undefined) => (iso ? new Date(iso).toLocaleString(locale === "en" ? "en-GB" : "vi-VN") : ""),
    [locale],
  )
  const formatDay = useCallback(
    (iso: string | null | undefined) => (iso ? new Date(iso).toLocaleDateString(locale === "en" ? "en-GB" : "vi-VN") : ""),
    [locale],
  )
  const nameOf = useCallback(
    (row: EntitlementApplicationDto) => row.passengerFullName?.trim() || t("review.noName", { fallback: "Chưa có họ tên" }),
    [t],
  )
  const groupOf = useCallback((code: string) => entitlementDisplayName(code, t), [t])

  const describe = useCallback(
    (row: EntitlementApplicationDto): ReviewItem => ({
      id: row.passengerEntitlementId,
      title: nameOf(row),
      subtitle: groupOf(row.entitlementCode),
      meta: row.validFrom ? `${t("entitlement.validFrom", { fallback: "Hiệu lực từ" })} ${formatDay(row.validFrom)}` : "",
      status: row.approvalStatus,
      approveBlockedReason:
        row.sourceChannel === "APP" && !(row.evidenceFiles ?? []).some((file) => file.documentType === FACE_PHOTO)
          ? t("review.faceMissing", { fallback: "Chưa có ảnh khuôn mặt của khách" })
          : undefined,
    }),
    [formatDay, groupOf, nameOf, t],
  )

  const evidenceOf = (row: EntitlementApplicationDto): EvidenceImageItem[] =>
    (row.evidenceFiles ?? []).filter((file) => file.documentType !== FACE_PHOTO).map((file) => ({
      url: `${apiBasePath()}/entitlements/${row.passengerEntitlementId}/evidence/${file.evidenceId}/download`,
      signed: true,
      label: file.documentType === "FACE_PHOTO"
        ? t("entitlement.proofFace", { fallback: "Ảnh khuôn mặt" })
        : file.documentType.endsWith("_EXTRA")
          ? t("entitlement.proofBack", { fallback: "Mặt sau giấy tờ" })
          : t("entitlement.proofFront", { fallback: "Mặt trước giấy tờ" }),
    }))

  const renderDetail = (row: EntitlementApplicationDto) => (
    <>
      <ReviewInfoGrid
        items={[
          { label: t("entitlement.fullName", { fallback: "Họ và tên" }), value: nameOf(row) },
          { label: t("entitlement.type", { fallback: "Đối tượng" }), value: groupOf(row.entitlementCode) },
          { label: t("entitlement.class", { fallback: "Nhóm" }), value: row.entitlementClass },
          { label: t("entitlement.issuer", { fallback: "Nơi cấp / trường" }), value: row.issuerName },
          { label: t("entitlement.issuerReference", { fallback: "Mã / số giấy tờ" }), value: row.issuerReference },
          { label: t("entitlement.documentExpiry", { fallback: "Hạn giấy tờ" }), value: formatDay(row.documentExpiry) },
          { label: t("entitlement.validFrom", { fallback: "Hiệu lực từ" }), value: formatDay(row.validFrom) },
          { label: t("entitlement.validTo", { fallback: "Hiệu lực đến" }), value: formatDay(row.validTo) },
          { label: t("entitlement.sourceChannel", { fallback: "Kênh nộp" }), value: row.sourceChannel },
          {
            label: t("review.matchTitle", { fallback: "Đối chiếu với căn cước" }),
            value: row.matchNote ? <MatchNote note={row.matchNote} /> : null,
            wide: true,
          },
          { label: t("review.reviewedAt", { fallback: "Xử lý lúc" }), value: formatWhen(row.reviewedAt) },
          { label: t("review.rejectReasonLabel", { fallback: "Lý do từ chối" }), value: row.rejectReason, wide: true },
          { label: t("entitlement.applicationId", { fallback: "Mã hồ sơ" }), value: row.passengerEntitlementId, wide: true },
        ]}
      />
      <FaceCompare row={row} />
      {row.entitlementCode === "FREE_ELDERLY" && row.approvalStatus === "PENDING" ? (
        <section className="flex flex-col gap-1">
          <label htmlFor={`dob-${row.passengerEntitlementId}`} className="text-sm font-bold text-text">
            {t("review.seniorDobLabel", { fallback: "Ngày sinh theo căn cước" })}
          </label>
          <Input
            id={`dob-${row.passengerEntitlementId}`}
            type="date"
            className="max-w-56"
            value={dobEdits[row.passengerEntitlementId] ?? row.passengerDateOfBirth ?? ""}
            onChange={(event) => setDobEdits((current) => ({ ...current, [row.passengerEntitlementId]: event.target.value }))}
          />
          <p className="m-0 text-sm text-text-muted">
            {t("review.seniorDobHint", {
              fallback: "Đối chiếu với ảnh căn cước. Nếu hệ thống đọc sai thì sửa lại. Phải đủ 60 tuổi tính đến hôm nay; nếu chưa đủ, hãy từ chối hồ sơ.",
            })}
          </p>
        </section>
      ) : null}
      <section>
        <h4 className="m-0 text-sm font-bold text-text">{t("review.proofTitle", { fallback: "Giấy tờ minh chứng" })}</h4>
        {evidenceOf(row).length > 0 ? (
          <AuthenticatedEvidenceImages images={evidenceOf(row)} />
        ) : (
          <p className="m-0 mt-1 text-sm text-text-muted">{t("review.noEvidence", { fallback: "Hồ sơ này không có ảnh." })}</p>
        )}
      </section>
    </>
  )

  const onApprove = async (row: EntitlementApplicationDto) => {
    try {
      const typed = dobEdits[row.passengerEntitlementId]
      const confirmed = row.entitlementCode === "FREE_ELDERLY" && typed && typed !== row.passengerDateOfBirth ? typed : undefined
      await approveEntitlement(row.passengerEntitlementId, confirmed)
      toast.success(t("review.approveDone", { fallback: "Đã duyệt hồ sơ của {{name}}.", name: nameOf(row) }))
      await load()
    } catch {
      toast.error(t("review.actionFailed", { fallback: "Chưa xử lý được hồ sơ. Vui lòng thử lại." }))
    }
  }

  const onReject = async (row: EntitlementApplicationDto, reason: string) => {
    try {
      await rejectEntitlement(row.passengerEntitlementId, reason)
      toast.success(t("review.rejectDone", { fallback: "Đã từ chối hồ sơ của {{name}}.", name: nameOf(row) }))
      await load()
    } catch (err) {
      toast.error(t("review.actionFailed", { fallback: "Chưa xử lý được hồ sơ. Vui lòng thử lại." }))
      throw err
    }
  }

  return (
    <ReviewWorkbench<EntitlementApplicationDto>
      rows={rows}
      loading={loading}
      loadError={loadError}
      describe={describe}
      renderDetail={renderDetail}
      hint={t("review.entitlementHint", {
        fallback:
          "Hồ sơ miễn, giảm giá vé luôn do nhân viên kiểm tra giấy tờ minh chứng rồi duyệt. Duyệt xong, hành khách được áp dụng mức miễn hoặc giảm theo nhóm đối tượng.",
      })}
      rejectHint={t("review.entitlementRejectHint", { fallback: "Lý do này được gửi tới hành khách để họ nộp lại giấy tờ." })}
      onApprove={onApprove}
      onReject={onReject}
    />
  )
}
