"use client"

import React, { useState } from "react"
import { Alert, Modal } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { resendLoginOtp, verifyLoginOtp } from "../../../services/authService"
import type { CurrentUser } from "../../../types/auth"
import { authErrorMessage } from "../lib/authErrorMessage"
import { OtpCodeStep } from "./OtpCodeStep"

export interface StaffOtpModalProps {
  open: boolean
  email: string
  onCancel: () => void
  onSignedIn: (user: CurrentUser) => void
}

/** Second login step for staff: the 6-digit code mailed after a right password (srs-01 UP-IAM-21; UNI-14 SPECS §1.3, Q12 (b)). */
export function StaffOtpModal({ open, onCancel, ...flow }: StaffOtpModalProps) {
  const { t } = useTranslation()
  return (
    <Modal
      open={open}
      title={t("auth.staffOtp.title", { fallback: "Nhập mã đăng nhập" })}
      onCancel={onCancel}
      footer={null}
      destroyOnHidden
      centered
      mask={{ closable: false }}
    >
      <StaffOtpFlow {...flow} />
    </Modal>
  )
}

type StaffOtpFlowProps = Omit<StaffOtpModalProps, "open" | "onCancel">

function StaffOtpFlow({ email, onSignedIn }: StaffOtpFlowProps) {
  const { t } = useTranslation()
  const [loading, setLoading] = useState<boolean>(false)
  const [error, setError] = useState<string | null>(null)

  // A right code starts the staff session and returns the user (UP-IAM-21, UP-IAM-23).
  const submitCode = async (code: string) => {
    setLoading(true)
    setError(null)
    try {
      onSignedIn(await verifyLoginOtp({ email, code }))
    } catch (err) {
      setError(authErrorMessage(err, t))
    } finally {
      setLoading(false)
    }
  }

  // Only the email is sent; the password is not kept on the page (UNI-13 Q64b).
  const resendCode = async (): Promise<boolean> => {
    setError(null)
    try {
      await resendLoginOtp({ email })
      return true
    } catch (err) {
      setError(authErrorMessage(err, t))
      return false
    }
  }

  return (
    <div className="flex flex-col gap-4 pt-2">
      {error && <Alert type="error" showIcon title={error} />}
      <OtpCodeStep
        intro={t("auth.staffOtp.sentTo", { email, fallback: "Mã 6 chữ số đã được gửi tới hộp thư {{email}}." })}
        submitLabel={t("auth.staffOtp.submit", { fallback: "Xác nhận và đăng nhập" })}
        loading={loading}
        onSubmit={submitCode}
        onResend={resendCode}
      />
    </div>
  )
}
