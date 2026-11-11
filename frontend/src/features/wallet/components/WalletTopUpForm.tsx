"use client"

import { useEffect, useRef, useState } from "react"
import { generateUUID } from "../../../lib/util/uuid"
import { Alert, Button, Form, Input, InputNumber, Modal, Skeleton } from "antd"
import { FormPanel, FormPanelTitle } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { createTopUpRequest, getWalletPinStatus, topUpWallet } from "../../../services/walletService"
import { payOrderInZaloPay, shouldPayInsideZaloPay, ZaloPayPayCancelled } from "../lib/zalopayBridge"
import type { WalletBalanceDto } from "../../../types/wallet"
import { TopUpReceipt } from "./TopUpReceipt"
import { WalletPinSetupForm } from "./WalletPinSetupForm"

export interface WalletTopUpFormProps {
  transitAccountId: string
  /** Called after a direct credit (no gateway). The panel refreshes the balance and the statement. */
  onCredited?: (posted: WalletBalanceDto) => void
}

type FormValues = { amountVnd: number }

const MIN_AMOUNT_VND = 10_000
const MAX_AMOUNT_VND = 20_000_000
const AMOUNT_STEP_VND = 1_000

/**
 * Amount in, confirm with the wallet PIN, then the browser goes to the payment gateway (UNI-79 Q11). The wallet is credited
 * only after the gateway confirms; the result page shows the outcome. Feedback is an inline Alert, not antd's static
 * `message` toast: this app never mounts `<App>` at the root (found during UNI-72 UI review).
 */
