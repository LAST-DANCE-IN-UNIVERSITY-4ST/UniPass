"use client"

import { useCallback, useEffect, useState } from "react"
import Link from "next/link"
import { useRouter, useSearchParams } from "next/navigation"
import { PlusOutlined, WalletOutlined } from "@ant-design/icons"
import { Alert, Button, Skeleton, Tabs } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { getWalletBalance } from "../../../services/walletService"
import type { TopUpChannel } from "../../../types/wallet"
import { METRO_FLAG_FALL_VND } from "../../card/lib/qrPassGate"
import { formatVnd } from "../lib/ledgerLabel"
import { WalletLedgerList } from "./WalletLedgerList"
import { WalletTopUpForm } from "./WalletTopUpForm"

export type WalletTab = "topup" | "ledger"

/** `?tab=` of the wallet screen; anything else opens the statement. */
export function walletTabOf(value: string | null): WalletTab {
  return value === "topup" ? "topup" : "ledger"
}

/** Balance card, then two tabs: top up, and the statement (UNI-80 Q2, Q6, Q7). */
export function WalletPanel() {
  const { t } = useTranslation()
  const router = useRouter()
  const params = useSearchParams()
  const active = walletTabOf(params.get("tab"))
  const [transitAccountId, setTransitAccountId] = useState<string | null>(null)
  const [balanceVnd, setBalanceVnd] = useState<number | null>(null)
  const [openHoldVnd, setOpenHoldVnd] = useState<number | null>(null)
  const [channel, setChannel] = useState<TopUpChannel>("NONE")
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [refreshToken, setRefreshToken] = useState(0)

  const loadBalance = useCallback(
    async (accountId: string) => {
      try {
        const balance = await getWalletBalance(accountId)
        setBalanceVnd(balance.balanceVnd)
        setOpenHoldVnd(balance.openHoldVnd ?? 0)
        setChannel(balance.topUpChannel ?? "NONE")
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

  const rawReturn = params.get("returnTo")
  const returnTo = rawReturn && rawReturn.startsWith("/") && !rawReturn.startsWith("//") ? rawReturn : null
  const openTab = (tab: WalletTab) => {
    const query = new URLSearchParams({ tab })
    if (returnTo) query.set("returnTo", returnTo)
    router.replace(`/wallet?${query.toString()}`)
  }

  return (
    <div className="flex flex-col gap-4">
      <PageHero
        compact
        title={t("wallet.title", { fallback: "Nạp tiền vé" })}
        subtitle={t("wallet.subtitle", { fallback: "Nạp tiền, trả cước và xem lại từng giao dịch." })}
        icon={WalletOutlined}
      />

      <div className="flex flex-wrap gap-4">
        {returnTo ? (
          <Link href={returnTo} className="text-sm font-semibold text-primary">
            {t("wallet.backToOrder", { fallback: "Quay lại xác nhận đơn" })}
          </Link>
        ) : null}
        <Link href="/spending" className="text-sm font-semibold text-primary">
          {t("wallet.spendingLink", { fallback: "Xem thống kê chi tiêu" })}
        </Link>
      </div>

      {error ? <Alert type="error" showIcon title={error} /> : null}

      {loading ? (
        <div className="flex flex-col gap-4">
          <Skeleton active paragraph={{ rows: 2 }} />
          <Skeleton active paragraph={{ rows: 4 }} />
        </div>
      ) : (
        <>
          <section className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-border bg-surface p-5 shadow-card">
            <div className="min-w-0">
              <p className="m-0 text-xs font-medium text-text-muted">{t("wallet.balanceCaption", { fallback: "Số dư" })}</p>
              <p className="m-0 text-3xl font-bold tabular-nums text-primary">{balanceVnd != null ? formatVnd(balanceVnd) : "—"}</p>
              <p className="m-0 mt-1 text-sm text-text-muted">
                {t("wallet.balanceUse", { fallback: "Đi vé lượt và trả vé ngày, tuần, tháng." })}
              </p>
              {balanceVnd != null ? (
                <p
                  className={`m-0 mt-2 inline-flex max-w-full rounded-full px-2.5 py-1 text-xs font-semibold leading-snug ${
                    balanceVnd >= METRO_FLAG_FALL_VND ? "bg-success-soft text-success" : "bg-warning-soft text-text"
                  }`}
                >
                  {balanceVnd >= METRO_FLAG_FALL_VND
                    ? t("wallet.readyToRide", { fallback: "Sẵn sàng đi xe" })
                    : t("wallet.lowBalance", {
                        amount: formatVnd(METRO_FLAG_FALL_VND),
                        fallback: "Số dư dưới {{amount}}. Bạn cần nạp thêm để qua cổng metro.",
                      })}
                </p>
              ) : null}
              {openHoldVnd != null && openHoldVnd > 0 ? (
                <p className="m-0 mt-1 text-sm text-text-muted">
                  {t("wallet.openHoldLabel", { fallback: "Đang tạm giữ" })}: <span className="font-semibold tabular-nums text-text">{formatVnd(openHoldVnd)}</span>
                  <span className="block text-xs">{t("wallet.openHoldHint", { fallback: "Quên quẹt xuống thì khoản này không được hoàn." })}</span>
                </p>
              ) : null}
            </div>
            {active !== "topup" && transitAccountId ? (
              <Button type="primary" size="large" icon={<PlusOutlined />} onClick={() => openTab("topup")}>
                {t("wallet.topUpButton", { fallback: "Nạp tiền" })}
              </Button>
            ) : null}
          </section>

          {transitAccountId ? (
            <Tabs
              activeKey={active}
              onChange={(key) => openTab(walletTabOf(key))}
              items={[
                {
                  key: "ledger",
                  label: t("wallet.tabLedger", { fallback: "Giao dịch" }),
                  children: <WalletLedgerList transitAccountId={transitAccountId} refreshToken={refreshToken} />,
                },
                {
                  key: "topup",
                  label: t("wallet.tabTopUp", { fallback: "Nạp tiền" }),
                  children: (
                    <WalletTopUpForm
                      transitAccountId={transitAccountId}
                      channel={channel}
                      onDone={() => openTab("ledger")}
                      onCredited={(posted) => {
                        setBalanceVnd(posted.balanceVnd)
                        setOpenHoldVnd(posted.openHoldVnd ?? 0)
                        setRefreshToken((n) => n + 1)
                      }}
                    />
                  ),
                },
              ]}
            />
          ) : null}
        </>
      )}
    </div>
  )
}
