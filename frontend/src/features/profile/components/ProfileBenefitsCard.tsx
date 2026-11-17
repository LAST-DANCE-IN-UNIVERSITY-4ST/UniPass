"use client"

import { useEffect, useState } from "react"
import Link from "next/link"
import { Alert, Button, Card, Modal, Skeleton, Space, Tag } from "antd"
import { SafetyCertificateOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listMyEntitlements } from "../../../services/entitlementService"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { PurchaseFaceStep } from "../../tickets/components/PurchaseFaceStep"

const TONE: Record<string, string> = { APPROVED: "success", PENDING: "processing", REJECTED: "error" }

/**
 * The rider's fare concession applications: which group, whether it is waiting, approved or refused and why, and until when it applies.
 * The profile no longer holds the application form (it moved into buying a ticket), so this is where a refusal and its reason are
 * read and where the rider goes to send the proof again (UNI-90).
 */
export function ProfileBenefitsCard() {
  const { t, locale } = useTranslation()
  const [rows, setRows] = useState<EntitlementApplicationDto[] | null>(null)
  const [failed, setFailed] = useState(false)
  // The application whose face photos the rider adds now (staff cannot approve one without them) and a counter that reloads the list.
  const [facePhotoFor, setFacePhotoFor] = useState<string | null>(null)
  const [reload, setReload] = useState(0)

  useEffect(() => {
    let cancelled = false
    void listMyEntitlements()
      .then((loaded) => {
        if (!cancelled) setRows(loaded)
      })
      .catch(() => {
        if (!cancelled) setFailed(true)
      })
    return () => {
      cancelled = true
    }
  }, [reload])

  const day = (iso: string | null | undefined) => (iso ? new Date(iso).toLocaleDateString(locale === "en" ? "en-GB" : "vi-VN") : null)
  const statusLabel = (status: string) =>
    status === "APPROVED"
      ? t("profile.benefits.approved", { fallback: "Đã duyệt" })
      : status === "PENDING"
        ? t("profile.benefits.pending", { fallback: "Chờ duyệt" })
        : status === "REJECTED"
          ? t("profile.benefits.rejected", { fallback: "Bị từ chối" })
          : status

  return (
    <Card
      title={
        <Space size={8}>
          <SafetyCertificateOutlined className="text-primary text-base" />
          <span className="font-semibold text-text">{t("profile.benefits.title", { fallback: "Hồ sơ miễn giảm" })}</span>
        </Space>
      }
      className="rounded-lg border-border bg-surface h-full"
    >
      {failed ? (
        <Alert type="info" showIcon title={t("profile.benefits.loadFailed", { fallback: "Chưa tải được hồ sơ miễn giảm. Vui lòng thử lại sau." })} />
      ) : rows === null ? (
        <Skeleton active paragraph={{ rows: 2 }} />
      ) : rows.length === 0 ? (
        <div className="flex flex-col gap-3">
          <p className="m-0 text-sm text-text-muted">
            {t("profile.benefits.empty", {
              fallback: "Chưa có hồ sơ miễn giảm. Người có công, người khuyết tật, người cao tuổi, hộ nghèo, học sinh, sinh viên, công nhân khu công nghiệp nộp hồ sơ khi mua vé.",
            })}
          </p>
          <Link href="/home#buy">
            <Button type="primary">{t("profile.benefits.apply", { fallback: "Nộp hồ sơ khi mua vé" })}</Button>
          </Link>
        </div>
      ) : (
        <div className="flex flex-col gap-3">
          {rows.map((row) => (
            <div key={row.passengerEntitlementId} className="rounded-xl border border-border bg-surface-muted p-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="text-sm font-semibold text-text">{t(`entitlement.code.${row.entitlementCode}`, { fallback: row.entitlementCode })}</span>
                <Tag color={TONE[row.approvalStatus] ?? "default"} className="!m-0 font-semibold">
                  {statusLabel(row.approvalStatus)}
                </Tag>
              </div>
              {row.approvalStatus === "APPROVED" ? (
                <p className="m-0 mt-1 text-xs text-text-muted">
                  {t("profile.benefits.validFrom", { fallback: "Áp dụng từ" })} {day(row.validFrom)}
                  {row.validTo ? ` ${t("profile.benefits.validTo", { fallback: "đến" })} ${day(row.validTo)}` : ""}
                </p>
              ) : null}
              {row.approvalStatus === "PENDING" ? (
                <p className="m-0 mt-1 text-xs text-text-muted">
                  {t("profile.benefits.pendingNote", { fallback: "Nhân viên đang kiểm tra giấy tờ. Bạn sẽ nhận thông báo khi có kết quả." })}
                </p>
              ) : null}
              {row.approvalStatus === "PENDING" && !(row.evidenceFiles ?? []).some((file) => file.documentType === "FACE_PHOTO") ? (
                <div className="mt-2 flex flex-col gap-2">
                  <Alert
                    type="warning"
                    showIcon
                    title={t("profile.benefits.faceNeeded", { fallback: "Hồ sơ cần ảnh khuôn mặt của bạn thì nhân viên mới duyệt được." })}
                  />
                  <Button size="small" type="primary" onClick={() => setFacePhotoFor(row.passengerEntitlementId)}>
                    {t("profile.benefits.addFace", { fallback: "Bổ sung ảnh khuôn mặt" })}
                  </Button>
                </div>
              ) : null}
              {row.approvalStatus === "REJECTED" ? (
                <div className="mt-2 flex flex-col gap-2">
                  {row.rejectReason ? <Alert type="warning" showIcon title={`${t("profile.benefits.reason", { fallback: "Lý do" })}: ${row.rejectReason}`} /> : null}
                  <Link href="/home#buy">
                    <Button size="small">{t("profile.benefits.resubmit", { fallback: "Nộp lại hồ sơ" })}</Button>
                  </Link>
                </div>
              ) : null}
            </div>
          ))}
        </div>
      )}
      <Modal open={facePhotoFor !== null} footer={null} width={720} destroyOnHidden onCancel={() => setFacePhotoFor(null)}>
        {facePhotoFor ? (
          <PurchaseFaceStep
            passengerEntitlementId={facePhotoFor}
            onContinue={() => {
              setFacePhotoFor(null)
              setReload((value) => value + 1)
            }}
          />
        ) : null}
      </Modal>
    </Card>
  )
}
