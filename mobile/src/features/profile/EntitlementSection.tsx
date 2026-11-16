import { useCallback, useEffect, useState } from "react"
import { View } from "react-native"
import { AlertBox, Button, Card, Segmented, Tag, Text, TextField, type Tone } from "../../components/ui"
import { ApiError } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { listEntitlementTypes, listMyEntitlements, submitEntitlementApplication } from "../../services/entitlementService"
import { useAuthStore } from "../../stores/authStore"
import type { EntitlementApplicationDto, EntitlementTypeDto } from "../../types/entitlement"
import { PhotoPicker } from "./PhotoPicker"
import { asUploadFile, type PickedPhoto } from "./pickPhoto"

function toneOf(status: string): Tone {
  return status === "APPROVED" ? "success" : status === "PENDING" ? "warning" : status === "REJECTED" ? "danger" : "neutral"
}

/** Concession application: pick the type, fill the person's data, attach the proof photo; staff review it (UNI-83 Q14, web EntitlementApplyForm). */
export function EntitlementSection({ identityApproved, onPendingChange }: { identityApproved: boolean; onPendingChange?: (pendingApplicationId: string | null) => void }) {
  const { t } = useTranslation()
  const user = useAuthStore((state) => state.user)
  const [types, setTypes] = useState<EntitlementTypeDto[]>([])
  const [mine, setMine] = useState<EntitlementApplicationDto[]>([])
  const [code, setCode] = useState<string>("")
  const [fullName, setFullName] = useState(user?.fullName ?? "")
  const [dateOfBirth, setDateOfBirth] = useState("")
  const [phone, setPhone] = useState("")
  const [issuerName, setIssuerName] = useState("")
  const [issuerReference, setIssuerReference] = useState("")
  const [evidence, setEvidence] = useState<PickedPhoto | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(async () => {
    try {
      const [typeRows, mineRows] = await Promise.all([listEntitlementTypes(), listMyEntitlements()])
      setTypes(typeRows)
      setMine(mineRows)
      setCode((current) => current || typeRows[0]?.entitlementCode || "")
    } catch {
      setError(t("common.error", { fallback: "Có lỗi xảy ra" }))
    }
  }, [t])
  useEffect(() => {
    void load()
  }, [load])

  const pending = mine.find((row) => row.approvalStatus === "PENDING")
  const pendingId = pending?.passengerEntitlementId ?? null
  useEffect(() => {
    onPendingChange?.(pendingId)
  }, [pendingId, onPendingChange])
  const valid = code !== "" && fullName.trim() !== "" && /^\d{4}-\d{2}-\d{2}$/.test(dateOfBirth) && /^\d{9,11}$/.test(phone.trim()) && evidence != null

  const submit = async () => {
    if (!evidence) return
    setBusy(true)
    setError(null)
    try {
      await submitEntitlementApplication({
        entitlementCode: code,
        fullName: fullName.trim(),
        dateOfBirth,
        phoneNumber: phone.trim(),
        issuerName: issuerName.trim() || undefined,
        issuerReference: issuerReference.trim() || undefined,
        photoEvidence: asUploadFile(evidence),
      })
      setEvidence(null)
      setIssuerName("")
      setIssuerReference("")
      await load()
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("common.error", { fallback: "Có lỗi xảy ra" }))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Card style={{ gap: 12 }}>
      <Text variant="heading">{t("entitlement.applyTitle", { fallback: "Miễn giảm / ưu tiên" })}</Text>
      {mine.map((row) => (
        <View key={row.passengerEntitlementId} style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center" }}>
          <Text variant="body">{row.entitlementCode}</Text>
          <Tag tone={toneOf(row.approvalStatus)} label={row.approvalStatus === "APPROVED" ? t("profile.verifyStatusApproved", { fallback: "Đã duyệt" }) : row.approvalStatus === "PENDING" ? t("profile.verifyStatusPending", { fallback: "Đang chờ duyệt" }) : row.approvalStatus === "REJECTED" ? t("profile.verifyStatusRejected", { fallback: "Bị từ chối" }) : row.approvalStatus} />
        </View>
      ))}
      {mine.find((row) => row.approvalStatus === "REJECTED" && row.rejectReason) ? (
        <AlertBox kind="error" message={mine.find((row) => row.approvalStatus === "REJECTED")?.rejectReason ?? ""} />
      ) : null}
      {!identityApproved ? (
        <AlertBox kind="warning" message={t("entitlement.lockedHint", { fallback: "Hoàn tất xác thực CCCD và chờ duyệt rồi mới nộp miễn giảm." })} />
      ) : pending ? (
        <AlertBox kind="info" message={t("entitlement.pendingLockHint", { code: pending.entitlementCode, fallback: "Đối tượng: {{code}}. Đang chờ duyệt, chưa nộp thêm được." })} />
      ) : (
        <View style={{ gap: 12 }}>
          {error ? <AlertBox kind="error" message={error} /> : null}
          <Text variant="label">{t("entitlement.type", { fallback: "Đối tượng" })}</Text>
          <Segmented<string> value={code} onChange={setCode} options={types.map((type) => ({ value: type.entitlementCode, label: type.entitlementName }))} />
          <TextField label={t("entitlement.fullName", { fallback: "Họ và tên" })} value={fullName} onChangeText={setFullName} />
          <TextField label={`${t("entitlement.dateOfBirth", { fallback: "Ngày sinh" })} (YYYY-MM-DD)`} value={dateOfBirth} onChangeText={setDateOfBirth} keyboardType="numbers-and-punctuation" maxLength={10} />
          <TextField label={t("mobile.phoneNumber", { fallback: "Số điện thoại" })} value={phone} onChangeText={setPhone} keyboardType="phone-pad" maxLength={11} />
          <TextField label={t("entitlement.issuingAuthority", { fallback: "Cơ quan cấp" })} value={issuerName} onChangeText={setIssuerName} />
          <TextField label={t("entitlement.issuerReference", { fallback: "Mã / số giấy tờ" })} value={issuerReference} onChangeText={setIssuerReference} />
          <PhotoPicker label={t("mobile.photoEvidence", { fallback: "Ảnh giấy tờ chứng minh" })} name="evidence" photo={evidence} onChange={setEvidence} />
          <Button kind="primary" title={t("entitlement.submit", { fallback: "Gửi hồ sơ" })} onPress={() => void submit()} loading={busy} disabled={!valid} />
        </View>
      )}
    </Card>
  )
}
