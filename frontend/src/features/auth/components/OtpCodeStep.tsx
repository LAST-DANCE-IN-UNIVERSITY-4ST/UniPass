"use client"

import React, { useState, type ReactNode } from "react"
import { Button, Form, Input } from "antd"
import { MailOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { OTP_VALID_MINUTES, RESEND_WAIT_SECONDS, useCountdown } from "../hooks/useCountdown"
import { DEMO_MAIL_SINK } from "./DemoMailNotice"

export interface OtpCodeStepProps {
  /** Where the code went, shown above the field. */
  intro: ReactNode
  submitLabel: string
  loading: boolean
  onSubmit: (code: string) => Promise<void>
  /** Asks the server for a new code; resolves `true` when the request was accepted. */
  onResend: () => Promise<boolean>
}

interface CodeValues {
  code: string
}

/**
 * The 6-digit code field shared by staff login, sign-up and password reset. It says the code lives 3 minutes
 * and keeps «Gửi lại mã» locked for 60 seconds after each send (UNI-14 SPECS §1.3 mục 13, Q18).
 */
export function OtpCodeStep({ intro, submitLabel, loading, onSubmit, onResend }: OtpCodeStepProps) {
  const { t } = useTranslation()
  const [form] = Form.useForm<CodeValues>()
  const [resending, setResending] = useState<boolean>(false)
  // The code was just sent when this step opens, so the wait starts at once.
  const resend = useCountdown(RESEND_WAIT_SECONDS)

  const submitCode = async ({ code }: CodeValues) => {
    await onSubmit(code)
    form.resetFields()
  }

  const resendCode = async () => {
    setResending(true)
    try {
      if (await onResend()) {
        resend.restart(RESEND_WAIT_SECONDS)
        form.resetFields()
      }
    } finally {
      setResending(false)
    }
  }

  const codeRule = t("auth.otp.required", { fallback: "Nhập mã gồm 6 chữ số" })

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-start gap-3 p-3 rounded-md bg-surface-muted border border-border text-sm text-text">
        <MailOutlined className="text-primary text-base mt-0.5" aria-hidden />
        <div className="m-0">
          <p className="m-0">
            {DEMO_MAIL_SINK
              ? t("auth.demoMail.code", { fallback: "Kiểm tra hộp thư demo chung của UniPass để tìm mã 6 chữ số." })
              : intro}
          </p>
          <p className="mt-1 mb-0 text-text-muted">
            {t("auth.otp.validFor", { minutes: OTP_VALID_MINUTES, fallback: "Mã có hiệu lực {{minutes}} phút và chỉ dùng được một lần." })}
          </p>
        </div>
      </div>

      <Form<CodeValues> form={form} layout="vertical" onFinish={submitCode} requiredMark={false}>
        <Form.Item
          name="code"
          label={t("auth.otp.label", { fallback: "Mã xác thực (6 chữ số)" })}
          rules={[
            { required: true, message: codeRule },
            { pattern: /^\d{6}$/, message: codeRule },
          ]}
        >
          <Input.OTP
            length={6}
            size="large"
            className="w-full justify-center"
            formatter={(value) => value.replace(/\D/g, "")}
            autoComplete="one-time-code"
            autoFocus
          />
        </Form.Item>

        <div className="flex justify-end mb-4">
          <Button
            type="link"
            onClick={() => void resendCode()}
            disabled={resend.secondsLeft > 0 || loading || resending}
            className="min-h-12 px-0"
          >
            {resend.secondsLeft > 0
              ? t("auth.otp.resendIn", { seconds: resend.secondsLeft, fallback: "Gửi lại mã sau {{seconds}} giây" })
              : t("auth.otp.resend", { fallback: "Gửi lại mã" })}
          </Button>
        </div>

        <Button type="primary" htmlType="submit" size="large" block loading={loading} className="min-h-12">
          {submitLabel}
        </Button>
      </Form>
    </div>
  )
}
