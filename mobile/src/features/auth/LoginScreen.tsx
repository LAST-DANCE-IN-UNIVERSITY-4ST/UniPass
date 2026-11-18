import { Link, useRouter } from "expo-router"
import { useState } from "react"
import { Pressable, View } from "react-native"
import { AlertBox, Button, Text, TextField } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { login } from "../../services/authService"
import { useAuthStore } from "../../stores/authStore"
import { colors } from "../../theme/tokens"
import { authErrorMessage } from "./lib/authErrorMessage"
import { AuthShell } from "./AuthShell"

/** Email is at most 150 characters (`LoginRequest.java`). */
const MAX_EMAIL_LENGTH = 150
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

/**
 * Login for a rider (the same `POST /auth/login` as the web). A staff account would be asked for an emailed code; staff work on
 * the web, so the app tells them so and starts no session (UNI-83 Q14).
 */
export function LoginScreen() {
  const { t } = useTranslation()
  const router = useRouter()
  const notice = useAuthStore((state) => state.notice)
  const [email, setEmail] = useState("")
  const [password, setPassword] = useState("")
  const [showPassword, setShowPassword] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [emailError, setEmailError] = useState<string | null>(null)
  const [passwordError, setPasswordError] = useState<string | null>(null)

  const submit = async () => {
    const trimmed = email.trim()
    const nextEmailError = !trimmed
      ? t("auth.email.required", { fallback: "Vui lòng nhập email" })
      : trimmed.length > MAX_EMAIL_LENGTH
        ? t("auth.email.tooLong", { fallback: "Email tối đa 150 ký tự" })
        : !EMAIL_PATTERN.test(trimmed)
          ? t("auth.email.invalid", { fallback: "Email không hợp lệ" })
          : null
    const nextPasswordError = password ? null : t("auth.password.required", { fallback: "Vui lòng nhập mật khẩu" })
    setEmailError(nextEmailError)
    setPasswordError(nextPasswordError)
    if (nextEmailError || nextPasswordError) return

    setLoading(true)
    setError(null)
    useAuthStore.getState().consumeNotice()
    try {
      const response = await login({ email: trimmed, password })
      if (response.otpRequired || !response.user) {
        setError(t("mobile.staffBody", { fallback: "Tài khoản nhân viên làm việc trên trang web UniPass." }))
        return
      }
      useAuthStore.getState().signedIn(response.user)
      router.replace(response.user.mustChangePassword ? "/change-password" : "/home")
    } catch (err) {
      setError(authErrorMessage(err, t))
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthShell
      title={t("auth.login.systemTitle", { fallback: "Đăng nhập" })}
      subtitle={t("auth.login.systemSubtitle", { fallback: "Vui lòng đăng nhập để tiếp tục sử dụng hệ thống vé liên thông." })}
    >
      {notice === "SESSION_ENDED" ? (
        <AlertBox
          kind="warning"
          message={t("auth.session.ended", {
            fallback: "Phiên đăng nhập đã hết hạn hoặc tài khoản đã đăng nhập ở nơi khác. Vui lòng đăng nhập lại.",
          })}
        />
      ) : null}
      {error ? <AlertBox kind="error" message={error} /> : null}
      <TextField
        label={t("auth.login.emailLabel", { fallback: "Email" })}
        value={email}
        onChangeText={setEmail}
        error={emailError}
        placeholder={t("auth.email.placeholder", { fallback: "ten@vidu.vn" })}
        keyboardType="email-address"
        autoCapitalize="none"
        autoComplete="email"
        textContentType="emailAddress"
        maxLength={MAX_EMAIL_LENGTH}
      />
      <View>
        <TextField
          label={t("auth.login.passwordLabel", { fallback: "Mật khẩu" })}
          value={password}
          onChangeText={setPassword}
          error={passwordError}
          placeholder={t("auth.login.passwordPlaceholder", { fallback: "Nhập mật khẩu của bạn" })}
          secureTextEntry={!showPassword}
          autoCapitalize="none"
          autoComplete="current-password"
          textContentType="password"
          onSubmitEditing={() => void submit()}
        />
        <Pressable accessibilityRole="button" hitSlop={8} onPress={() => setShowPassword((shown) => !shown)} style={{ alignSelf: "flex-end", marginTop: 6 }}>
          <Text variant="caption" color={colors.info}>
            {showPassword ? t("mobile.hidePassword", { fallback: "Ẩn mật khẩu" }) : t("mobile.showPassword", { fallback: "Hiện mật khẩu" })}
          </Text>
        </Pressable>
      </View>
      <Link href="/forgot-password" asChild>
        <Pressable accessibilityRole="link" hitSlop={8}>
          <Text variant="body" color={colors.info}>
            {t("auth.login.forgotPassword", { fallback: "Quên mật khẩu?" })}
          </Text>
        </Pressable>
      </Link>
      <Button
        kind="primary"
        loading={loading}
        title={loading ? t("auth.login.submitting", { fallback: "Đang đăng nhập..." }) : t("auth.login.submit", { fallback: "Đăng nhập" })}
        onPress={() => void submit()}
      />
      <View style={{ alignItems: "center", gap: 4 }}>
        <Text variant="muted">{t("auth.login.noAccount", { fallback: "Hành khách chưa có tài khoản?" })}</Text>
        <Link href="/register" asChild>
          <Pressable accessibilityRole="link" hitSlop={8}>
            <Text variant="body" color={colors.primary} style={{ fontWeight: "700" }}>
              {t("auth.login.registerNow", { fallback: "Đăng ký tài khoản hành khách" })}
            </Text>
          </Pressable>
        </Link>
      </View>
    </AuthShell>
  )
}
