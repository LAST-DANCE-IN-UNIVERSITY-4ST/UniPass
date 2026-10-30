"use client"

import React, { useState } from "react"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { Alert, Button, Form, Input, Steps } from "antd"
import { LockOutlined, MailOutlined, UserOutlined } from "@ant-design/icons"
import { LanguageSwitcher } from "../../../components/LanguageSwitcher"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { register, resendRegistrationOtp, verifyRegistration } from "../../../services/authService"
import { useAuthStore } from "../../../stores/authStore"
import { PolicyLink } from "../../policy/components/PolicyLink"
import { authErrorMessage } from "../lib/authErrorMessage"
import { destinationFor } from "../lib/destination"
import { OtpCodeStep } from "./OtpCodeStep"
import { PasswordPolicyHint, newPasswordRule } from "./PasswordPolicyHint"

type Step = "account" | "code"

const STEP_INDEX: Record<Step, number> = { account: 0, code: 1 }

/** Full name and email are at most 150 characters (`PassengerRegisterRequest.java`). */
const MAX_FIELD_LENGTH = 150

interface AccountValues {
  fullName: string
  email: string
  password: string
  confirmPassword: string
}

/** What step 2 sends again: the code is checked against this email, and the name is stored only then (UP-IAM-18). */
interface PendingSignUp {
  fullName: string
  email: string
}

/** Emails compare trimmed and case-blind, as the server stores them (`EmailRequest.java`: "case does not matter"). */
function sameEmail(a: string, b: string): boolean {
  return a.trim().toLowerCase() === b.trim().toLowerCase()
}

/**
 * Passenger self sign-up in two steps: name, email and password → emailed code (srs-01 UP-IAM-18; UNI-14 SPECS §1.6, Q16).
 * Never creates a staff account: the request has no account-type field (UP-IAM-17).
 */
