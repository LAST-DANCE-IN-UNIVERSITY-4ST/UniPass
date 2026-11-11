"use client"

import { useCallback, useEffect, useRef, useState } from "react"
import Link from "next/link"
import { useSearchParams } from "next/navigation"
import { Alert, Button, Descriptions, Result, Skeleton } from "antd"
import { FormPanel } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { confirmGatewayReturn, getWalletBalance } from "../../../services/walletService"
import type { TopUpReturnDto, WalletBalanceDto } from "../../../types/wallet"
import { formatVnd } from "../lib/ledgerLabel"
import { TopUpReceipt } from "./TopUpReceipt"

const POLL_INTERVAL_MS = 3_000
const MAX_POLLS = 8

function expiryLabel(iso: string): string {
  const parsed = new Date(iso)
  if (Number.isNaN(parsed.getTime())) return "—"
  return parsed.toLocaleString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh", hour12: false })
}

/**
 * Result of a top-up after the browser came back from the gateway. The server asks the gateway for the real outcome
 * (at most once every 2 seconds per order); the screen only shows what it returns and never decides that money arrived
 * (UNI-79 Q11–Q13, UNI-80 Q6, Q13). While the order is open the rider can check again by hand.
 */
export function TopUpResultPanel() {
  const { t } = useTranslation()
  const searchParams = useSearchParams()
  const query = searchParams.toString()
  const appTransId = searchParams.get("app_trans_id")
  const [result, setResult] = useState<TopUpReturnDto | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [balance, setBalance] = useState<WalletBalanceDto | null>(null)
  const [showReceipt, setShowReceipt] = useState(false)
  const [checking, setChecking] = useState(false)
  const generation = useRef(0)

  const loadBalance = useCallback(async (amountVnd: number, run: number) => {
    const account = await fetchMyTransitAccount()
    const latest = await getWalletBalance(account.transitAccountId)
    if (generation.current === run) setBalance({ ...latest, postedAmountVnd: amountVnd })
  }, [])

  // One round: ask the server, then wait and ask again while the order is still PENDING.
  const check = useCallback(
    async (polls: number) => {
      generation.current += 1
      const run = generation.current
      const wait = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms))
      setChecking(true)
      setError(null)
      try {
        let current = await confirmGatewayReturn(query)
        if (generation.current !== run) return
        setResult(current)
        for (let i = 0; i < polls && current.status === "PENDING"; i += 1) {
          await wait(POLL_INTERVAL_MS)
          if (generation.current !== run) return
          current = await confirmGatewayReturn(query)
          if (generation.current !== run) return
          setResult(current)
        }
        if (current.status === "SUCCEEDED") await loadBalance(current.amountVnd, run)
      } catch (err) {
        if (generation.current === run) {
          setError(
            err instanceof ApiError && err.message
              ? err.message
              : t("wallet.result.loadError", { fallback: "Không đọc được kết quả thanh toán" }),
          )
        }
      } finally {
        if (generation.current === run) setChecking(false)
      }
    },
    [query, loadBalance, t],
  )

  useEffect(() => {
    if (!appTransId) return
    void check(MAX_POLLS)
    return () => {
      generation.current += 1
    }
  }, [appTransId, check])

  if (!appTransId) {
    return (
      <FormPanel>
        <div className="p-4 sm:p-5">
          <Alert
            type="error"
            showIcon
            title={t("wallet.result.missingData", { fallback: "Không có dữ liệu thanh toán trên đường dẫn này." })}
            className="mb-3"
          />
          <Link href="/wallet">
            <Button type="primary">{t("wallet.result.backToWallet", { fallback: "Về ví của tôi" })}</Button>
          </Link>
        </div>
      </FormPanel>
    )
  }

  if (error && !result) {
    return (
      <FormPanel>
        <div className="p-4 sm:p-5">
          <Alert type="error" showIcon title={error} className="mb-3" />
          <div className="flex flex-wrap gap-2">
            <Button onClick={() => void check(0)} loading={checking}>
              {t("wallet.result.checkAgain", { fallback: "Kiểm tra lại" })}
            </Button>
            <Link href="/wallet">
              <Button type="primary">{t("wallet.result.backToWallet", { fallback: "Về ví của tôi" })}</Button>
            </Link>
          </div>
        </div>
      </FormPanel>
    )
  }

  if (!result) {
    return (
      <FormPanel>
        <div className="p-4 sm:p-5">
          <Skeleton active paragraph={{ rows: 3 }} />
        </div>
      </FormPanel>
    )
  }

  const amount = formatVnd(result.amountVnd)
  const status = result.status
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
        {result.sandbox ? (
          <Alert
            type="info"
            showIcon
            title={t("wallet.sandboxNotice", {
              fallback: "SANDBOX: tiền giả lập qua cổng ZaloPay, không phải tiền thật.",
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
                  fallback:
                    "Nếu bạn đã thanh toán, số dư sẽ được cập nhật ngay khi cổng xác nhận. Trên máy tính, quét mã QR bằng app ZaloPay Sandbox.",
                })
              : undefined
          }
          extra={[
            status === "PENDING" ? (
              <Button key="again" loading={checking} onClick={() => void check(0)}>
                {t("wallet.result.checkAgain", { fallback: "Kiểm tra lại" })}
              </Button>
            ) : null,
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
        <Descriptions column={1} size="small" bordered className="mx-auto max-w-md">
          <Descriptions.Item label={t("wallet.result.amountLabel", { fallback: "Số tiền" })}>{amount}</Descriptions.Item>
          <Descriptions.Item label={t("wallet.result.orderCodeLabel", { fallback: "Mã giao dịch" })}>
            <code className="font-mono text-xs break-all">{result.appTransId}</code>
          </Descriptions.Item>
          {status === "PENDING" ? (
            <Descriptions.Item label={t("wallet.result.expiresLabel", { fallback: "Hạn thanh toán" })}>
              {expiryLabel(result.expiresAt)}
            </Descriptions.Item>
          ) : null}
        </Descriptions>
      </div>
      {showReceipt && balance ? (
        <TopUpReceipt
          posted={balance}
          sandbox={result.sandbox}
          reference={result.appTransId}
          paidAt={result.paidAt}
          balanceIsCurrent
          onClose={() => setShowReceipt(false)}
        />
      ) : null}
    </FormPanel>
  )
}
