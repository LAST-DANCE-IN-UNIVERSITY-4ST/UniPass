"use client"

import { useRef, useState } from "react"
import { Alert, Button, Form, InputNumber } from "antd"
import { FormPanel, FormPanelTitle } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { topUpWallet } from "../../../services/walletService"

export interface WalletTopUpFormProps {
  transitAccountId: string
  onTopUp: () => void
}

type FormValues = { amountVnd: number }

/**
 * Amount in, confirm, done — no payment-method step, same as the demo seeder (UNI-72 Q7, WalletServiceImpl.topUp).
 * Feedback is an inline Alert, not antd's static `message` toast: this app never mounts `<App>` at the root, so the
 * static message/notification APIs have no theme context to render into and throw when invoked (found during UI review).
 */
export function WalletTopUpForm({ transitAccountId, onTopUp }: WalletTopUpFormProps) {
  const { t } = useTranslation()
  const [form] = Form.useForm<FormValues>()
  const [submitting, setSubmitting] = useState(false)
  const [feedback, setFeedback] = useState<{ type: "success" | "error"; text: string } | null>(null)
  // One key per amount entered, stable across retries of the same attempt (a lost network response, a double
  // click) — the same contract as ProductPicker/BuyTicketFlow. A fresh `crypto.randomUUID()` on every submit would
  // defeat the Q8 fix: the server would see a "new" command each retry and add the money twice (auto-review F1).
  // Computed from the values `onFinish` actually receives, not a watched field: `Form.useWatch` can still report
  // the previous render's value at the exact moment a fast first click submits, which would have produced the same
  // bug on the very first retry.
  const attemptRef = useRef<{ amountVnd: number; key: string } | null>(null)

  const onFinish = async (values: FormValues) => {
    const attempt = attemptRef.current
    const idempotencyKey = attempt?.amountVnd === values.amountVnd ? attempt.key : crypto.randomUUID()
    attemptRef.current = { amountVnd: values.amountVnd, key: idempotencyKey }
    setSubmitting(true)
    setFeedback(null)
    try {
      await topUpWallet(transitAccountId, values.amountVnd, idempotencyKey)
      setFeedback({ type: "success", text: t("wallet.topUpSuccess", { fallback: "Nạp tiền thành công" }) })
      attemptRef.current = null
      form.resetFields()
      onTopUp()
    } catch (err) {
      setFeedback({
        type: "error",
        text: err instanceof ApiError && err.message ? err.message : t("wallet.topUpError", { fallback: "Nạp tiền thất bại, vui lòng thử lại" }),
      })
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <FormPanel>
      <FormPanelTitle>{t("wallet.topUpTitle", { fallback: "Nạp tiền vào ví" })}</FormPanelTitle>
      <div className="p-4 sm:p-5">
        {feedback ? <Alert type={feedback.type} showIcon title={feedback.text} className="mb-3" /> : null}
        <Form form={form} layout="inline" onFinish={(values) => void onFinish(values)} className="flex flex-wrap gap-3">
          <Form.Item<FormValues>
            name="amountVnd"
            className="!m-0 min-w-[200px] flex-1"
            rules={[{ required: true, message: t("wallet.amountLabel", { fallback: "Số tiền" }) }]}
          >
            <InputNumber<number>
              className="w-full"
              size="large"
              min={1}
              step={10000}
              placeholder={t("wallet.amountPlaceholder", { fallback: "Nhập số tiền cần nạp" })}
              formatter={(value) => (value ? `${value}`.replace(/\B(?=(\d{3})+(?!\d))/g, ",") : "")}
              parser={(value) => Number((value ?? "").replace(/[^\d]/g, "")) as unknown as number}
            />
          </Form.Item>
          <Button type="primary" size="large" htmlType="submit" loading={submitting}>
            {t("wallet.topUpButton", { fallback: "Nạp tiền" })}
          </Button>
        </Form>
      </div>
    </FormPanel>
  )
}
