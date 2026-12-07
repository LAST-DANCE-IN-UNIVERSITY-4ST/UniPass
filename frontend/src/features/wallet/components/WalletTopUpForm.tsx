"use client"

import { useEffect, useRef, useState } from "react"
import { generateUUID } from "../../../lib/util/uuid"
import { Alert, Button, Form, Input, InputNumber, Modal, Skeleton } from "antd"
import { InfoCircleOutlined } from "@ant-design/icons"
import { FormPanel, FormPanelTitle } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { createTopUpRequest, getWalletPinStatus, topUpWallet } from "../../../services/walletService"
import { payOrderInZaloPay, shouldPayInsideZaloPay, ZaloPayPayCancelled } from "../lib/zalopayBridge"
import type { TopUpChannel, TopUpRequestDto, WalletBalanceDto } from "../../../types/wallet"
import { formatVnd } from "../lib/ledgerLabel"
import { PendingTopUps } from "./PendingTopUps"
import { QuickAmountChips } from "./QuickAmountChips"
import { ZaloPayScanPanel } from "./ZaloPayScanPanel"
import { TopUpReceipt } from "./TopUpReceipt"
import { WalletPinSetupForm } from "./WalletPinSetupForm"

export interface WalletTopUpFormProps {
  transitAccountId: string
  /** How a top-up reaches the wallet now, from the balance call. Decides the path and the notice (UNI-80 Q18). */
  channel: TopUpChannel
  /** Called after a direct credit (no gateway). The panel refreshes the balance and the statement. */
  onCredited?: (posted: WalletBalanceDto) => void
  /** "Về ví" on the end screen: the parent opens the statement. */
  onDone?: () => void
}

type FormValues = { amountVnd: number }

const MIN_AMOUNT_VND = 10_000
const MAX_AMOUNT_VND = 20_000_000
const AMOUNT_STEP_VND = 1_000

/**
 * Amount in, confirm with the wallet PIN, then the screen shows the ZaloPay-app order code (UNI-79 Q11). The wallet is credited
 * only after the gateway confirms; the result page shows the outcome. In the demo channel the credit is direct. Feedback is an inline Alert, not antd's static
 * `message` toast: this app never mounts `<App>` at the root (found during UNI-72 UI review).
 */
