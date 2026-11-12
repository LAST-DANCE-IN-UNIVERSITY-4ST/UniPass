import { useRouter } from "expo-router"
import { useState } from "react"
import { AlertBox, Button, TextField } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { requestPasswordReset, resetPassword, verifyPasswordResetOtp } from "../../services/authService"
import { authErrorMessage } from "./lib/authErrorMessage"
import { checkPasswordPolicy } from "./lib/passwordPolicy"
import { AuthShell } from "./AuthShell"
import { OtpStep } from "./OtpStep"
import { PasswordHints } from "./PasswordHints"

type Step = "email" | "code" | "reset" | "done"
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

/** Forgot password in three steps, the same calls as the web: email → code (checked, not used) → new password (UNI-13 Q79). */
export function ForgotPasswordScreen() {
  const { t } = useTranslation()
  const router = useRouter()
  const [step, setStep] = useState<Step>("email")
  const [email, setEmail] = useState("")
  const [code, setCode] = useState("")
  const [password, setPassword] = useState("")
  const [confirm, setConfirm] = useState("")
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [fieldError, setFieldError] = useState<string | null>(null)

  const run = async (action: () => Promise<void>): Promise<void> => {
    setLoading(true)
    setError(null)
    try {
      await action()
    } catch (err) {
      setError(authErrorMessage(err, t))
    } finally {
      setLoading(false)
    }
  }

  const sendCode = async () => {
    const trimmed = email.trim()
    if (!EMAIL_PATTERN.test(trimmed)) {
      setFieldError(t("auth.email.invalid", { fallback: "Email không hợp lệ" }))
      return
    }
    setFieldError(null)
    await run(async () => {
      await requestPasswordReset({ email: trimmed })
      setCode("")
      setStep("code")
    })
  }

  const checkCode = async () => {
    if (code.length !== 6) {
      setError(t("auth.otp.required", { fallback: "Vui lòng nhập đủ 6 chữ số" }))
      return
    }
    await run(async () => {
      await verifyPasswordResetOtp({ email: email.trim(), code })
      setStep("reset")
    })
  }

  const submitReset = async () => {
    if (checkPasswordPolicy(password).length > 0) {
      setFieldError(t("auth.password.weak", { fallback: "Mật khẩu chưa đạt các điều kiện bên dưới" }))
      return
    }
    if (confirm !== password) {
      setFieldError(t("auth.password.mismatch", { fallback: "Mật khẩu nhập lại không khớp" }))
      return
    }
    setFieldError(null)
    await run(async () => {
      await resetPassword({ email: email.trim(), code, newPassword: password })
      setStep("done")
    })
  }

  return (
    <AuthShell title={t("auth.forgotPassword.modalTitle", { fallback: "Khôi phục mật khẩu" })}>
      {error && step !== "code" ? <AlertBox kind="error" message={error} /> : null}
      {step === "email" ? (
        <>
          <TextField
            label={t("auth.forgotPassword.emailLabel", { fallback: "Email tài khoản" })}
            value={email}
            onChangeText={setEmail}
            error={fieldError}
            keyboardType="email-address"
            autoCapitalize="none"
            autoComplete="email"
          />
          <Button kind="primary" loading={loading} title={t("auth.forgotPassword.sendOtp", { fallback: "Gửi mã xác thực" })} onPress={() => void sendCode()} />
        </>
      ) : null}
      {step === "code" ? (
        <>
          <AlertBox kind="info" message={t("auth.forgotPassword.codeSentNeutral", { fallback: "Nếu email đã đăng ký, mã 6 chữ số đã được gửi tới hộp thư đó." })} />
          <OtpStep code={code} onCode={setCode} error={error} resending={loading} onResend={() => void run(() => requestPasswordReset({ email: email.trim() }))} />
          <Button kind="primary" loading={loading} title={t("auth.forgotPassword.verifyOtp", { fallback: "Kiểm tra mã" })} onPress={() => void checkCode()} />
          <Button kind="link" title={t("auth.forgotPassword.changeEmail", { fallback: "Dùng email khác" })} onPress={() => setStep("email")} />
        </>
      ) : null}
      {step === "reset" ? (
        <>
          <TextField label={t("auth.forgotPassword.newPasswordLabel", { fallback: "Mật khẩu mới" })} value={password} onChangeText={setPassword} error={fieldError} secureTextEntry autoCapitalize="none" autoComplete="new-password" />
          <PasswordHints password={password} />
          <TextField label={t("auth.forgotPassword.confirmPasswordLabel", { fallback: "Nhập lại mật khẩu mới" })} value={confirm} onChangeText={setConfirm} secureTextEntry autoCapitalize="none" autoComplete="new-password" />
          <Button kind="primary" loading={loading} title={t("auth.forgotPassword.submitReset", { fallback: "Đổi mật khẩu" })} onPress={() => void submitReset()} />
        </>
      ) : null}
      {step === "done" ? (
        <>
          <AlertBox kind="success" message={t("auth.forgotPassword.successMessage", { fallback: "Đã đặt lại mật khẩu. Bạn có thể đăng nhập bằng mật khẩu mới." })} />
          <Button kind="primary" title={t("auth.login.submit", { fallback: "Đăng nhập" })} onPress={() => router.replace("/login")} />
        </>
      ) : null}
      {step !== "done" ? <Button kind="link" title={t("auth.login.submit", { fallback: "Đăng nhập" })} onPress={() => router.replace("/login")} /> : null}
    </AuthShell>
  )
}