export function RegisterForm() {
  const { t } = useTranslation()
  const router = useRouter()
  const [step, setStep] = useState<Step>("account")
  const [loading, setLoading] = useState<boolean>(false)
  const [error, setError] = useState<string | null>(null)
  const [pending, setPending] = useState<PendingSignUp | null>(null)
  const [accountForm] = Form.useForm<AccountValues>()
  const password = Form.useWatch("password", accountForm) ?? ""
  // The email box as typed; set again from the pending sign-up when the user comes back to step 1.
  const [typedEmail, setTypedEmail] = useState<string>("")
  // Back on step 1 with the same email: the pending sign-up is kept, only the name may change (SPECS §6.1 R3).
  const keepsPendingEmail = pending !== null && sameEmail(typedEmail, pending.email)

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

  // Step 1: the server emails a REGISTER code; 409 when the email already belongs to an account (SPECS §1.6 mục 25).
  // The same email again would get 409 from its own pending sign-up, so only the name is updated: it is sent at
  // verify, and the password of the first send stays (UNI-13 Q80; SPECS §6.1 R3).
  const submitAccount = (values: AccountValues) =>
    run(async () => {
      const signUp = { fullName: values.fullName.trim(), email: values.email.trim() }
      if (pending && sameEmail(signUp.email, pending.email)) {
        setPending({ ...pending, fullName: signUp.fullName })
      } else {
        await register({ ...signUp, password: values.password })
        setPending(signUp)
      }
      setStep("code")
    })

  const resendCode = () =>
    run(async () => {
      if (pending) await resendRegistrationOtp({ email: pending.email })
    })

  // Step 2: the code with the name of step 1 activates the account and logs the passenger in (SPECS §1.6 mục 26).
  const submitCode = async (code: string) => {
    await run(async () => {
      if (!pending) return
      const user = await verifyRegistration({ email: pending.email, code, fullName: pending.fullName })
      useAuthStore.getState().signedIn(user)
      router.replace(destinationFor(user))
    })
  }

  return (
    <div className="w-full h-full flex flex-col justify-between">
      <div className="flex justify-end mb-2 shrink-0">
        <LanguageSwitcher />
      </div>

      <div className="w-full max-w-md mx-auto my-auto py-2">
        <div className="mb-4">
          <h1 className="text-2xl sm:text-3xl font-bold text-primary tracking-tight m-0">
            {t("auth.register.title", { fallback: "Đăng ký tài khoản hành khách" })}
          </h1>
          <p className="text-sm text-text-muted mt-1.5 mb-0">
            {t("auth.register.subtitle", { fallback: "Đăng ký bằng email, xác minh bằng mã gửi về hộp thư." })}
          </p>
        </div>

        <Steps
          current={STEP_INDEX[step]}
          size="small"
          className="mb-5"
          items={[
            { title: t("auth.register.stepAccount", { fallback: "Tài khoản" }) },
            { title: t("auth.register.stepCode", { fallback: "Mã xác thực" }) },
          ]}
        />

        {error && <Alert type="error" showIcon title={error} className="mb-4" />}

        {step === "account" && (
          <Form<AccountValues>
            form={accountForm}
            layout="vertical"
            onFinish={submitAccount}
            onValuesChange={(changed: Partial<AccountValues>) => {
              if (typeof changed.email === "string") setTypedEmail(changed.email)
            }}
            initialValues={pending ?? undefined}
            requiredMark={false}
          >
            <Form.Item
              name="fullName"
              label={t("auth.register.fullNameLabel", { fallback: "Họ và tên" })}
              rules={[
                { required: true, whitespace: true, message: t("auth.register.fullNameRequired", { fallback: "Nhập họ và tên" }) },
                {
                  max: MAX_FIELD_LENGTH,
                  message: t("auth.register.fullNameTooLong", { max: MAX_FIELD_LENGTH, fallback: "Tối đa {{max}} ký tự" }),
                },
              ]}
            >
              <Input
                size="large"
                prefix={<UserOutlined className="text-text-muted" aria-hidden />}
                autoComplete="name"
                className="min-h-12"
              />
            </Form.Item>

            <Form.Item
              name="email"
              label={t("auth.register.emailLabel", { fallback: "Email" })}
              rules={[
                { required: true, whitespace: true, message: t("auth.email.required", { fallback: "Nhập email" }) },
                { type: "email", message: t("auth.email.invalid", { fallback: "Email không hợp lệ" }) },
                { max: MAX_FIELD_LENGTH, message: t("auth.email.tooLong", { fallback: "Email tối đa 150 ký tự" }) },
              ]}
            >
              <Input
                size="large"
                type="email"
                inputMode="email"
                autoComplete="email"
                prefix={<MailOutlined className="text-text-muted" aria-hidden />}
                placeholder={t("auth.email.placeholder", { fallback: "ten@vidu.vn" })}
                className="min-h-12"
              />
            </Form.Item>

            {keepsPendingEmail ? (
              <Alert
                type="info"
                showIcon
                title={t("auth.register.keepPassword", {
                  fallback: "Email không đổi nên giữ mật khẩu đã nhập lần trước và mã đã gửi. Muốn đổi mật khẩu, hãy dùng email khác.",
                })}
                className="mb-4"
              />
            ) : (
              <>
                <Form.Item
                  name="password"
                  label={t("auth.register.passwordLabel", { fallback: "Mật khẩu" })}
                  extra={<PasswordPolicyHint password={password} />}
                  rules={[{ required: true, message: t("auth.password.required", { fallback: "Nhập mật khẩu" }) }, newPasswordRule(t)]}
                >
                  <Input.Password
                    size="large"
                    prefix={<LockOutlined className="text-text-muted" aria-hidden />}
                    autoComplete="new-password"
                    className="min-h-12"
                  />
                </Form.Item>

                <Form.Item
                  name="confirmPassword"
                  label={t("auth.register.confirmPasswordLabel", { fallback: "Nhập lại mật khẩu" })}
                  dependencies={["password"]}
                  rules={[
                    { required: true, message: t("auth.password.confirmRequired", { fallback: "Nhập lại mật khẩu" }) },
                    ({ getFieldValue }) => ({
                      validator: (_, value: string | undefined) =>
                        !value || getFieldValue("password") === value
                          ? Promise.resolve()
                          : Promise.reject(new Error(t("auth.password.mismatch", { fallback: "Hai mật khẩu không khớp" }))),
                    }),
                  ]}
                >
                  <Input.Password
                    size="large"
                    prefix={<LockOutlined className="text-text-muted" aria-hidden />}
                    autoComplete="new-password"
                    className="min-h-12"
                  />
                </Form.Item>
              </>
            )}

            <Button type="primary" htmlType="submit" size="large" block loading={loading} className="min-h-12 font-medium">
              {keepsPendingEmail
                ? t("auth.register.continue", { fallback: "Tiếp tục nhập mã" })
                : t("auth.register.sendCode", { fallback: "Gửi mã xác thực" })}
            </Button>
          </Form>
        )}

        {step === "code" && pending && (
          <>
            <OtpCodeStep
              intro={t("auth.register.codeSent", {
                email: pending.email,
                fallback: "Mã 6 chữ số đã được gửi tới {{email}}.",
              })}
              submitLabel={t("auth.register.verify", { fallback: "Xác minh và tạo tài khoản" })}
              loading={loading}
              onSubmit={submitCode}
              onResend={resendCode}
            />
            <Button
              type="link"
              className="px-0 min-h-12"
              onClick={() => {
                setError(null)
                setTypedEmail(pending.email)
                setStep("account")
              }}
            >
              {t("auth.register.changeEmail", { fallback: "Quay lại sửa email" })}
            </Button>
          </>
        )}

        {step === "account" && (
          <>
            <p className="text-sm text-text-muted text-center mt-4 mb-0">
              {t("auth.register.haveAccount", { fallback: "Đã có tài khoản?" })}{" "}
              <Link href="/login" className="inline-flex items-center min-h-12 font-medium text-primary hover:text-primary-hover">
                {t("auth.login.submit", { fallback: "Đăng nhập" })}
              </Link>
            </p>
            <PolicyLink />
          </>
        )}
      </div>
    </div>
  )
}
