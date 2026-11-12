"use client"

import { useEffect, useState } from "react"
import { Button } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listPendingTopUps } from "../../../services/walletService"
import type { TopUpRequestDto } from "../../../types/wallet"
import { formatVnd } from "../lib/ledgerLabel"
import { countdownTone, formatClock, mergePending, remainingSeconds } from "../lib/topUpFlow"

const TONE_CLASS = { normal: "text-info", warning: "text-warning", ended: "text-text-muted" } as const

export interface PendingTopUpsProps {
  transitAccountId: string
  /** Bumped by the parent when the list may have changed (an order was just made or closed). */
  refreshToken: number
  /** "Tiếp tục thanh toán": the parent opens the QR screen of this order again. */
  onResume: (request: TopUpRequestDto) => void
}

/**
 * Top-ups the rider started and has not paid, still inside the payment window, so leaving the QR screen does not lose
 * the order (UNI-83 Q5). Shows nothing when there is none or the list cannot be read.
 */
export function PendingTopUps({ transitAccountId, refreshToken, onResume }: PendingTopUpsProps) {
  const { t } = useTranslation()
  const [items, setItems] = useState<TopUpRequestDto[]>([])
  const [now, setNow] = useState(() => Date.now())

  useEffect(() => {
    let cancelled = false
    void listPendingTopUps(transitAccountId).then(
      (list) => {
        if (!cancelled) setItems(mergePending([], list, Date.now()))
      },
      () => {
        if (!cancelled) setItems([])
      },
    )
    return () => {
      cancelled = true
    }
  }, [transitAccountId, refreshToken])

  useEffect(() => {
    const tick = window.setInterval(() => setNow(Date.now()), 1_000)
    return () => window.clearInterval(tick)
  }, [])

  const open = mergePending([], items, now)
  if (open.length === 0) return null

  return (
    <section className="mb-4" aria-label={t("wallet.pending.title", { fallback: "Đơn nạp đang chờ thanh toán" })}>
      <h3 className="m-0 mb-2 text-sm font-bold uppercase tracking-wide text-text-muted">
        {t("wallet.pending.title", { fallback: "Đơn nạp đang chờ thanh toán" })}
      </h3>
      <ul className="m-0 flex list-none flex-col gap-2 p-0">
        {open.map((request) => {
          const remaining = remainingSeconds(request.expiresAt, now)
          return (
            <li
              key={request.appTransId}
              className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-border bg-surface-muted px-3 py-2.5"
            >
              <div className="min-w-0">
                <div className="font-semibold tabular-nums text-text">{formatVnd(request.amountVnd)}</div>
                <div className={`text-xs tabular-nums ${TONE_CLASS[countdownTone(remaining)]}`}>
                  {t("wallet.pending.remaining", { time: formatClock(remaining), fallback: "Còn {{time}}" })}
                </div>
              </div>
              <Button type="primary" size="small" onClick={() => onResume(request)}>
                {t("wallet.pending.resume", { fallback: "Tiếp tục thanh toán" })}
              </Button>
            </li>
          )
        })}
      </ul>
    </section>
  )
}
