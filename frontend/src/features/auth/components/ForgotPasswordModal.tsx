"use client"

import React, { useState } from "react"
import { Alert, Button, Form, Input, Modal, Steps } from "antd"
import { LockOutlined, MailOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { requestPasswordReset, resetPassword, verifyPasswordResetOtp } from "../../../services/authService"
import { authErrorMessage } from "../lib/authErrorMessage"
import { DEMO_MAIL_SINK, DemoMailNotice } from "./DemoMailNotice"
import { OtpCodeStep } from "./OtpCodeStep"
import { PasswordPolicyHint, newPasswordRule } from "./PasswordPolicyHint"

export interface ForgotPasswordModalProps {
  open: boolean
  initialEmail?: string
  onCancel: () => void
  onSuccess: () => void
}

/** Forgot password inside the login page: email → code → new password (srs-01 UP-IAM-13; UNI-14 SPECS §1.5, Q12 (c)). */
export function ForgotPasswordModal({ open, initialEmail = "", onCancel, onSuccess }: ForgotPasswordModalProps) {
  const { t } = useTranslation()
  return (
    <Modal
      open={open}
      title={t("auth.forgotPassword.modalTitle", { fallback: "Đặt lại mật khẩu" })}
      onCancel={onCancel}
      footer={null}
      destroyOnHidden
      centered
      mask={{ closable: false }}
    >
      <ForgotPasswordFlow initialEmail={initialEmail} onSuccess={onSuccess} />
    </Modal>
  )
}

type Step = "email" | "code" | "password"

const STEP_INDEX: Record<Step, number> = { email: 0, code: 1, password: 2 }

interface EmailValues {
  email: string
}

interface PasswordValues {
  newPassword: string
  confirmPassword: string
}

interface ForgotPasswordFlowProps {
  initialEmail: string
  onSuccess: () => void
}

function ForgotPasswordFlow({ initialEmail, onSuccess }: ForgotPasswordFlowProps) {
  const { t } = useTranslation()
  const [step, setStep] = useState<Step>("email")
  // Email and checked code live only in this modal; step 3 sends the code again (UNI-13 Q79; SPECS §1.5 mục 22).
  const [email, setEmail] = useState<string>(initialEmail)
  const [code, setCode] = useState<string>("")
  const [loading, setLoading] = useState<boolean>(false)
  const [error, setError] = useState<string | null>(null)
  const [passwordForm] = Form.useForm<PasswordValues>()
  const newPassword = Form.useWatch("newPassword", passwordForm) ?? ""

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

  // Step 1: the same answer whether the email exists or not, so the next step says nothing about the account (Q66).
  const sendCode = (values: EmailValues) =>
    run(async () => {
      const trimmed = values.email.trim()
      await requestPasswordReset({ email: trimmed })
      setEmail(trimmed)
      setStep("code")
    })

  // «Gửi lại mã» asks step 1 again (UP-IAM-22).
  const resendCode = () => run(() => requestPasswordReset({ email }))

  // Step 2: the code is checked but not used yet (Q79).
  const checkCode = async (typed: string) => {
    await run(async () => {
      await verifyPasswordResetOtp({ email, code: typed })
      setCode(typed)
      setStep("password")
    })
  }

  // Step 3: the code sets the new password; the account unlocks and every session ends (UP-IAM-13, UP-IAM-25).
  const savePassword = (values: PasswordValues) =>
    run(async () => {
      await resetPassword({ email, code, newPassword: values.newPassword })
      onSuccess()
    })

  return (
    <div className="flex flex-col gap-4 pt-2">
      <Steps
        current={STEP_INDEX[step]}
        size="small"
        items={[
          { title: t("auth.forgotPassword.stepEmailTitle", { fallback: "Email" }) },
          { title: t("auth.forgotPassword.stepOtpTitle", { fallback: "Mã xác thực" }) },
          { title: t("auth.forgotPassword.stepResetTitle", { fallback: "Mật khẩu mới" }) },
        ]}
      />

      {DEMO_MAIL_SINK && step === "email" && <DemoMailNotice />}
      {error && <Alert type="error" showIcon title={error} />}

      {step === "email" && (
        <Form<EmailValues> layout="vertical" onFinish={sendCode} initialValues={{ email }} requiredMark={false}>
          <Form.Item
            name="email"
            label={t("auth.forgotPassword.emailLabel", { fallback: "Email tài khoản" })}
            rules={[
              { required: true, whitespace: true, message: t("auth.email.required", { fallback: "Nhập email" }) },
              { max: 150, message: t("auth.email.tooLong", { fallback: "Email tối đa 150 ký tự" }) },
            ]}
          >
            <Input
              size="large"
              type="email"
              prefix={<MailOutlined className="text-text-muted" aria-hidden />}
              placeholder={t("auth.email.placeholder", { fallback: "ten@vidu.vn" })}
              autoComplete="username"
              className="min-h-12"
            />
          </Form.Item>
          <Button type="primary" htmlType="submit" size="large" block loading={loading} className="min-h-12">
            {t("auth.forgotPassword.sendOtp", { fallback: "Gửi mã" })}
          </Button>
        </Form>
      )}

      {step === "code" && (
        <>
          <OtpCodeStep
            intro={t("auth.forgotPassword.codeSentNeutral", {
              fallback: "Nếu email đã đăng ký, mã 6 chữ số đã được gửi tới hộp thư đó.",
            })}
            submitLabel={t("auth.forgotPassword.verifyOtp", { fallback: "Kiểm tra mã" })}
            loading={loading}
            onSubmit={checkCode}
            onResend={resendCode}
          />
          <Button
            type="link"
            className="px-0 min-h-12 self-start"
            onClick={() => {
              setError(null)
              setStep("email")
            }}
          >
            {t("auth.forgotPassword.changeEmail", { fallback: "Dùng email khác" })}
          </Button>
        </>
      )}

      {step === "password" && (
        <Form<PasswordValues> form={passwordForm} layout="vertical" onFinish={savePassword} requiredMark={false}>
          <Form.Item
            name="newPassword"
            label={t("auth.forgotPassword.newPasswordLabel", { fallback: "Mật khẩu mới" })}
            extra={<PasswordPolicyHint password={newPassword} />}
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
            label={t("auth.forgotPassword.confirmPasswordLabel", { fallback: "Nhập lại mật khẩu mới" })}
            dependencies={["newPassword"]}
            rules={[
              { required: true, message: t("auth.password.confirmRequired", { fallback: "Nhập lại mật khẩu" }) },
              ({ getFieldValue }) => ({
                validator: (_, value: string | undefined) =>
                  !value || getFieldValue("newPassword") === value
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
          <Button type="primary" htmlType="submit" size="large" block loading={loading} className="min-h-12">
            {t("auth.forgotPassword.submitReset", { fallback: "Đổi mật khẩu" })}
          </Button>
        </Form>
      )}
    </div>
  )
}
