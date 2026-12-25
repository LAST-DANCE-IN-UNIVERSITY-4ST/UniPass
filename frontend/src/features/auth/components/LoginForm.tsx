"use client"

import React, { useState } from "react"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { Alert, Button, Form, Input, message } from "antd"
import { ArrowRightOutlined, LockOutlined, MailOutlined } from "@ant-design/icons"
import { LanguageSwitcher } from "../../../components/LanguageSwitcher"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { login, resendLoginOtp } from "../../../services/authService"
import { useAuthStore } from "../../../stores/authStore"
import { PolicyLink } from "../../policy/components/PolicyLink"
import type { CurrentUser } from "../../../types/auth"
import { authErrorMessage, serverErrorCode } from "../lib/authErrorMessage"
import { demoPassengerAccounts, type DemoPassengerAccount } from "../lib/demoPassengers"
import { demoStaffGroups, type DemoStaffGroup } from "../lib/demoStaffEmails"
import { landingFor } from "../lib/destination"
import { ForgotPasswordModal } from "./ForgotPasswordModal"
import { StaffOtpModal } from "./StaffOtpModal"

interface LoginValues {
  email: string
  password: string
}

/** Email is at most 150 characters (`LoginRequest.java`). */
const MAX_EMAIL_LENGTH = 150

/**
 * One login form for staff and passengers; the server decides by the account the email belongs to
 * (srs-01 UP-IAM-26; UNI-14 SPECS §1.2, Q12 (a)). Staff continue in `StaffOtpModal` (UP-IAM-21).
 */
