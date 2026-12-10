"use client"

import Link from "next/link"
import { Alert, Button } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"

/** The citizen ID is already on file and waiting for staff. Do not send the rider back to the upload screen. */
export function IdentityPendingNotice() {
  const { t } = useTranslation()
  return (
    <Alert
      type="info"
      showIcon
      title={t("identity.qrPendingTitle", { fallback: "Căn cước đã nộp" })}
      description={t("identity.seniorReviewWait", {
        fallback:
          "Quý khách vui lòng chờ kiểm tra trong 1 đến 3 ngày làm việc. Trong lúc chờ, quý khách hãy dùng CCCD gắn chip hoặc VNeID để đi xe.",
      })}
    />
  )
}

/** Tells a rider without a verified citizen ID that the QR code for riding with the wallet comes after the verification. */
export function IdentityRequiredNotice() {
  const { t } = useTranslation()
  return (
    <Alert
      type="warning"
      showIcon
      title={t("identity.requiredForQrTitle", { fallback: "Cần xác thực căn cước để nhận mã QR đi xe" })}
      description={t("identity.requiredForQrBody", {
        fallback: "Số dư trong ví chỉ dùng để đi xe khi tài khoản đã có mã QR. Xác thực căn cước một lần là có mã QR ngay.",
      })}
      action={
        <Link href="/verify-identity">
          <Button size="small" type="primary">
            {t("identity.requiredForQrAction", { fallback: "Xác thực ngay" })}
          </Button>
        </Link>
      }
    />
  )
}
