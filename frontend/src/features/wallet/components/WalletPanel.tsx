"use client"

import { useCallback, useEffect, useState } from "react"
import { CheckCircleFilled, WalletOutlined } from "@ant-design/icons"
import { Alert, Skeleton } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { getWalletBalance } from "../../../services/walletService"
import { formatVnd } from "../lib/ledgerLabel"
import { WalletLedgerList } from "./WalletLedgerList"
import { WalletTopUpForm } from "./WalletTopUpForm"

/** Hero card (balance) + top-up form + statement card list — the three jobs of UNI-72 Q7/B. */
export function WalletPanel() {
  const { t } = useTranslation()
  const [transitAccountId, setTransitAccountId] = useState<string | null>(null)
  const [balanceVnd, setBalanceVnd] = useState<number | null>(null)
  const [openHoldVnd, setOpenHoldVnd] = useState<number | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [refreshToken, setRefreshToken] = useState(0)

  const loadBalance = useCallback(
    async (accountId: string) => {
      try {
        const balance = await getWalletBalance(accountId)
        setBalanceVnd(balance.balanceVnd)
        setOpenHoldVnd(balance.openHoldVnd ?? 0)
      } catch (err) {
        setError(err instanceof ApiError && err.message ? err.message : t("wallet.loadError", { fallback: "Không tải được thông tin ví" }))
      }
    },
    [t],
  )

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const account = await fetchMyTransitAccount()
        if (cancelled) return
        setTransitAccountId(account.transitAccountId)
        await loadBalance(account.transitAccountId)
      } catch (err) {
        if (!cancelled) {
          setError(err instanceof ApiError && err.message ? err.message : t("wallet.loadError", { fallback: "Không tải được thông tin ví" }))
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [loadBalance, t])

  if (loading) {
    return (
      <div className="flex flex-col gap-4">
        <Skeleton active paragraph={{ rows: 2 }} />
        <Skeleton active paragraph={{ rows: 4 }} />
      </div>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <PageHero
        title={t("wallet.title", { fallback: "Ví điện tử" })}
        value={
          <span className="flex flex-col">
            <span className="text-xs font-medium">{t("wallet.balanceCaption", { fallback: "Số dư" })}</span>
            <span>{balanceVnd != null ? formatVnd(balanceVnd) : "—"}</span>
            <span className="mt-1 text-sm font-semibold">
              {t("wallet.openHoldLabel", { fallback: "Đang tạm giữ" })}: {openHoldVnd != null ? formatVnd(openHoldVnd) : "—"}
            </span>
            <span className="mt-0.5 text-xs font-normal leading-snug">
              {t("wallet.openHoldHint", { fallback: "Quên quẹt xuống thì khoản này không được hoàn." })}
            </span>
          </span>
        }
        subtitle={t("wallet.subtitle", {
          fallback:
            "Nạp tiền, thanh toán vé và theo dõi sổ cái ví. Số dư là số nguyên đồng do hệ thống trả về.",
        })}
        icon={WalletOutlined}
        badge={
          <span className="inline-flex items-center gap-1 rounded-full bg-surface/20 px-2.5 py-0.5 text-xs font-medium text-text-inverse">
            <CheckCircleFilled aria-hidden />
            {t("wallet.accountVerified", { fallback: "Tài khoản đã xác thực" })}
          </span>
        }
      />

      {error ? <Alert type="error" showIcon title={error} /> : null}

      {transitAccountId ? (
        <>
          <WalletTopUpForm
            transitAccountId={transitAccountId}
            onCredited={(posted) => {
              setBalanceVnd(posted.balanceVnd)
              setOpenHoldVnd(posted.openHoldVnd ?? 0)
              setRefreshToken((n) => n + 1)
            }}
          />
          <WalletLedgerList transitAccountId={transitAccountId} refreshToken={refreshToken} />
        </>
      ) : null}
    </div>
  )
}
