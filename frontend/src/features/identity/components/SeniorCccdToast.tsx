"use client"

import { BulbOutlined, CheckCircleFilled } from "@ant-design/icons"
import { Button, Modal } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"

type Props = {
  open: boolean
  onClose: () => void
}

function ReceiptRow({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex items-start justify-between gap-4 border-b border-border py-2.5 text-sm">
      <dt className="text-text-muted">{label}</dt>
      <dd className="m-0 max-w-[60%] text-right font-medium text-text">{value}</dd>
    </div>
  )
}

/** Pale note so a senior can still ride with a chip ID or VNeID while the app card is under review. */
export function SeniorWaitTip({ text }: { text?: string }) {
  const { t } = useTranslation()
  return (
    <p className="m-0 flex items-start gap-2 rounded-lg border border-warning bg-warning-soft px-3 py-3 text-lg leading-snug text-text">
      <BulbOutlined className="mt-1 shrink-0 text-warning" aria-hidden />
      <span>
        {text ??
          t("identity.ocrSeniorTip", {
            fallback:
              "Mẹo nhỏ: Trong lúc chờ duyệt, quý khách mang CCCD gắn chip hoặc mở VNeID để quét lên xe buýt và tàu điện, đi miễn phí ngay hôm nay.",
          })}
      </span>
    </p>
  )
}

/** Receipt-style notice after CCCD photos show age 60 or older. Same slip as a wallet top-up. */
export function SeniorCccdToast({ open, onClose }: Props) {
  const { t } = useTranslation()

  return (
    <Modal
      title={t("identity.ocrSeniorTitle", { fallback: "Hồ sơ đã tiếp nhận" })}
      open={open}
      onCancel={onClose}
      footer={null}
      centered
      width={440}
      destroyOnHidden
    >
      <div className="flex flex-col items-center gap-1 pb-3 text-center">
        <span className="flex h-14 w-14 items-center justify-center rounded-full bg-success-soft text-3xl text-success">
          <CheckCircleFilled aria-hidden />
        </span>
        <p className="m-0 text-xs text-text-muted">{t("identity.ocrSeniorBrand", { fallback: "UniPass" })}</p>
        <p className="m-0 text-3xl font-bold text-primary">{t("identity.ocrSeniorHeroValue", { fallback: "Đang kiểm tra" })}</p>
        <p className="m-0 text-sm text-text">
          {t("identity.ocrSeniorSummary", {
            fallback: "Đang đối chiếu ảnh chân dung và căn cước. Tối đa 1 đến 3 ngày làm việc.",
          })}
        </p>
      </div>
      <dl className="m-0 border-t border-border">
        <ReceiptRow label={t("identity.ocrSeniorRowPaper", { fallback: "Giấy tờ" })} value={t("identity.ocrSeniorRowPaperValue", { fallback: "Căn cước công dân" })} />
        <ReceiptRow label={t("identity.ocrSeniorRowGroup", { fallback: "Đối tượng" })} value={t("identity.ocrSeniorRowGroupValue", { fallback: "Người cao tuổi" })} />
        <ReceiptRow
          label={t("identity.ocrSeniorRowFare", { fallback: "Giá vé" })}
          value={t("identity.ocrSeniorRowFareValue", { fallback: "Miễn phí sau khi được duyệt" })}
        />
        <ReceiptRow
          label={t("identity.ocrSeniorRowPay", { fallback: "Thanh toán" })}
          value={t("identity.ocrSeniorRowPayValue", { fallback: "Không thu tiền" })}
        />
      </dl>
      <div className="mt-4">
        <SeniorWaitTip />
      </div>
      <Button type="primary" size="large" block onClick={onClose} className="mt-4">
        {t("identity.ocrSeniorDone", { fallback: "Đã hiểu" })}
      </Button>
    </Modal>
  )
}
