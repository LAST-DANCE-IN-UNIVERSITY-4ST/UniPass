"use client"

import { Alert, Spin, Tag } from "antd"
import { useEffect, useState } from "react"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { fetchMyFareMedia } from "../../../services/fareMediumService"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import type { FareMedium } from "../../../types/wallet"
import { ActivateCardButton } from "./ActivateCardButton"
import { QrDisplay } from "./QrDisplay"

type View =
  | { name: "loading" }
  | { name: "noAccount" }
  | { name: "noCard"; transitAccountId: string }
  | { name: "card"; card: FareMedium }

const STATUS_LABEL: Record<string, { key: string; fallback: string }> = {
  ACTIVE: { key: "card.statusActive", fallback: "Đang hoạt động" },
  BLOCKED: { key: "card.statusBlocked", fallback: "Đã khóa" },
  LOST: { key: "card.statusLost", fallback: "Đã báo mất" },
  EXPIRED: { key: "card.statusExpired", fallback: "Đã hết hạn" },
}

/** T16b: Thẻ của tôi, QR 30 giây (M, phụ thuộc T6). */
export function MyCardView() {
  const { t } = useTranslation()
  const [view, setView] = useState<View>({ name: "loading" })

  useEffect(() => {
    let cancelled = false
    fetchMyTransitAccount()
      .then(async (account) => {
        const cards = await fetchMyFareMedia()
        if (cancelled) return
        const active = cards.find((card) => card.status === "ACTIVE")
        setView(active ? { name: "card", card: active } : { name: "noCard", transitAccountId: account.transitAccountId })
      })
      .catch(() => {
        if (!cancelled) setView({ name: "noAccount" })
      })
    return () => {
      cancelled = true
    }
  }, [])

  if (view.name === "loading") {
    return (
      <div className="flex justify-center p-10">
        <Spin />
      </div>
    )
  }

  if (view.name === "noAccount") {
    return <Alert type="error" showIcon message={t("ticket.genericError", { fallback: "Có lỗi xảy ra, vui lòng thử lại" })} />
  }

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-xl font-bold text-text">{t("card.title", { fallback: "Thẻ của tôi" })}</h1>
      {view.name === "noCard" && (
        <ActivateCardButton
          transitAccountId={view.transitAccountId}
          onActivated={(card) => setView({ name: "card", card })}
        />
      )}
      {view.name === "card" && (
        <div className="flex flex-col items-center gap-4 rounded-xl border border-border bg-surface p-6">
          <div className="flex items-center gap-2">
            <span className="text-text font-medium">
              {view.card.mediumType === "APP_QR"
                ? t("card.virtualCardLabel", { fallback: "Thẻ ảo (QR)" })
                : t("card.physicalCardLabel", { fallback: "Thẻ vật lý" })}
            </span>
            <Tag color="success">
              {t(STATUS_LABEL[view.card.status]?.key ?? "", { fallback: STATUS_LABEL[view.card.status]?.fallback ?? view.card.status })}
            </Tag>
          </div>
          <span className="text-text-muted text-sm">
            {t("card.tokenLast4Label", { fallback: "Số cuối" })}: {view.card.tokenLast4}
          </span>
          {view.card.mediumType === "APP_QR" && <QrDisplay fareMediumId={view.card.fareMediumId} />}
        </div>
      )}
    </div>
  )
}
