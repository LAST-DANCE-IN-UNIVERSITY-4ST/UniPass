"use client"

import { Alert } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"

/**
 * The refund policy a buyer sees before paying: a concession counts from the day it is approved, and a month pass bought
 * earlier gets the price difference back for the days from that day. The words state the rule of the server; nothing is computed
 * here (UNI-90 SPECS 4b R13).
 */
export function ConcessionRefundPolicyNote() {
  const { t } = useTranslation()
  return (
    <Alert
      type="info"
      showIcon
      title={t("ticket.refundPolicy.title", { fallback: "Mua vé khi hồ sơ miễn giảm chưa được duyệt" })}
      description={
        <span className="text-sm leading-relaxed">
          {t("ticket.refundPolicy.body", {
            fallback:
              "Miễn giảm có hiệu lực từ lúc hồ sơ được duyệt. Nếu bạn mua vé tháng trước đó, bạn trả giá đầy đủ. Khi hồ sơ được duyệt, UniPass hoàn phần chênh lệch giá vào ví cho những ngày còn lại kể từ ngày duyệt, theo công thức: chênh lệch giá × số ngày còn lại ÷ tổng số ngày của vé, làm tròn xuống đến đồng. Vé chưa quẹt lần đầu được hoàn đủ chênh lệch. Những ngày đã đi trước khi được duyệt không được hoàn. Bạn nhận email và thông báo kèm hóa đơn hoàn tiền.",
          })}
        </span>
      }
    />
  )
}
