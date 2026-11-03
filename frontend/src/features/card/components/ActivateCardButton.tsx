"use client"

import { Alert, Button } from "antd"
import { useState } from "react"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { activateAppQr } from "../../../services/fareMediumService"
import { ApiError } from "../../../lib/api/apiClient"
import type { FareMedium } from "../../../types/wallet"

export interface ActivateCardButtonProps {
  transitAccountId: string
  onActivated: (card: FareMedium) => void
}

/** T16b when the passenger has no card yet: activates a virtual card (APP_QR) on their own account (UNI-38 Q5). */
export function ActivateCardButton({ transitAccountId, onActivated }: ActivateCardButtonProps) {
  const { t } = useTranslation()
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const activate = () => {
    setLoading(true)
    setError(null)
    activateAppQr(transitAccountId)
      .then(onActivated)
      .catch((err: unknown) => setError(err instanceof ApiError && err.message ? err.message : t("ticket.genericError", { fallback: "Có lỗi xảy ra, vui lòng thử lại" })))
      .finally(() => setLoading(false))
  }

  return (
    <div className="flex flex-col items-center gap-4 p-10 text-center">
      <p className="text-text-muted">{t("card.noCard", { fallback: "Bạn chưa có thẻ nào" })}</p>
      {error && <Alert type="error" showIcon message={error} />}
      <Button type="primary" size="large" loading={loading} onClick={activate}>
        {t("card.createVirtualCard", { fallback: "Tạo thẻ ảo" })}
      </Button>
    </div>
  )
}
