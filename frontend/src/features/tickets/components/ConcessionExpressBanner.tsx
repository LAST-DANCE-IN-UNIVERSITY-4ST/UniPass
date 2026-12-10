"use client"

import { Alert } from "antd"
import { CheckCircleOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { entitlementDisplayName } from "../../entitlement/lib/entitlementDisplayName"
import { formatUserWhen } from "../../profile/lib/formatUserWhen"

type Props = {
  concession: EntitlementApplicationDto
}

/** Shown on express checkout when an approved concession is already applied to the order price. */
export function ConcessionExpressBanner({ concession }: Props) {
  const { t } = useTranslation()
  const subject = entitlementDisplayName(concession.entitlementCode, t)
  const until = concession.validTo
    ? formatUserWhen(concession.validTo)
    : t("ticket.purchase.concessionOpenEnded", { fallback: "Không giới hạn thời gian" })

  return (
    <Alert
      type="success"
      showIcon
      icon={<CheckCircleOutlined />}
      className="mb-4"
      title={t("ticket.purchase.concessionActiveTitle", {
        fallback: "Miễn giảm đã được áp dụng",
      })}
      description={t("ticket.purchase.concessionActiveHint", {
        subject,
        until,
        fallback: "Hồ sơ {{subject}} đã duyệt. Ưu đãi có hiệu lực đến {{until}}.",
      })}
    />
  )
}