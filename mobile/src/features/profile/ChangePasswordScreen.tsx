import { useRouter } from "expo-router"
import { useState } from "react"
import { ScrollView } from "react-native"
import { useSafeAreaInsets } from "react-native-safe-area-context"
import { AlertBox, Button, Card, Text, TextField } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { PasswordHints } from "../auth/PasswordHints"
import { authErrorMessage } from "../auth/lib/authErrorMessage"
import { checkPasswordPolicy } from "../auth/lib/passwordPolicy"
import { changePassword, getCurrentUser } from "../../services/authService"
import { useAuthStore } from "../../stores/authStore"
import { colors } from "../../theme/tokens"

/** Change the password while signed in; required first when the server sets mustChangePassword (UP-IAM-23, 27; UNI-14 Q19). */
export function ChangePasswordScreen() {
  const { t } = useTranslation()
  const router = useRouter()
  const insets = useSafeAreaInsets()
  const mustChange = useAuthStore((state) => state.status === "passwordChangeRequired")
  const [current, setCurrent] = useState("")
  const [next, setNext] = useState("")
  const [again, setAgain] = useState("")
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  const problem =
    next !== "" && checkPasswordPolicy(next).length > 0
      ? t("auth.password.weak", { fallback: "Mật khẩu chưa đạt các điều kiện bên dưới" })
      : next !== "" && next === current
        ? t("auth.changePassword.sameAsCurrent", { fallback: "Mật khẩu mới phải khác mật khẩu hiện tại" })
        : again !== "" && again !== next
          ? t("auth.password.mismatch", { fallback: "Mật khẩu nhập lại không khớp" })
          : null
  const ready = current !== "" && next !== "" && again === next && problem === null

  const submit = async () => {
    setBusy(true)
    setError(null)
    try {
      await changePassword({ currentPassword: current, newPassword: next })
      const user = await getCurrentUser()
      useAuthStore.getState().signedIn(user)
      router.replace("/home")
    } catch (err) {
      setError(authErrorMessage(err, t))
    } finally {
      setBusy(false)
    }
  }

  return (
    <ScrollView style={{ flex: 1, backgroundColor: colors.page }} contentContainerStyle={{ padding: 16, paddingTop: insets.top + 16, paddingBottom: insets.bottom + 24, gap: 12 }} keyboardShouldPersistTaps="handled">
      <Text variant="title">{t("auth.changePassword.title", { fallback: "Đổi mật khẩu" })}</Text>
      {mustChange ? <AlertBox kind="warning" message={t("auth.changePassword.required", { fallback: "Bạn cần đổi mật khẩu trước khi dùng chức năng khác." })} /> : null}
      {error ? <AlertBox kind="error" message={error} /> : null}
      <Card style={{ gap: 12 }}>
        <TextField label={t("auth.changePassword.currentLabel", { fallback: "Mật khẩu hiện tại" })} value={current} onChangeText={setCurrent} secureTextEntry autoCapitalize="none" autoComplete="current-password" />
        <TextField label={t("auth.changePassword.newLabel", { fallback: "Mật khẩu mới" })} value={next} onChangeText={setNext} secureTextEntry autoCapitalize="none" autoComplete="new-password" />
        <PasswordHints password={next} />
        <TextField label={t("auth.changePassword.confirmLabel", { fallback: "Nhập lại mật khẩu mới" })} value={again} onChangeText={setAgain} secureTextEntry autoCapitalize="none" autoComplete="new-password" error={problem} />
        <Button kind="primary" title={t("auth.changePassword.submit", { fallback: "Đổi mật khẩu" })} onPress={() => void submit()} loading={busy} disabled={!ready} />
      </Card>
      {mustChange ? null : <Button kind="link" title={t("profile.backToProfile", { fallback: "Quay lại hồ sơ" })} onPress={() => router.back()} />}
    </ScrollView>
  )
}
