"use client"

import { Button, Modal } from "antd"
import { WalletOutlined } from "@ant-design/icons"
import { useRouter } from "next/navigation"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export interface WalletSetupRequiredModalProps {
  open: boolean
  onClose: () => void
}

/** Shown on the ticket payment step when the wallet has no PIN yet: "Khởi tạo ví" opens the wallet page to set it. */
export function WalletSetupRequiredModal({ open, onClose }: WalletSetupRequiredModalProps) {
  const { t } = useTranslation()
  const router = useRouter()

  const goToWallet = () => {
    onClose()
    router.push("/wallet")
  }

  return (
    <Modal
      title={t("wallet.setupRequired.title", { fallback: "Chưa khởi tạo ví" })}
      open={open}
      onCancel={onClose}
      centered
      width={440}
      destroyOnHidden
      footer={
        <div className="flex justify-end gap-3">
          <Button size="large" onClick={onClose} className="min-w-28 rounded-full">
            {t("wallet.setupRequired.cancel", { fallback: "Hủy" })}
          </Button>
          <Button type="primary" size="large" onClick={goToWallet} className="min-w-28 rounded-full font-semibold">
            {t("wallet.setupRequired.create", { fallback: "Khởi tạo ví" })}
          </Button>
        </div>
      }
    >
      <div className="flex flex-col items-center gap-3 py-2 text-center">
        <span className="flex h-14 w-14 items-center justify-center rounded-full bg-primary-soft text-2xl text-primary">
          <WalletOutlined aria-hidden />
        </span>
        <p className="m-0 text-sm text-text">
          {t("wallet.setupRequired.message", {
            fallback: "Bạn chưa khởi tạo ví. Tạo mã PIN 6 số trong ví để thanh toán vé.",
          })}
        </p>
      </div>
    </Modal>
  )
}
