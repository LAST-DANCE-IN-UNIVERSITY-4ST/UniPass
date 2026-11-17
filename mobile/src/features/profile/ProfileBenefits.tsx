import { useRouter } from "expo-router"
import { useEffect, useState } from "react"
import { View } from "react-native"
import { AlertBox, Button, Card, Skeleton, Tag, Text, type Tone } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { listMyEntitlements } from "../../services/entitlementService"
import type { EntitlementApplicationDto } from "../../types/entitlement"
import { FaceStep } from "../tickets/purchase/FaceStep"

const TONE: Record<string, Tone> = { APPROVED: "success", PENDING: "info", REJECTED: "danger" }

/** The rider's fare concession applications: group, state, the reason of a refusal and where to send the proof again (same as the web, UNI-90). */
export function ProfileBenefits() {
  const { t } = useTranslation()
  const router = useRouter()
  const [rows, setRows] = useState<EntitlementApplicationDto[] | null>(null)
  const [failed, setFailed] = useState(false)
  // The application whose face photos the rider adds now (staff cannot approve one without them) and a counter that reloads the list.
  const [facePhotoFor, setFacePhotoFor] = useState<string | null>(null)
  const [reload, setReload] = useState(0)

  useEffect(() => {
    let cancelled = false
    listMyEntitlements().then(
      (loaded) => {
        if (!cancelled) setRows(loaded)
      },
      () => {
        if (!cancelled) setFailed(true)
      },
    )
    return () => {
      cancelled = true
    }
  }, [reload])

  const label = (status: string) =>
    status === "APPROVED" ? t("profile.benefits.approved", { fallback: "Đã duyệt" }) : status === "PENDING" ? t("profile.benefits.pending", { fallback: "Chờ duyệt" }) : status === "REJECTED" ? t("profile.benefits.rejected", { fallback: "Bị từ chối" }) : status
  const day = (iso: string | null | undefined) => (iso ? new Date(iso).toLocaleDateString("vi-VN") : null)

  return (
    <Card style={{ gap: 12 }}>
      <Text variant="heading">{t("profile.benefits.title", { fallback: "Hồ sơ miễn giảm" })}</Text>
      {failed ? (
        <AlertBox kind="info" message={t("profile.benefits.loadFailed", { fallback: "Chưa tải được hồ sơ miễn giảm. Vui lòng thử lại sau." })} />
      ) : rows === null ? (
        <Skeleton rows={2} />
      ) : rows.length === 0 ? (
        <View style={{ gap: 10 }}>
          <Text variant="muted">{t("profile.benefits.empty", { fallback: "Chưa có hồ sơ miễn giảm. Người có công, người khuyết tật, người cao tuổi, hộ nghèo, học sinh, sinh viên, công nhân khu công nghiệp nộp hồ sơ khi mua vé." })}</Text>
          <Button kind="primary" title={t("profile.benefits.apply", { fallback: "Nộp hồ sơ khi mua vé" })} onPress={() => router.push("/home")} />
        </View>
      ) : (
        rows.map((row) => (
          <View key={row.passengerEntitlementId} style={{ gap: 6 }}>
            <View style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center", gap: 8 }}>
              <Text variant="body" style={{ flex: 1, fontWeight: "600" }}>
                {t(`entitlement.code.${row.entitlementCode}`, { fallback: row.entitlementCode })}
              </Text>
              <Tag tone={TONE[row.approvalStatus] ?? "neutral"} label={label(row.approvalStatus)} />
            </View>
            {row.approvalStatus === "PENDING" && !(row.evidenceFiles ?? []).some((file) => file.documentType === "FACE_PHOTO") ? (
              facePhotoFor === row.passengerEntitlementId ? (
                <FaceStep
                  passengerEntitlementId={row.passengerEntitlementId}
                  onContinue={() => {
                    setFacePhotoFor(null)
                    setReload((value) => value + 1)
                  }}
                />
              ) : (
                <View style={{ gap: 8 }}>
                  <AlertBox kind="warning" message={t("profile.benefits.faceNeeded", { fallback: "Hồ sơ cần ảnh khuôn mặt của bạn thì nhân viên mới duyệt được." })} />
                  <Button kind="primary" title={t("profile.benefits.addFace", { fallback: "Bổ sung ảnh khuôn mặt" })} onPress={() => setFacePhotoFor(row.passengerEntitlementId)} />
                </View>
              )
            ) : null}
            {row.approvalStatus === "APPROVED" ? (
              <Text variant="caption">{`${t("profile.benefits.validFrom", { fallback: "Áp dụng từ" })} ${day(row.validFrom) ?? ""}${row.validTo ? ` ${t("profile.benefits.validTo", { fallback: "đến" })} ${day(row.validTo)}` : ""}`}</Text>
            ) : null}
            {row.approvalStatus === "PENDING" ? <Text variant="caption">{t("profile.benefits.pendingNote", { fallback: "Nhân viên đang kiểm tra giấy tờ. Bạn sẽ nhận thông báo khi có kết quả." })}</Text> : null}
            {row.approvalStatus === "REJECTED" ? (
              <>
                {row.rejectReason ? <AlertBox kind="warning" message={`${t("profile.benefits.reason", { fallback: "Lý do" })}: ${row.rejectReason}`} /> : null}
                <Button title={t("profile.benefits.resubmit", { fallback: "Nộp lại hồ sơ" })} onPress={() => router.push("/home")} />
              </>
            ) : null}
          </View>
        ))
      )}
    </Card>
  )
}