export function WalletTopUpForm({ transitAccountId, channel, onCredited, onDone }: WalletTopUpFormProps) {
  const { t } = useTranslation()
  const [form] = Form.useForm<FormValues>()
  const amountValue = Form.useWatch("amountVnd", form)
  const [submitting, setSubmitting] = useState(false)
  const [feedback, setFeedback] = useState<{ type: "error"; text: string } | null>(null)
  const [redirecting, setRedirecting] = useState(false)
  const [zaloPayScan, setZaloPayScan] = useState<{
    url: string
    appTransId: string
    amountVnd: number
    expiresAt: string
  } | null>(null)
  const [receipt, setReceipt] = useState<WalletBalanceDto | null>(null)
  // Bumped when an order is made or the QR screen closes, so the pending list reads again (UNI-83 Q5).
  const [pendingRefresh, setPendingRefresh] = useState(0)
  // "Tạo mã mới" (UNI-83 Q4): the amount to ask the PIN for again once the amount form is back on screen.
  const [restartAmount, setRestartAmount] = useState<number | null>(null)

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

  // The form is not mounted while the QR screen shows, so the amount goes in and the PIN opens after it is back.
  useEffect(() => {
    if (zaloPayScan || restartAmount == null) return
    form.setFieldValue("amountVnd", restartAmount)
    pinForm.resetFields()
    setPendingAmount(restartAmount)
    setRestartAmount(null)
  }, [zaloPayScan, restartAmount, form, pinForm])

  const resumeOrder = (request: TopUpRequestDto) => {
    if (!request.paymentUrl || !request.appTransId) return
    setZaloPayScan({
      url: request.paymentUrl,
      appTransId: request.appTransId,
      amountVnd: request.amountVnd,
      expiresAt: request.expiresAt,
    })
  }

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
      if (channel === "DIRECT_DEMO") {
        // Demo only: the wallet is credited at once with no gateway (UNI-79 Q22 = B). The server names the channel.
        const posted = await topUpWallet(transitAccountId, pendingAmount, values.pin, idempotencyKey)
        attemptRef.current = null
        setPendingAmount(null)
        pinForm.resetFields()
        setReceipt(posted)
        onCredited?.(posted)
        return
      }
      const request = await createTopUpRequest(transitAccountId, pendingAmount, values.pin, idempotencyKey)
      attemptRef.current = null
      if (shouldPayInsideZaloPay(navigator.userAgent, request.zpTransToken) && request.appId && request.appTransId) {
        setRedirecting(true)
        await payOrderInZaloPay(request.appId, request.zpTransToken ?? "")
        window.location.assign(`/wallet/topup-result?app_trans_id=${encodeURIComponent(request.appTransId)}`)
        return
      }
      if (!request.paymentUrl || !request.paymentUrl.startsWith("https://qcgateway.zalopay.vn/openinapp?order=")) {
        throw new Error(t("wallet.gatewayPageMissing", {
          fallback: "Cổng ZaloPay không trả về trang thanh toán. Ví chưa được cộng tiền.",
        }))
      }
      if (!request.appTransId) {
        throw new Error(t("wallet.gatewayPageMissing", {
          fallback: "Cổng ZaloPay không trả về trang thanh toán. Ví chưa được cộng tiền.",
        }))
      }
      setPendingAmount(null)
      pinForm.resetFields()
      setZaloPayScan({
        url: request.paymentUrl,
        appTransId: request.appTransId,
        amountVnd: request.amountVnd,
        expiresAt: request.expiresAt,
        })
      setPendingRefresh((n) => n + 1)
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
        <FormPanelTitle>{t("wallet.singleRideTitle", { fallback: "Nạp tiền vé" })}</FormPanelTitle>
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
        <FormPanelTitle>{t("wallet.singleRideTitle", { fallback: "Nạp tiền vé" })}</FormPanelTitle>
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

  if (zaloPayScan) {
    return (
      <ZaloPayScanPanel
        orderUrl={zaloPayScan.url}
        appTransId={zaloPayScan.appTransId}
        amountVnd={zaloPayScan.amountVnd}
        expiresAt={zaloPayScan.expiresAt}
        onCredited={onCredited}
        onDone={onDone}
        onBack={() => {
          setZaloPayScan(null)
          setPendingRefresh((n) => n + 1)
        }}
        onRestart={(amount) => {
          // A new order needs a new idempotency key, or the server would replay the old one (UNI-72 Q8).
          attemptRef.current = null
          setZaloPayScan(null)
          setRestartAmount(amount)
          setPendingRefresh((n) => n + 1)
        }}
      />
    )
  }

  const chosen = typeof amountValue === "number" && amountValue > 0 ? formatVnd(amountValue) : null
  const gateway = channel === "GATEWAY_SANDBOX" || channel === "GATEWAY_LIVE"

  return (
    <FormPanel>
      <FormPanelTitle>{t("wallet.singleRideTitle", { fallback: "Nạp tiền vé" })}</FormPanelTitle>
      <div className="p-4 sm:p-5">
        {redirecting ? (
          <Alert
            type="success"
            showIcon
            title={t("wallet.redirecting", { fallback: "Đang chuyển sang cổng thanh toán..." })}
            className="mb-3"
          />
        ) : null}
        {feedback ? <Alert type="error" showIcon title={feedback.text} className="mb-3" /> : null}
        {channel === "NONE" ? (
          <Alert
            type="warning"
            showIcon
            title={t("wallet.channelNone", { fallback: "Nạp tiền hiện chưa khả dụng. Vui lòng thử lại sau." })}
          />
        ) : (
          <Form form={form} layout="vertical" onFinish={(values) => void onAmountFinish(values)} className="flex flex-col gap-4">
            {gateway ? (
              <PendingTopUps transitAccountId={transitAccountId} refreshToken={pendingRefresh} onResume={resumeOrder} />
            ) : null}
            <QuickAmountChips
              selected={amountValue}
              onPick={(amount) => form.setFieldValue("amountVnd", amount)}
              onCustom={() => {
                form.setFieldValue("amountVnd", undefined)
                document.getElementById("topup-amount")?.focus()
              }}
            />
            <Form.Item<FormValues>
              name="amountVnd"
              className="!mb-0"
              label={t("wallet.amountLabel", { fallback: "Số tiền" })}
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
                id="topup-amount"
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
            <div className="flex gap-2 rounded-xl border border-border bg-surface-muted p-3 text-sm leading-relaxed text-text-muted">
              <InfoCircleOutlined aria-hidden className="mt-0.5 text-primary" />
              <p className="m-0">
                {t("wallet.policy", {
                  fallback: "Số dư sau khi nạp không rút ra tiền mặt. Quẹt mã QR lúc lên xe và lúc xuống xe để chỉ trả đúng quãng đã đi.",
                })}
              </p>
            </div>
            <div className="sticky bottom-[calc(4.5rem+env(safe-area-inset-bottom))] z-20 -mx-4 border-t border-border bg-surface px-4 py-3 md:bottom-0 sm:-mx-5 sm:px-5">
              <Button type="primary" size="large" htmlType="submit" block className="h-12">
                {chosen
                  ? t("wallet.confirmTopUp", { amount: chosen, fallback: "Xác nhận và nạp {{amount}}" })
                  : t("wallet.topUpButton", { fallback: "Nạp tiền" })}
              </Button>
            </div>
          </Form>
        )}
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
        <TopUpReceipt posted={receipt} direct onClose={() => setReceipt(null)} />
      ) : null}
    </FormPanel>
  )
}
