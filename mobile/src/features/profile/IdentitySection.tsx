import { useCallback, useEffect, useState } from "react"
import { View } from "react-native"
import { AlertBox, Button, Card, Tag, Text, TextField, type Tone } from "../../components/ui"
import { ApiError } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { getMyIdentityStatus, submitIdentityVerification } from "../../services/identityService"
import type { PassengerIdentityStatusDto } from "../../types/identity"
import { PhotoPicker } from "./PhotoPicker"
import { asUploadFile, type PickedPhoto } from "./pickPhoto"

/** Identity (CCCD) submit and status: ID number plus a front and a back photo; staff review it (UNI-83 Q14, web IdentityVerifySection). */
export function IdentitySection({ onChanged, onStage }: { onChanged?: (status: PassengerIdentityStatusDto) => void; onStage?: (stage: number) => void }) {
  const { t } = useTranslation()
  const [status, setStatus] = useState<PassengerIdentityStatusDto | null>(null)
  const [editing, setEditing] = useState(false)
  const [idNumber, setIdNumber] = useState("")
  const [front, setFront] = useState<PickedPhoto | null>(null)
  const [back, setBack] = useState<PickedPhoto | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(async () => {
    try {
      const next = await getMyIdentityStatus()
      setStatus(next)
      onChanged?.(next)
    } catch {
      setStatus(null)
    }
  }, [onChanged])
  useEffect(() => {
    void load()
  }, [load])

  const review = status?.reviewStatus
  // Where the rider is on the process bar: 0 photos, 1 reading and sending, 2 ready to confirm, 4 verified (UNI-90).
  const verifiedNow = review === "APPROVED" && !editing
  useEffect(() => {
    onStage?.(verifiedNow ? 4 : busy ? 1 : front != null && back != null ? 2 : 0)
  }, [verifiedNow, busy, front, back, onStage])
  const tone: Tone = review === "APPROVED" ? "success" : review === "PENDING" ? "warning" : review === "REJECTED" ? "danger" : "neutral"
  const statusText =
    review === "APPROVED"
      ? t("profile.verifyStatusApproved", { fallback: "Đã duyệt" })
      : review === "PENDING"
        ? t("profile.verifyStatusPending", { fallback: "Đang chờ duyệt" })
        : review === "REJECTED"
          ? t("profile.verifyStatusRejected", { fallback: "Bị từ chối" })
          : t("profile.verifyStatusWaiting", { fallback: "Chưa nộp" })
  const canSubmit = review !== "PENDING" && (review !== "APPROVED" || editing)
  const valid = /^\d{9}$|^\d{12}$/.test(idNumber.trim()) && front != null && back != null

  const submit = async () => {
    if (!front || !back) return
    setBusy(true)
    setError(null)
    try {
      const next = await submitIdentityVerification({ idNumber: idNumber.trim(), photoFront: asUploadFile(front), photoBack: asUploadFile(back) })
      setStatus(next)
      onChanged?.(next)
      setEditing(false)
      setIdNumber("")
      setFront(null)
      setBack(null)
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("common.error", { fallback: "Có lỗi xảy ra" }))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Card style={{ gap: 12 }}>
      <View style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center" }}>
        <Text variant="heading">{t("profile.verifyStatusIdentity", { fallback: "Danh tính" })}</Text>
        <Tag tone={tone} label={statusText} />
      </View>
      {status?.idNumberLast4 ? <Text variant="muted">{`CCCD ••••${status.idNumberLast4}`}</Text> : null}
      {review === "REJECTED" && status?.rejectReason ? <AlertBox kind="error" message={status.rejectReason} /> : null}
      {review === "PENDING" ? <AlertBox kind="info" message={t("profile.verifyIdentityPendingHint", { fallback: "Hồ sơ danh tính đang chờ nhân viên duyệt." })} /> : null}
      {review === "APPROVED" && !editing ? (
        <Button title={t("profile.verifyUpdateIdentity", { fallback: "Cập nhật danh tính" })} onPress={() => setEditing(true)} />
      ) : null}
      {canSubmit ? (
        <View style={{ gap: 12 }}>
          {error ? <AlertBox kind="error" message={error} /> : null}
          <TextField label={t("identity.idNumber", { fallback: "Số CCCD" })} value={idNumber} onChangeText={setIdNumber} keyboardType="number-pad" maxLength={12} />
          <PhotoPicker label={t("identity.photoFront", { fallback: "Ảnh mặt trước" })} name="cccd-front" photo={front} onChange={setFront} />
          <PhotoPicker label={t("identity.photoBack", { fallback: "Ảnh mặt sau" })} name="cccd-back" photo={back} onChange={setBack} />
          <Button kind="primary" title={t("identity.submit", { fallback: "Gửi xác thực" })} onPress={() => void submit()} loading={busy} disabled={!valid} />
        </View>
      ) : null}
    </Card>
  )
}
