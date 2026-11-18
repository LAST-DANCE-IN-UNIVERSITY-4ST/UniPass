"use client"

import { useState } from "react"
import { Alert, Button } from "antd"
import { IdcardOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { PassengerIdentityStatusDto } from "../../../types/identity"
import { IdentityVerifySection } from "../../identity/components/IdentityVerifySection"
import { PurchaseStepShell } from "./PurchaseStepShell"

type Props = {
  onContinue: () => void
}

/**
 * Step 2 of buying a ticket: the citizen ID. The existing section reads the CCCD photos and files the application. The buyer goes on
 * once it is filed (PENDING) or approved; a pending file buys a standard-price ticket only (UNI-90 Q12).
 */
export function PurchaseIdentityStep({ onContinue }: Props) {
  const { t } = useTranslation()
  const [status, setStatus] = useState<PassengerIdentityStatusDto | null>(null)
  const canContinue =
    status !== null &&
    (status.verifiedEnoughForEntitlement || status.reviewStatus === "APPROVED" || status.reviewStatus === "PENDING")

  return (
    <PurchaseStepShell
      icon={IdcardOutlined}
      title={t("ticket.purchase.identityTitle", { fallback: "Xác thực căn cước công dân" })}
      subtitle={t("ticket.purchase.identitySubtitle", {
        fallback: "Thông tin căn cước dùng để xác nhận chủ thẻ và xét miễn, giảm giá vé.",
      })}
      footer={
        <Button type="primary" size="large" disabled={!canContinue} onClick={onContinue} className="h-12 min-w-56 rounded-full font-semibold">
          {t("ticket.purchase.continue", { fallback: "Tiếp tục" })}
        </Button>
      }
    >
      <IdentityVerifySection onStatusChange={setStatus} />
      {status?.reviewStatus === "PENDING" && !status.verifiedEnoughForEntitlement ? (
        <Alert
          type="info"
          showIcon
          title={t("ticket.purchase.identityPending", {
            fallback: "Hồ sơ đang chờ duyệt. Bạn vẫn mua được vé giá thường. Vé ưu tiên và vé miễn phí cần hồ sơ đã duyệt.",
          })}
        />
      ) : null}
    </PurchaseStepShell>
  )
}
