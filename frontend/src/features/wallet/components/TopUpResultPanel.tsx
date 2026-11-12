"use client"

import { useCallback, useEffect, useRef, useState } from "react"
import Link from "next/link"
import { useRouter, useSearchParams } from "next/navigation"
import { Alert, Button, Skeleton } from "antd"
import { FormPanel } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { confirmGatewayReturn, getWalletBalance } from "../../../services/walletService"
import type { TopUpReturnDto, WalletBalanceDto } from "../../../types/wallet"
import { TopUpOutcome, type OutcomeKind } from "./TopUpOutcome"
import { TopUpReceipt } from "./TopUpReceipt"

const POLL_INTERVAL_MS = 3_000
const MAX_POLLS = 8

/**
 * Result of a top-up after the browser came back from the gateway. The server asks the gateway for the real outcome
 * (at most once every 2 seconds per order); the screen only shows what it returns and never decides that money arrived
 * (UNI-79 Q11–Q13, UNI-80 Q6, Q13). While the order is open the rider can check again by hand.
 */
export function TopUpResultPanel() {
  const { t } = useTranslation()
  const router = useRouter()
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

  const kind: OutcomeKind =
    result.status === "SUCCEEDED" ? "paid" : result.status === "PENDING" ? "pending" : "failed"

  return (
    <FormPanel>
      <TopUpOutcome
        kind={kind}
        amountVnd={result.amountVnd}
        appTransId={result.appTransId}
        paidAt={result.paidAt}
        balanceVnd={balance?.balanceVnd ?? null}
        sandbox={result.sandbox}
        checking={checking}
        onCheckAgain={() => void check(0)}
        onBackToWallet={() => router.push("/wallet?tab=ledger")}
        onTopUpMore={() => router.push("/wallet?tab=topup")}
        onReceipt={balance ? () => setShowReceipt(true) : undefined}
        onRestart={() => router.push("/wallet?tab=topup")}
      />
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
