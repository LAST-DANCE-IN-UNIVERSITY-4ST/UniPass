"use client"

import { useCallback, useEffect, useMemo, useRef, useState } from "react"
import { App } from "antd"
import { AuthenticatedEvidenceImages } from "../../../components/review/AuthenticatedEvidenceImages"
import { ReviewInfoGrid } from "../../../components/review/ReviewInfoGrid"
import { ReviewWorkbench, type ReviewItem } from "../../../components/review/ReviewWorkbench"
import type { EvidenceImageItem } from "../../../components/review/useEvidenceImageSources"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { approveIdentity, identityPhotoDownloadUrl, listIdentityReviews, rejectIdentity } from "../../../services/identityService"
import { useNotificationStore } from "../../../stores/notificationStore"
import type { IdentityReviewDto } from "../../../types/identity"

/**
 * Staff review of citizen ID applications. A rider whose photos the server reads and matches is approved at once and never reaches
 * this list: only the applications the server could not settle wait here (UNI-90, eKYC).
 */
export function IdentityReviewPanel() {
  const { t, locale } = useTranslation()
  const { message: toast } = App.useApp()
  const [rows, setRows] = useState<IdentityReviewDto[]>([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)
  const liveTick = useNotificationStore((s) => s.liveTick)
  const prevPending = useRef<number | null>(null)

  const load = useCallback(async () => {
    try {
      const data = await listIdentityReviews(undefined)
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
  }, [load])

  // A new application arrives through the notification stream: the list refreshes itself.
  useEffect(() => {
    if (liveTick <= 0) return
    void load().then((data) => {
      if (!data) return
      const pending = data.filter((row) => row.reviewStatus === "PENDING").length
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
  const nameOf = useCallback(
    (row: IdentityReviewDto) => row.passengerFullName?.trim() || t("review.noName", { fallback: "Chưa có họ tên" }),
    [t],
  )

  const describe = useCallback(
    (row: IdentityReviewDto): ReviewItem => ({
      id: String(row.passengerIdentityId),
      title: nameOf(row),
      subtitle: `${row.identityType} ···· ${row.idNumberLast4}`,
      meta: row.createdAt ? `${t("review.submittedAt", { fallback: "Nộp lúc" })} ${formatWhen(row.createdAt)}` : "",
      status: row.reviewStatus,
    }),
    [formatWhen, nameOf, t],
  )

  const methodLabel = (method: string | null | undefined): string | null => {
    if (!method) return null
    if (method === "EKYC_OCR") return t("review.methodEkycOcr", { fallback: "Tự động (đối chiếu ảnh căn cước)" })
    if (method === "EKYC_CHIP_NFC") return t("review.methodEkycChip", { fallback: "eKYC chip căn cước" })
    if (method === "COUNTER_MANUAL") return t("review.methodCounter", { fallback: "Nhân viên duyệt" })
    return method
  }

  const photoImages = useMemo(
    () => (row: IdentityReviewDto): EvidenceImageItem[] => {
      const images: EvidenceImageItem[] = []
      if (row.hasPhotoFront) {
        images.push({ url: identityPhotoDownloadUrl(row.passengerIdentityId, "front"), label: t("identity.photoFront", { fallback: "Ảnh CCCD mặt trước" }) })
      }
      if (row.hasPhotoBack) {
        images.push({ url: identityPhotoDownloadUrl(row.passengerIdentityId, "back"), label: t("identity.photoBack", { fallback: "Ảnh CCCD mặt sau" }) })
      }
      return images
    },
    [t],
  )

  const renderDetail = (row: IdentityReviewDto) => (
    <>
      <ReviewInfoGrid
        items={[
          { label: t("identity.fullName", { fallback: "Họ và tên" }), value: nameOf(row) },
          { label: t("identity.idNumber", { fallback: "Số CCCD" }), value: `···· ${row.idNumberLast4}` },
          { label: t("identity.identityType", { fallback: "Loại giấy tờ" }), value: row.identityType },
          { label: t("identity.verificationLevel", { fallback: "Mức xác thực" }), value: row.verificationLevel },
          { label: t("review.submittedAt", { fallback: "Nộp lúc" }), value: formatWhen(row.createdAt) },
          { label: t("review.reviewedAt", { fallback: "Xử lý lúc" }), value: formatWhen(row.verifiedAt) },
          { label: t("identity.verifiedMethod", { fallback: "Cách xác thực" }), value: methodLabel(row.verifiedMethod) },
          { label: t("review.rejectReasonLabel", { fallback: "Lý do từ chối" }), value: row.rejectReason, wide: true },
          { label: t("identity.applicationId", { fallback: "Mã hồ sơ" }), value: `#${row.passengerIdentityId}` },
        ]}
      />
      <section>
        <h4 className="m-0 text-sm font-bold text-text">{t("review.evidenceTitle", { fallback: "Ảnh căn cước" })}</h4>
        {row.hasPhotoFront || row.hasPhotoBack ? (
          <AuthenticatedEvidenceImages images={photoImages(row)} />
        ) : (
          <p className="m-0 mt-1 text-sm text-text-muted">{t("review.noEvidence", { fallback: "Hồ sơ này không có ảnh." })}</p>
        )}
      </section>
    </>
  )

  const onApprove = async (row: IdentityReviewDto) => {
    try {
      await approveIdentity(row.passengerIdentityId)
      toast.success(t("review.approveDone", { fallback: "Đã duyệt hồ sơ của {{name}}.", name: nameOf(row) }))
      await load()
    } catch {
      toast.error(t("review.actionFailed", { fallback: "Chưa xử lý được hồ sơ. Vui lòng thử lại." }))
    }
  }

  const onReject = async (row: IdentityReviewDto, reason: string) => {
    try {
      await rejectIdentity(row.passengerIdentityId, reason)
      toast.success(t("review.rejectDone", { fallback: "Đã từ chối hồ sơ của {{name}}.", name: nameOf(row) }))
      await load()
    } catch (err) {
      toast.error(t("review.actionFailed", { fallback: "Chưa xử lý được hồ sơ. Vui lòng thử lại." }))
      throw err
    }
  }

  return (
    <ReviewWorkbench<IdentityReviewDto>
      rows={rows}
      loading={loading}
      loadError={loadError}
      describe={describe}
      renderDetail={renderDetail}
      hint={t("review.identityHint", {
        fallback:
          "Hồ sơ căn cước hệ thống đã đối chiếu khớp được duyệt tự động. Chỉ những hồ sơ chưa đối chiếu được (ảnh khó đọc, số không khớp, thẻ hết hạn) mới chờ nhân viên ở đây.",
      })}
      rejectHint={t("review.identityRejectHint", { fallback: "Lý do này được gửi tới hành khách để họ nộp lại." })}
      onApprove={onApprove}
      onReject={onReject}
    />
  )
}
