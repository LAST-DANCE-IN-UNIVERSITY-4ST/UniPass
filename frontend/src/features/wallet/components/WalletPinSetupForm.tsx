"use client"

import { useState } from "react"
import { Alert, Button, Form, Input } from "antd"
import { FormPanel, FormPanelTitle } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { setWalletPin } from "../../../services/walletService"

export interface WalletPinSetupFormProps {
  transitAccountId: string
  /** True when a PIN already exists, so the form also asks for the current one. */
  isSet: boolean
  onDone: () => void
}

type FormValues = { currentPin?: string; newPin: string; confirmPin: string }

/** Set-or-change wallet PIN, MoMo-style: 6 digits, confirmed once client-side (UNI-75 Q8). */
export function WalletPinSetupForm({ transitAccountId, isSet, onDone }: WalletPinSetupFormProps) {
  const { t } = useTranslation()
  const [form] = Form.useForm<FormValues>()
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const pinRule = t("wallet.pin.digitsRule", { fallback: "Mã PIN gồm đúng 6 chữ số" })

  const onFinish = async (values: FormValues) => {
    setSubmitting(true)
    setError(null)
    try {
      await setWalletPin(transitAccountId, values.newPin, isSet ? values.currentPin : undefined)
      form.resetFields()
      onDone()
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("wallet.pin.setError", { fallback: "Thiết lập mã PIN thất bại" }))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <FormPanel>
      <FormPanelTitle>
        {isSet
          ? t("wallet.pin.changeTitle", { fallback: "Đổi mã PIN ví" })
          : t("wallet.pin.setupTitle", { fallback: "Thiết lập mã PIN ví" })}
      </FormPanelTitle>
      <div className="p-4 sm:p-5">
        <p className="mt-0 mb-3 text-sm" style={{ color: "var(--color-text-muted)" }}>
          {t("wallet.pin.setupHint", { fallback: "Mã PIN 6 số dùng để xác nhận mỗi lần nạp tiền vào ví, giống các ví điện tử khác." })}
        </p>
        {error ? <Alert type="error" showIcon title={error} className="mb-3" /> : null}
        <Form<FormValues> form={form} layout="vertical" onFinish={(values) => void onFinish(values)} requiredMark={false}>
          {isSet ? (
            <Form.Item
              name="currentPin"
              label={t("wallet.pin.currentLabel", { fallback: "Mã PIN hiện tại" })}
              rules={[
                { required: true, message: pinRule },
                { pattern: /^\d{6}$/, message: pinRule },
              ]}
            >
              <Input.OTP length={6} size="large" formatter={(value) => value.replace(/\D/g, "")} />
            </Form.Item>
          ) : null}
          <Form.Item
            name="newPin"
            label={t("wallet.pin.newLabel", { fallback: "Mã PIN mới" })}
            rules={[
              { required: true, message: pinRule },
              { pattern: /^\d{6}$/, message: pinRule },
            ]}
          >
            <Input.OTP length={6} size="large" formatter={(value) => value.replace(/\D/g, "")} />
          </Form.Item>
          <Form.Item
            name="confirmPin"
            label={t("wallet.pin.confirmLabel", { fallback: "Nhập lại mã PIN mới" })}
            dependencies={["newPin"]}
            rules={[
              { required: true, message: pinRule },
              {
                validator: (_, value: string | undefined) =>
                  !value || value === form.getFieldValue("newPin")
                    ? Promise.resolve()
                    : Promise.reject(new Error(t("wallet.pin.mismatch", { fallback: "Mã PIN nhập lại không khớp" }))),
              },
            ]}
          >
            <Input.OTP length={6} size="large" formatter={(value) => value.replace(/\D/g, "")} />
          </Form.Item>
          <Button type="primary" size="large" htmlType="submit" loading={submitting} block>
            {t("wallet.pin.save", { fallback: "Lưu mã PIN" })}
          </Button>
        </Form>
      </div>
    </FormPanel>
  )
}
