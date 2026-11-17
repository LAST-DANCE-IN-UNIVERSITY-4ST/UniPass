import { useCallback, useEffect, useState } from "react"
import { View } from "react-native"
import { AlertBox, Button, Card, Field, FieldList, Segmented, Tag, Text, TextField } from "../../components/ui"
import { ApiError } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { useLocaleSwitch } from "../../lib/i18n/PersistentI18n"
import { getMyIdentityStatus } from "../../services/identityService"
import { getMyProfile, updateMyProfile } from "../../services/passengerProfileService"
import type { PassengerIdentityStatusDto } from "../../types/identity"
import type { PassengerProfileDto, UpdateProfileBody } from "../../types/passengerProfile"

type Gender = "MALE" | "FEMALE" | "OTHER" | "NONE"

/**
 * Profile of a rider who already has an identity, the same as the web's ProfileEditor (UNI-90). The name, the date of birth and the ID
 * number belong to the citizen ID and are shown, not edited (the date of birth can be added once). Phone, gender and language are
 * added, changed or removed here. A rider without an identity is told where to verify it. No server sentence is shown.
 */
export function ProfileEditor() {
  const { t } = useTranslation()
  const { change: setLocale } = useLocaleSwitch()
  const [profile, setProfile] = useState<PassengerProfileDto | null>(null)
  const [identity, setIdentity] = useState<PassengerIdentityStatusDto | null>(null)
  const [loadFailed, setLoadFailed] = useState(false)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [done, setDone] = useState<string | null>(null)
  const [phone, setPhone] = useState("")
  const [gender, setGender] = useState<Gender>("NONE")
  const [language, setLanguage] = useState<"vi" | "en">("vi")
  const [dob, setDob] = useState("")

  const fill = useCallback((loaded: PassengerProfileDto) => {
    setProfile(loaded)
    setPhone("")
    setGender(loaded.gender ?? "NONE")
    setLanguage(loaded.preferredLanguage)
  }, [])

  const load = useCallback(async () => {
    setLoadFailed(false)
    try {
      const [loaded, status] = await Promise.all([getMyProfile(), getMyIdentityStatus().catch(() => null)])
      fill(loaded)
      setIdentity(status)
    } catch {
      setLoadFailed(true)
    } finally {
      setLoading(false)
    }
  }, [fill])

  useEffect(() => {
    void load()
  }, [load])

  const kind = (err: unknown): string => {
    if (err instanceof ApiError && err.status === 409) return t("profile.edit.errLocked", { fallback: "Thông tin này đã được lưu và không thể thay đổi." })
    if (err instanceof ApiError && err.status === 400) return t("profile.edit.errInvalid", { fallback: "Thông tin chưa hợp lệ. Vui lòng kiểm tra lại." })
    return t("profile.edit.saveError", { fallback: "Chưa lưu được thông tin. Vui lòng thử lại." })
  }

  const apply = async (body: UpdateProfileBody, message: string) => {
    setSaving(true)
    setError(null)
    setDone(null)
    try {
      const saved = await updateMyProfile(body)
      fill(saved)
      if (body.preferredLanguage) setLocale(body.preferredLanguage)
      setDone(message)
    } catch (err) {
      setError(kind(err))
    } finally {
      setSaving(false)
    }
  }

  const save = () => {
    if (!profile) return
    const body: UpdateProfileBody = {}
    if (phone.trim()) body.phoneNumber = phone.trim()
    if ((gender === "NONE" ? null : gender) !== profile.gender) body.gender = gender === "NONE" ? "" : gender
    if (language !== profile.preferredLanguage) body.preferredLanguage = language
    if (Object.keys(body).length === 0) {
      setDone(t("profile.edit.nothingChanged", { fallback: "Chưa có thay đổi nào." }))
      return
    }
    void apply(body, t("profile.edit.saved", { fallback: "Đã lưu thông tin." }))
  }

  if (loading) return null
  if (loadFailed) {
    return (
      <Card style={{ gap: 12 }}>
        <Text variant="body">{t("profile.edit.loadFailed", { fallback: "Chưa tải được hồ sơ. Vui lòng thử lại." })}</Text>
        <Button title={t("profile.edit.retry", { fallback: "Tải lại" })} onPress={() => { setLoading(true); void load() }} />
      </Card>
    )
  }
  const hasIdentity = identity !== null && (identity.verifiedEnoughForEntitlement || identity.reviewStatus === "APPROVED" || identity.reviewStatus === "PENDING")
  if (!profile || !hasIdentity) {
    return (
      <Card style={{ gap: 12 }}>
        <Text variant="body">
          {t("profile.edit.needIdentity", {
            fallback: "Chưa có thông tin định danh. Vui lòng xác thực căn cước khi mua vé tại Trang chủ, sau đó quay lại đây để chỉnh sửa thông tin cá nhân.",
          })}
        </Text>
      </Card>
    )
  }

  return (
    <View style={{ gap: 12 }}>
      <Card style={{ gap: 12 }}>
        <Text variant="heading">{t("profile.edit.fromIdTitle", { fallback: "Thông tin theo căn cước" })}</Text>
        <FieldList>
          <Field label={t("profile.fullName", { fallback: "Họ và tên" })}>{profile.fullName}</Field>
          <Field label={t("profile.dateOfBirth", { fallback: "Ngày sinh" })}>{profile.dateOfBirth ?? "—"}</Field>
          <Field label={t("profile.edit.idNumber", { fallback: "Số căn cước" })}>{identity?.idNumberLast4 ? `•••• ${identity.idNumberLast4}` : "—"}</Field>
        </FieldList>
        {identity?.reviewStatus ? <Tag tone={identity.reviewStatus === "APPROVED" ? "success" : "warning"} label={identity.reviewStatus} /> : null}
        {!profile.dateOfBirth ? (
          <View style={{ gap: 8 }}>
            <TextField label={`${t("profile.dateOfBirth", { fallback: "Ngày sinh" })} (YYYY-MM-DD)`} value={dob} onChangeText={setDob} keyboardType="numbers-and-punctuation" maxLength={10} />
            <Button title={t("common.save", { fallback: "Lưu" })} disabled={!/^\d{4}-\d{2}-\d{2}$/.test(dob)} loading={saving} onPress={() => void apply({ dateOfBirth: dob }, t("profile.edit.dobSaved", { fallback: "Đã lưu ngày sinh. Ngày sinh không đổi được sau khi lưu." }))} />
          </View>
        ) : null}
        <Text variant="caption">{t("profile.edit.lockedNote", { fallback: "Họ tên, ngày sinh và số căn cước lấy từ căn cước, không sửa ở đây." })}</Text>
      </Card>

      <Card style={{ gap: 12 }}>
        <Text variant="heading">{t("profile.edit.contactTitle", { fallback: "Thông tin liên hệ" })}</Text>
        {error ? <AlertBox kind="error" message={error} /> : null}
        {done ? <AlertBox kind="success" message={done} /> : null}
        <TextField
          label={t("profile.edit.phone", { fallback: "Số điện thoại" })}
          value={phone}
          onChangeText={(value) => setPhone(value.replace(/\D/g, "").slice(0, 11))}
          keyboardType="phone-pad"
          maxLength={11}
          hint={profile.phoneMasked ? t("profile.edit.phoneCurrent", { fallback: "Đang lưu: {{phone}}. Nhập số mới để đổi.", phone: profile.phoneMasked }) : t("profile.edit.phoneNone", { fallback: "Chưa có số điện thoại." })}
        />
        <Text variant="label">{t("profile.edit.gender", { fallback: "Giới tính" })}</Text>
        <Segmented<Gender>
          value={gender}
          onChange={setGender}
          options={[
            { value: "NONE", label: t("profile.edit.genderPlaceholder", { fallback: "Chưa chọn" }) },
            { value: "MALE", label: t("profile.edit.male", { fallback: "Nam" }) },
            { value: "FEMALE", label: t("profile.edit.female", { fallback: "Nữ" }) },
            { value: "OTHER", label: t("profile.edit.other", { fallback: "Khác" }) },
          ]}
        />
        <Text variant="label">{t("profile.edit.language", { fallback: "Ngôn ngữ" })}</Text>
        <Segmented<"vi" | "en"> value={language} onChange={setLanguage} options={[{ value: "vi", label: "Tiếng Việt" }, { value: "en", label: "English" }]} />
        <Button kind="primary" title={t("common.save", { fallback: "Lưu" })} loading={saving} onPress={save} />
        {profile.phoneMasked ? <Button kind="danger" title={t("profile.edit.deletePhone", { fallback: "Xóa số điện thoại" })} loading={saving} onPress={() => void apply({ phoneNumber: "" }, t("profile.edit.phoneDeleted", { fallback: "Đã xóa số điện thoại." }))} /> : null}
      </Card>
    </View>
  )
}
