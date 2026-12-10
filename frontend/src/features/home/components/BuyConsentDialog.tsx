"use client"

import { useEffect, useState } from "react"
import { InfoCircleFilled } from "@ant-design/icons"
import { Button, Modal } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { EkycConsentCheckbox, EkycTermsScroll } from "../../consent/components/EkycDataConsent"

type Props = {
  open: boolean
  onCancel: () => void
  onAccepted: () => void
}

const MODAL_TERMS_ID = "buy-consent-terms"

/** Shown as soon as the rider taps Buy. The terms stay on screen, and Xác thực stays off until the box is ticked. */
export function BuyConsentDialog({ open, onCancel, onAccepted }: Props) {
  const { t } = useTranslation()
  const [checked, setChecked] = useState(false)

  useEffect(() => {
    if (open) setChecked(false)
  }, [open])

  return (
    <Modal
      open={open}
      centered
      destroyOnHidden
      closable={false}
      mask={{ closable: false }}
      width={440}
      onCancel={onCancel}
      title={
        <div className="flex flex-col items-center gap-2 pt-1 text-center">
          <InfoCircleFilled className="text-3xl text-info" />
          <span className="text-base font-bold text-text">
            {t("privacy.ekycTitle", { fallback: "Thông báo xác thực tài khoản" })}
          </span>
        </div>
      }
      footer={
        <div className="grid grid-cols-2 gap-3">
          <Button color="primary" variant="outlined" onClick={onCancel}>
            {t("home.buyConsentLater", { fallback: "Để sau" })}
          </Button>
          <Button type="primary" disabled={!checked} onClick={onAccepted}>
            {t("home.buyConsentConfirm", { fallback: "Xác thực" })}
          </Button>
        </div>
      }
    >
      <div className="flex flex-col gap-3">
        <EkycTermsScroll scrollId={MODAL_TERMS_ID} />
        <EkycConsentCheckbox checked={checked} onChange={setChecked} termsScrollId={MODAL_TERMS_ID} />
      </div>
    </Modal>
  )
}