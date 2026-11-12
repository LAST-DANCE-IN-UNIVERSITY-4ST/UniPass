import { useRouter } from "expo-router"
import { useState } from "react"
import { View } from "react-native"
import { AlertBox, Button, Card, Field, FieldList, Screen, Segmented, Tag, Text } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { useLocaleSwitch } from "../../lib/i18n/PersistentI18n"
import { logout } from "../../services/authService"
import { useAuthStore } from "../../stores/authStore"
import { resetCsrfToken } from "../../lib/api/apiClient"
import { EntitlementSection } from "./EntitlementSection"
import { IdentitySection } from "./IdentitySection"

/** The rider's profile: account data, language, identity and concession applications, change password and logout (UNI-83 Q14). */
export function ProfileScreen() {
  const { t } = useTranslation()
  const { locale, change: setLocale } = useLocaleSwitch()
  const router = useRouter()
  const user = useAuthStore((state) => state.user)
  const [identityApproved, setIdentityApproved] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  if (!user) return null

  // Logout deletes the server session first; the app forgets the user only after the server confirms.
  const signOut = async () => {
    setBusy(true)
    setError(null)
    try {
      await logout()
      resetCsrfToken()
      useAuthStore.getState().anonymous()
      router.replace("/login")
    } catch {
      setError(t("common.error", { fallback: "Có lỗi xảy ra" }))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Screen title={t("nav.profile", { fallback: "Hồ sơ cá nhân" })} subtitle={user.fullName || user.email} icon="user">
      {error ? <AlertBox kind="error" message={error} /> : null}
      <Card style={{ gap: 12 }}>
        <View style={{ flexDirection: "row", gap: 8, flexWrap: "wrap" }}>
          <Tag tone="info" label={t("layout.userTypePassenger", { fallback: "Hành khách" })} />
          <Tag tone="success" label={t("profile.activeStatus", { fallback: "Tài khoản hoạt động" })} />
        </View>
        <FieldList>
          <Field label={t("profile.fullName", { fallback: "Họ và tên" })}>{user.fullName || "—"}</Field>
          <Field label={t("profile.email", { fallback: "Email đăng ký" })}>{user.email}</Field>
        </FieldList>
      </Card>
      <Card style={{ gap: 8 }}>
        <Text variant="label">{t("common.chooseLanguage", { fallback: "Chọn ngôn ngữ" })}</Text>
        <Segmented<"vi" | "en"> value={locale === "en" ? "en" : "vi"} onChange={setLocale} options={[{ value: "vi", label: "Tiếng Việt" }, { value: "en", label: "English" }]} />
      </Card>
      <IdentitySection onChanged={(status) => setIdentityApproved(status.reviewStatus === "APPROVED")} />
      <EntitlementSection identityApproved={identityApproved} />
      <Button icon="lock" title={t("auth.changePassword.title", { fallback: "Đổi mật khẩu" })} onPress={() => router.push("/change-password")} />
      <Button kind="danger" icon="logout" title={t("auth.logout", { fallback: "Đăng xuất" })} onPress={() => void signOut()} loading={busy} />
    </Screen>
  )
}