export function LoginForm() {
  const { t } = useTranslation()
  const router = useRouter()
  const notice = useAuthStore((s) => s.notice)
  const [form] = Form.useForm<LoginValues>()
  const [messageApi, messageHolder] = message.useMessage()

  const [loading, setLoading] = useState<boolean>(false)
  const [error, setError] = useState<string | null>(null)
  // Email whose staff login code is waiting, shown in the code step (SPECS §1.3 mục 11, 12a).
  const [pendingOtpEmail, setPendingOtpEmail] = useState<string | null>(null)
  const [otpOpen, setOtpOpen] = useState<boolean>(false)
  const [forgotOpen, setForgotOpen] = useState<boolean>(false)
  const [forgotEmail, setForgotEmail] = useState<string>("")
  const [demoGroups] = useState<DemoStaffGroup[]>(() => demoStaffGroups(process.env.NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN))
  const demoPassword = process.env.NEXT_PUBLIC_DEMO_STAFF_PASSWORD ?? ""
  const [demoPassengers] = useState<DemoPassengerAccount[]>(() =>
    demoPassengerAccounts(process.env.NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN),
  )

  // Marks the session as started and leaves for the user's landing page (SPECS §1.4 mục 16).
  const enter = (user: CurrentUser) => {
    setOtpOpen(false)
    setPendingOtpEmail(null)
    useAuthStore.getState().signedIn(user)
    router.replace(landingFor(user))
  }

  // Opens the code step for a staff email whose LOGIN code is waiting (SPECS §1.3 mục 11, 12a).
  const askForCode = (email: string) => {
    setPendingOtpEmail(email)
    setOtpOpen(true)
  }

  // Login again while a code waits: the password was right, so ask for a new code with the email only and open
  // the code step. Inside the resend wait the server sends nothing and the earlier code stays valid (Q24, Q64b).
  const resendAndAskForCode = async (email: string) => {
    try {
      await resendLoginOtp({ email })
      askForCode(email)
    } catch (err) {
      setError(authErrorMessage(err, t))
    }
  }

  const submit = async (values: LoginValues) => {
    const email = values.email.trim()
    setLoading(true)
    setError(null)
    useAuthStore.getState().consumeNotice()
    try {
      const response = await login({ email, password: values.password })
      // Staff: code emailed, no session yet. Passenger: session started, user returned (SPECS §1.2 mục 7).
      if (response.otpRequired) {
        askForCode(email)
      } else if (response.user) {
        enter(response.user)
      } else {
        setError(t("auth.errors.generic", { fallback: "Có lỗi xảy ra. Vui lòng thử lại." }))
      }
    } catch (err) {
      if (serverErrorCode(err) === "OTP_RESEND_TOO_SOON") {
        await resendAndAskForCode(email)
      } else {
        setError(authErrorMessage(err, t))
      }
    } finally {
      setLoading(false)
    }
  }

  // One click: fill the form and submit it. With no demo password configured, only the email is filled.
  const quickLogin = (email: string) => {
    form.setFieldsValue({ email, password: demoPassword })
    if (demoPassword) form.submit()
  }

  const openForgotPassword = () => {
    const typed: unknown = form.getFieldValue("email")
    setForgotEmail(typeof typed === "string" ? typed.trim() : "")
    setForgotOpen(true)
  }

  return (
    <div className="w-full h-full flex flex-col justify-between">
      {messageHolder}
      <div className="flex justify-end mb-2 shrink-0">
        <LanguageSwitcher />
      </div>

      <div className="w-full max-w-md mx-auto my-auto py-2">
        <div className="mb-5">
          <h1 className="text-2xl sm:text-3xl font-bold text-primary tracking-tight m-0">
            {t("auth.login.systemTitle", { fallback: "Đăng nhập" })}
          </h1>
          <p className="text-sm text-text-muted mt-1.5 mb-0">
            {t("auth.login.systemSubtitle", {
              fallback: "Đăng nhập để tiếp tục sử dụng hệ thống vé liên thông.",
            })}
          </p>
        </div>

        {notice === "SESSION_ENDED" && (
          <Alert
            type="warning"
            showIcon
            closable={{ onClose: () => useAuthStore.getState().consumeNotice() }}
            title={t("auth.session.ended", {
              fallback:
                "Phiên đăng nhập đã hết hạn hoặc tài khoản đã đăng nhập ở nơi khác. Vui lòng đăng nhập lại.",
            })}
            className="mb-4"
          />
        )}

        {error && <Alert type="error" showIcon title={error} className="mb-4" />}

        <Form<LoginValues> form={form} layout="vertical" onFinish={submit} requiredMark={false}>
          <Form.Item
            name="email"
            label={t("auth.login.emailLabel", { fallback: "Email" })}
            rules={[
              { required: true, whitespace: true, message: t("auth.email.required", { fallback: "Nhập email" }) },
              { max: MAX_EMAIL_LENGTH, message: t("auth.email.tooLong", { fallback: "Email tối đa 150 ký tự" }) },
            ]}
            className="mb-3"
          >
            <Input
              size="large"
              type="email"
              inputMode="email"
              prefix={<MailOutlined className="text-text-muted" aria-hidden />}
              placeholder={t("auth.email.placeholder", { fallback: "ten@vidu.vn" })}
              autoComplete="username"
              className="min-h-12"
            />
          </Form.Item>

          <Form.Item
            name="password"
            label={t("auth.login.passwordLabel", { fallback: "Mật khẩu" })}
            rules={[{ required: true, message: t("auth.password.required", { fallback: "Nhập mật khẩu" }) }]}
            className="mb-2"
          >
            <Input.Password
              size="large"
              prefix={<LockOutlined className="text-text-muted" aria-hidden />}
              placeholder={t("auth.login.passwordPlaceholder", { fallback: "Mật khẩu của bạn" })}
              autoComplete="current-password"
              className="min-h-12"
            />
          </Form.Item>

          <div className="flex justify-end mb-3">
            <Button type="link" onClick={openForgotPassword} className="px-0 min-h-12">
              {t("auth.login.forgotPassword", { fallback: "Quên mật khẩu?" })}
            </Button>
          </div>

          <Button
            type="primary"
            htmlType="submit"
            size="large"
            block
            loading={loading}
            icon={<ArrowRightOutlined aria-hidden />}
            iconPlacement="end"
            className="min-h-12 font-medium"
          >
            {loading
              ? t("auth.login.submitting", { fallback: "Đang đăng nhập..." })
              : t("auth.login.submit", { fallback: "Đăng nhập" })}
          </Button>
        </Form>

        <p className="text-sm text-text-muted text-center mt-4 mb-0">
          {t("auth.login.noAccount", { fallback: "Hành khách chưa có tài khoản?" })}{" "}
          <Link href="/register" className="inline-flex items-center min-h-12 font-medium text-primary hover:text-primary-hover">
            {t("auth.login.registerNow", { fallback: "Đăng ký tài khoản hành khách" })}
          </Link>
        </p>
        <PolicyLink />

        {demoGroups.length > 0 && (
          <details className="mt-2 pt-2 border-t border-border group">
            <summary className="flex items-center justify-between min-h-12 text-sm text-text-muted hover:text-primary cursor-pointer select-none">
              <span>{t("auth.login.seedAccountsTitle", { fallback: "Tài khoản thử nghiệm" })}</span>
              <span className="text-xs group-open:rotate-180 transition-transform" aria-hidden>
                ▼
              </span>
            </summary>
            <div className="mt-1 space-y-2">
              {demoGroups.map((group) => (
                <div key={group.org}>
                  <p className="text-xs font-semibold text-text-muted mb-1 mt-0">{group.org}</p>
                  <div className="flex flex-wrap gap-1.5">
                    {group.accounts.map((account) => (
                      <button
                        key={account.email}
                        type="button"
                        onClick={() => form.setFieldsValue({ email: account.email, password: demoPassword })}
                        className="text-xs px-2 py-1 rounded bg-surface-muted hover:bg-primary-soft text-text hover:text-primary border border-border cursor-pointer transition-colors"
                        title={account.email}
                      >
                        {account.role}
                      </button>
                    ))}
                  </div>
                </div>
              ))}
              <div>
                <p className="text-xs font-semibold text-text-muted mb-1 mt-0">
                  {t("auth.login.demoPassengersTitle", { fallback: "Hành khách" })}
                </p>
                <div className="flex flex-wrap gap-1.5">
                  {demoPassengers.map((account) => (
                    <button
                      key={account.email}
                      type="button"
                      onClick={() => quickLogin(account.email)}
                      disabled={loading}
                      className="text-xs px-2 py-1 rounded bg-surface-muted hover:bg-primary-soft text-text hover:text-primary border border-border cursor-pointer transition-colors"
                      title={account.email}
                    >
                      {t(`auth.login.demoPassengers.${account.key}`, { fallback: account.fallback })}
                    </button>
                  ))}
                </div>
              </div>
            </div>
          </details>
        )}
      </div>

      <footer className="w-full text-center mt-3 pt-2 shrink-0 text-xs text-text-muted border-t border-border">
        <p className="m-0 font-medium">
          {t("auth.login.footer", {
            fallback: "© 2026 - Sở Giao thông Vận tải Hà Nội • Trung tâm Quản lý và Điều hành giao thông thành phố Hà Nội",
          })}
        </p>
        <p className="mt-0.5 mb-0 opacity-80">{t("auth.login.version", { fallback: "Phiên bản 1.0.0" })}</p>
      </footer>

      {pendingOtpEmail && (
        <StaffOtpModal open={otpOpen} email={pendingOtpEmail} onCancel={() => setOtpOpen(false)} onSignedIn={enter} />
      )}

      <ForgotPasswordModal
        open={forgotOpen}
        initialEmail={forgotEmail}
        onCancel={() => setForgotOpen(false)}
        onSuccess={() => {
          setForgotOpen(false)
          setError(null)
          void messageApi.success(
            t("auth.forgotPassword.successMessage", { fallback: "Đã đổi mật khẩu. Hãy đăng nhập bằng mật khẩu mới." }),
          )
        }}
      />
    </div>
  )
}
