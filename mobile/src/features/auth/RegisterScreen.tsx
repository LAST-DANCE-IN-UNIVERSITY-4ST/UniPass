import { Link, useRouter } from "expo-router"
import { useState } from "react"
import { Pressable, View } from "react-native"
import { AlertBox, Button, Text, TextField } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { register, resendRegistrationOtp, verifyRegistration } from "../../services/authService"
import { useAuthStore } from "../../stores/authStore"
import { colors } from "../../theme/tokens"
import { authErrorMessage } from "./lib/authErrorMessage"
import { checkPasswordPolicy } from "./lib/passwordPolicy"
import { AuthShell } from "./AuthShell"
import { OtpStep } from "./OtpStep"
import { PasswordHints } from "./PasswordHints"

const MAX_FIELD_LENGTH = 150
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

/** Emails compare trimmed and case-blind, as the server stores them. */
function sameEmail(a: string, b: string): boolean {
  return a.trim().toLowerCase() === b.trim().toLowerCase()
}

/**
 * Rider sign-up in two steps, the same calls as the web: name, email and password → a code by email → the code with the name
 * activates the account and logs the rider in (srs-01 UP-IAM-18). A staff account is never created here.
 */
export function RegisterScreen() {
  const { t } = useTranslation()
  const router = useRouter()
  const [step, setStep] = useState<"account" | "code">("account")
  const [fullName, setFullName] = useState("")
  const [email, setEmail] = useState("")
  const [password, setPassword] = useState("")
  const [confirm, setConfirm] = useState("")
  const [code, setCode] = useState("")
  const [pending, setPending] = useState<{ fullName: string; email: string } | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [errors, setErrors] = useState<Record<string, string | null>>({})

  const run = async (action: () => Promise<void>): Promise<boolean> => {
    setLoading(true)
    setError(null)
    try {
      await action()
      return true
    } catch (err) {
      setError(authErrorMessage(err, t))
      return false
    } finally {
      setLoading(false)
    }
  }

  const validate = (): boolean => {
    const trimmedName = fullName.trim()
    const trimmedEmail = email.trim()
    const next = {
      fullName: !trimmedName
        ? t("auth.register.fullNameRequired", { fallback: "Vui lòng nhập họ và tên" })
        : trimmedName.length > MAX_FIELD_LENGTH
          ? t("auth.register.fullNameTooLong", { max: MAX_FIELD_LENGTH, fallback: "Tối đa {{max}} ký tự" })
          : null,
      email: !trimmedEmail
        ? t("auth.email.required", { fallback: "Vui lòng nhập email" })
        : !EMAIL_PATTERN.test(trimmedEmail)
          ? t("auth.email.invalid", { fallback: "Email không hợp lệ" })
          : null,
      password: !password
        ? t("auth.password.required", { fallback: "Vui lòng nhập mật khẩu" })
        : checkPasswordPolicy(password).length > 0
          ? t("auth.password.weak", { fallback: "Mật khẩu chưa đạt các điều kiện bên dưới" })
          : null,
      confirm: !confirm
        ? t("auth.password.confirmRequired", { fallback: "Vui lòng nhập lại mật khẩu" })
        : confirm !== password
          ? t("auth.password.mismatch", { fallback: "Mật khẩu nhập lại không khớp" })
          : null,
    }
    setErrors(next)
    return Object.values(next).every((value) => value === null)
  }

  // Step 1. The same email again keeps the first send (the server would answer 409), so only the name is updated (UNI-13 Q80).
  const submitAccount = async () => {
    if (!validate()) return
    await run(async () => {
      const signUp = { fullName: fullName.trim(), email: email.trim() }
      if (pending && sameEmail(signUp.email, pending.email)) {
        setPending({ ...pending, fullName: signUp.fullName })
      } else {
        await register({ ...signUp, password })
        setPending(signUp)
      }
      setCode("")
      setStep("code")
    })
  }

  const submitCode = async () => {
    if (!pending || code.length !== 6) {
      setError(t("auth.otp.required", { fallback: "Vui lòng nhập đủ 6 chữ số" }))
      return
    }
    await run(async () => {
      const user = await verifyRegistration({ email: pending.email, code, fullName: pending.fullName })
      useAuthStore.getState().signedIn(user)
      router.replace("/home")
    })
  }

  return (
    <AuthShell
      title={t("auth.register.title", { fallback: "Đăng ký tài khoản hành khách" })}
      subtitle={t("auth.register.subtitle", { fallback: "Đăng ký bằng email, xác minh bằng mã gửi về hộp thư." })}
    >
      {error && step === "account" ? <AlertBox kind="error" message={error} /> : null}
      {step === "account" ? (
        <>
          <TextField label={t("auth.register.fullNameLabel", { fallback: "Họ và tên" })} value={fullName} onChangeText={setFullName} error={errors.fullName} autoComplete="name" maxLength={MAX_FIELD_LENGTH} />
          <TextField
            label={t("auth.register.emailLabel", { fallback: "Email" })}
            value={email}
            onChangeText={setEmail}
            error={errors.email}
            keyboardType="email-address"
            autoCapitalize="none"
            autoComplete="email"
            maxLength={MAX_FIELD_LENGTH}
          />
          <TextField label={t("auth.register.passwordLabel", { fallback: "Mật khẩu" })} value={password} onChangeText={setPassword} error={errors.password} secureTextEntry autoCapitalize="none" autoComplete="new-password" />
          <PasswordHints password={password} />
          <TextField label={t("auth.register.confirmPasswordLabel", { fallback: "Nhập lại mật khẩu" })} value={confirm} onChangeText={setConfirm} error={errors.confirm} secureTextEntry autoCapitalize="none" autoComplete="new-password" />
          <Button kind="primary" loading={loading} title={t("auth.register.sendCode", { fallback: "Gửi mã xác thực" })} onPress={() => void submitAccount()} />
        </>
      ) : (
        <>
          <AlertBox kind="info" message={t("auth.register.codeSent", { email: pending?.email ?? "", fallback: "Mã 6 chữ số đã được gửi tới {{email}}." })} />
          <OtpStep
            code={code}
            onCode={setCode}
            error={error}
            resending={loading}
            onResend={() => {
              if (pending) void run(() => resendRegistrationOtp({ email: pending.email }))
            }}
          />
          <Button kind="primary" loading={loading} title={t("auth.register.verify", { fallback: "Xác minh và tạo tài khoản" })} onPress={() => void submitCode()} />
          <Button
            kind="link"
            title={t("auth.register.changeEmail", { fallback: "Quay lại sửa email" })}
            onPress={() => {
              setError(null)
              setStep("account")
            }}
          />
        </>
      )}
      <View style={{ alignItems: "center", gap: 4 }}>
        <Text variant="muted">{t("auth.register.haveAccount", { fallback: "Đã có tài khoản?" })}</Text>
        <Link href="/login" asChild>
          <Pressable accessibilityRole="link" hitSlop={8}>
            <Text variant="body" color={colors.primary} style={{ fontWeight: "700" }}>
              {t("auth.login.submit", { fallback: "Đăng nhập" })}
            </Text>
          </Pressable>
        </Link>
      </View>
    </AuthShell>
  )
}