export function WalletTopUpForm({ transitAccountId, onCredited }: WalletTopUpFormProps) {
  const { t } = useTranslation()
  const [form] = Form.useForm<FormValues>()
  const [submitting, setSubmitting] = useState(false)
  const [feedback, setFeedback] = useState<{ type: "error"; text: string } | null>(null)
  const [redirecting, setRedirecting] = useState(false)
  const [receipt, setReceipt] = useState<WalletBalanceDto | null>(null)
  /** Set from the create-order response. The screen says the money is simulated only when the server says so. */
  const [simulatedMoney, setSimulatedMoney] = useState(false)

  const [pinSet, setPinSet] = useState<boolean | null>(null)
  const [settingUpPin, setSettingUpPin] = useState(false)

  const [pendingAmount, setPendingAmount] = useState<number | null>(null)
  const [pinForm] = Form.useForm<{ pin: string }>()
  const pin = Form.useWatch("pin", pinForm) ?? ""
  const [pinError, setPinError] = useState<string | null>(null)

  // One key per amount entered, stable across retries of the same attempt (a lost network response, a double
  // click) — the same contract as ProductPicker/BuyTicketFlow. A fresh `crypto.randomUUID()` on every submit would
  // defeat the Q8 fix: the server would see a "new" command each retry and add the money twice (auto-review F1).
  const attemptRef = useRef<{ amountVnd: number; key: string } | null>(null)

  useEffect(() => {
    let cancelled = false
    void getWalletPinStatus(transitAccountId).then(
      (status) => {
        if (!cancelled) setPinSet(status.pinSet)
      },
      () => {
        if (!cancelled) setPinSet(false)
      },
    )
    return () => {
      cancelled = true
    }
  }, [transitAccountId])

  const onAmountFinish = (values: FormValues) => {
    setFeedback(null)
    pinForm.resetFields()
    setPinError(null)
    setPendingAmount(values.amountVnd)
  }

  const confirmPin = async (values: { pin: string }) => {
    if (pendingAmount == null) return
    const attempt = attemptRef.current
    const idempotencyKey = attempt?.amountVnd === pendingAmount ? attempt.key : generateUUID()
    attemptRef.current = { amountVnd: pendingAmount, key: idempotencyKey }
    setSubmitting(true)
    setPinError(null)
    try {
      let request: Awaited<ReturnType<typeof createTopUpRequest>> | null = null
      try {
        request = await createTopUpRequest(transitAccountId, pendingAmount, values.pin, idempotencyKey)
      } catch (gatewayErr) {
        // 503: the ZaloPay gateway is off. The direct credit is the demo path (UNI-79 Q22 = B).
        if (!(gatewayErr instanceof ApiError) || gatewayErr.status !== 503) throw gatewayErr
        const posted = await topUpWallet(transitAccountId, pendingAmount, values.pin, idempotencyKey)
        attemptRef.current = null
        setSimulatedMoney(false)
        setPendingAmount(null)
        pinForm.resetFields()
        setReceipt(posted)
        onCredited?.(posted)
        return
      }
      attemptRef.current = null
      setSimulatedMoney(request.sandbox)
      if (shouldPayInsideZaloPay(navigator.userAgent, request.zpTransToken) && request.appId && request.appTransId) {
        setRedirecting(true)
        await payOrderInZaloPay(request.appId, request.zpTransToken ?? "")
        window.location.assign(`/wallet/topup-result?app_trans_id=${encodeURIComponent(request.appTransId)}`)
        return
      }
      if (!request.paymentUrl || !/^https?:\/\//.test(request.paymentUrl)) {
        throw new Error(t("wallet.gatewayPageMissing", {
          fallback: "Cổng ZaloPay không trả về trang thanh toán. Ví chưa được cộng tiền.",
        }))
      }
      setRedirecting(true)
      window.location.assign(request.paymentUrl)
    } catch (err) {
      setRedirecting(false)
      const closed = err instanceof ZaloPayPayCancelled
      setPinError(
        closed
          ? t("wallet.zalopayClosed", { fallback: "Thanh toán trên ZaloPay chưa hoàn tất, ví chưa được cộng tiền." })
          : err instanceof ApiError && err.message
            ? err.message
            : err instanceof Error && err.message
              ? err.message
              : t("wallet.topUpError", { fallback: "Nạp tiền thất bại, vui lòng thử lại" }),
      )
    } finally {
      setSubmitting(false)
    }
  }

  if (pinSet === null) {
    return (
      <FormPanel>
        <FormPanelTitle>{t("wallet.topUpTitle", { fallback: "Nạp tiền vào ví" })}</FormPanelTitle>
        <div className="p-4 sm:p-5">
          <Skeleton active paragraph={{ rows: 2 }} />
        </div>
      </FormPanel>
    )
  }

  if (!pinSet) {
    return settingUpPin ? (
      <WalletPinSetupForm
        transitAccountId={transitAccountId}
        isSet={false}
        onDone={() => {
          setSettingUpPin(false)
          setPinSet(true)
        }}
      />
    ) : (
      <FormPanel>
        <FormPanelTitle>{t("wallet.topUpTitle", { fallback: "Nạp tiền vào ví" })}</FormPanelTitle>
        <div className="p-4 sm:p-5">
          <Alert
            type="warning"
            showIcon
            title={t("wallet.pin.required", { fallback: "Bạn cần thiết lập mã PIN trước khi nạp tiền" })}
            className="mb-3"
          />
          <Button type="primary" size="large" onClick={() => setSettingUpPin(true)}>
            {t("wallet.pin.setupNow", { fallback: "Thiết lập mã PIN ngay" })}
          </Button>
        </div>
      </FormPanel>
    )
  }

  return (
    <FormPanel>
      <FormPanelTitle>{t("wallet.topUpTitle", { fallback: "Nạp tiền vào ví" })}</FormPanelTitle>
      <div className="p-4 sm:p-5">
        {simulatedMoney ? (
          <Alert
            type="info"
            showIcon
            title={t("wallet.sandboxNotice", {
              fallback:
                "SANDBOX: tiền giả lập qua cổng ZaloPay. Trên máy tính, trang ZaloPay hiện mã QR để app ZaloPay Sandbox quét. Mở UniPass trong app đó thì app tự hiện màn thanh toán.",
            })}
            className="mb-3"
          />
        ) : null}
        {redirecting ? (
          <Alert
            type="success"
            showIcon
            title={t("wallet.redirecting", { fallback: "Đang chuyển sang cổng thanh toán..." })}
            className="mb-3"
          />
        ) : null}
        {feedback ? <Alert type="error" showIcon title={feedback.text} className="mb-3" /> : null}
        <Form form={form} layout="inline" onFinish={(values) => void onAmountFinish(values)} className="flex flex-wrap gap-3">
          <Form.Item<FormValues>
            name="amountVnd"
            className="!m-0 min-w-[220px] flex-1"
            validateFirst
            rules={[
              { required: true, message: t("wallet.amountRequired", { fallback: "Vui lòng nhập số tiền cần nạp" }) },
              {
                type: "number",
                min: MIN_AMOUNT_VND,
                message: t("wallet.amountTooSmall", {
                  minAmount: MIN_AMOUNT_VND.toLocaleString("vi-VN"),
                  fallback: "Số tiền nạp tối thiểu là {{minAmount}}đ",
                }),
              },
              {
                type: "number",
                max: MAX_AMOUNT_VND,
                message: t("wallet.amountTooLarge", {
                  maxAmount: MAX_AMOUNT_VND.toLocaleString("vi-VN"),
                  fallback: "Số tiền nạp tối đa là {{maxAmount}}đ mỗi lần",
                }),
              },
              {
                validator: (_, value: number | undefined) =>
                  value == null || value % AMOUNT_STEP_VND === 0
                    ? Promise.resolve()
                    : Promise.reject(
                        new Error(
                          t("wallet.amountNotMultiple", { fallback: "Số tiền nạp phải là bội số của 1.000đ" }),
                        ),
                      ),
              },
            ]}
          >
            <InputNumber<number>
              className="w-full"
              size="large"
              min={MIN_AMOUNT_VND}
              max={MAX_AMOUNT_VND}
              step={AMOUNT_STEP_VND}
              precision={0}
              placeholder={t("wallet.amountPlaceholder", { fallback: "Nhập số tiền cần nạp" })}
              formatter={(value) => (value ? `${value}`.replace(/\B(?=(\d{3})+(?!\d))/g, ",") : "")}
              parser={(value) => Number((value ?? "").replace(/[^\d]/g, "")) as unknown as number}
            />
          </Form.Item>
          <Button type="primary" size="large" htmlType="submit">
            {t("wallet.topUpButton", { fallback: "Nạp tiền" })}
          </Button>
        </Form>
      </div>

      <Modal
        title={t("wallet.pin.confirmTitle", { fallback: "Xác nhận bằng mã PIN" })}
        open={pendingAmount != null}
        onCancel={() => {
          setPendingAmount(null)
          pinForm.resetFields()
          setPinError(null)
        }}
        footer={null}
        destroyOnHidden
      >
        <p style={{ color: "var(--color-text-muted)" }}>
          {t("wallet.pin.confirmHint", {
            amount: pendingAmount?.toLocaleString("vi-VN") ?? "",
            fallback: "Nhập mã PIN để xác nhận nạp {{amount}}đ vào ví.",
          })}
        </p>
        {pinError ? <Alert type="error" showIcon title={pinError} className="mb-3" /> : null}
        <Form<{ pin: string }> form={pinForm} onFinish={(values) => void confirmPin(values)} className="flex flex-col items-center gap-4 py-2">
          <Form.Item<{ pin: string }> name="pin" className="!m-0" rules={[{ required: true, len: 6 }]}>
            <Input.OTP length={6} size="large" formatter={(value) => value.replace(/\D/g, "")} autoFocus />
          </Form.Item>
          <Button type="primary" size="large" block htmlType="submit" loading={submitting} disabled={pin.length !== 6}>
            {t("wallet.pin.confirmAction", { fallback: "Xác nhận nạp tiền" })}
          </Button>
        </Form>
      </Modal>
      {receipt ? (
        <TopUpReceipt
          posted={receipt}
          sandbox={simulatedMoney}
          onClose={() => setReceipt(null)}
        />
      ) : null}
    </FormPanel>
  )
}
