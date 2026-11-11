"use client"

import { useEffect, useRef, useState } from "react"
import Link from "next/link"
import { useSearchParams } from "next/navigation"
import { Alert, Button, Result, Skeleton } from "antd"
import { FormPanel } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { confirmGatewayReturn, getTopUpRequest, getWalletBalance } from "../../../services/walletService"
import type { TopUpRequestDto, WalletBalanceDto } from "../../../types/wallet"
import { formatVnd } from "../lib/ledgerLabel"
import { TopUpReceipt } from "./TopUpReceipt"

const POLL_INTERVAL_MS = 3_000
const MAX_POLLS = 8

/**
 * Result of a top-up after the browser came back from the gateway. The server checks the signature and asks the gateway
 * for the real outcome; the screen only shows what it returns and never decides that money arrived (UNI-79 Q11, Q12, Q13).
 */
export function TopUpResultPanel() {
  const { t } = useTranslation()
  const searchParams = useSearchParams()
  const query = searchParams.toString()
  const [request, setRequest] = useState<TopUpRequestDto | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [balance, setBalance] = useState<WalletBalanceDto | null>(null)
  const [showReceipt, setShowReceipt] = useState(false)
  const started = useRef(false)

  useEffect(() => {
    if (started.current) return
    started.current = true
    let cancelled = false
    const wait = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms))

    const run = async () => {
      if (!searchParams.get("app_trans_id")) {
        setError(t("wallet.result.missingData", { fallback: "Không có dữ liệu thanh toán trên đường dẫn này." }))
        return
      }
      try {
        let current = await confirmGatewayReturn(query)
        if (cancelled) return
        setRequest(current)
        for (let i = 0; i < MAX_POLLS && current.status === "PENDING"; i += 1) {
          await wait(POLL_INTERVAL_MS)
          if (cancelled) return
          current = await getTopUpRequest(current.transitAccountId, current.paymentId)
          setRequest(current)
        }
        if (current.status === "SUCCEEDED") {
          const latest = await getWalletBalance(current.transitAccountId)
          if (!cancelled) setBalance({ ...latest, postedAmountVnd: current.amountVnd })
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof ApiError && err.message
              ? err.message
              : t("wallet.result.loadError", { fallback: "Không đọc được kết quả thanh toán" }),
          )
        }
      }
    }
    void run()
    return () => {
      cancelled = true
    }
  }, [query, searchParams, t])

  if (error) {
    return (
      <FormPanel>
        <div className="p-4 sm:p-5">
          <Alert type="error" showIcon title={error} className="mb-3" />
          <Link href="/wallet">
            <Button type="primary">{t("wallet.result.backToWallet", { fallback: "Về ví của tôi" })}</Button>
          </Link>
        </div>
      </FormPanel>
    )
  }

  if (!request) {
    return (
      <FormPanel>
        <div className="p-4 sm:p-5">
          <Skeleton active paragraph={{ rows: 3 }} />
        </div>
      </FormPanel>
    )
  }

  const amount = formatVnd(request.amountVnd)
  const status = request.status
  const resultStatus = status === "SUCCEEDED" ? "success" : status === "PENDING" ? "info" : "error"
  const title =
    status === "SUCCEEDED"
      ? t("wallet.result.success", { amount, fallback: "Nạp {{amount}} vào ví thành công" })
      : status === "PENDING"
        ? t("wallet.result.pending", { fallback: "Đang chờ cổng thanh toán xác nhận" })
        : status === "CANCELLED"
          ? t("wallet.result.cancelled", { fallback: "Bạn đã huỷ thanh toán, ví chưa được cộng tiền" })
          : t("wallet.result.failed", { fallback: "Thanh toán không thành công, ví chưa được cộng tiền" })

  return (
    <FormPanel>
      <div className="p-4 sm:p-5">
        {request.sandbox ? (
          <Alert
            type="info"
            showIcon
            title={t("wallet.sandboxNotice", {
              fallback: "SANDBOX: giao dịch thử nghiệm qua cổng ZaloPay, tiền giả lập, không phải tiền thật.",
            })}
            className="mb-3"
          />
        ) : null}
        <Result
          status={resultStatus}
          title={title}
          subTitle={
            status === "PENDING"
              ? t("wallet.result.pendingHint", {
                  fallback: "Nếu bạn đã thanh toán, số dư sẽ được cập nhật ngay khi cổng xác nhận. Có thể xem lại trong Ví của tôi.",
                })
              : undefined
          }
          extra={[
            status === "SUCCEEDED" && balance ? (
              <Button key="receipt" onClick={() => setShowReceipt(true)}>
                {t("wallet.result.viewReceipt", { fallback: "Xem biên lai" })}
              </Button>
            ) : null,
            <Link key="wallet" href="/wallet">
              <Button type="primary">{t("wallet.result.backToWallet", { fallback: "Về ví của tôi" })}</Button>
            </Link>,
          ]}
        />
      </div>
      {showReceipt && balance ? <TopUpReceipt posted={balance} sandbox={request.sandbox} onClose={() => setShowReceipt(false)} /> : null}
    </FormPanel>
  )
}
