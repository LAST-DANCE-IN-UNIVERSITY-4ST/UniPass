"use client"

import { useCallback, useEffect, useState } from "react"
import { Alert, Button, Card, Skeleton, Space, Tag } from "antd"
import { LockOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { getWalletPinStatus } from "../../../services/walletService"
import type { WalletPinStatusDto } from "../../../types/wallet"
import { WalletPinSetupForm } from "../../wallet/components/WalletPinSetupForm"

/**
 * The wallet PIN: whether it is set, a lockout if there is one, and the form to set or change it. The PIN now confirms every ticket
 * payment as well as every top-up, so a rider finds it here without going through a top-up first (UNI-90 Q15).
 */
export function ProfilePinCard() {
  const { t, locale } = useTranslation()
  const [accountId, setAccountId] = useState<string | null>(null)
  const [status, setStatus] = useState<WalletPinStatusDto | null>(null)
  const [failed, setFailed] = useState(false)
  const [editing, setEditing] = useState(false)

  const load = useCallback(async () => {
    try {
      const account = await fetchMyTransitAccount()
      setAccountId(account.transitAccountId)
      setStatus(await getWalletPinStatus(account.transitAccountId))
      setFailed(false)
    } catch {
      setFailed(true)
    }
  }, [])

  useEffect(() => {
    void load()
  }, [load])

  const locked = status?.lockedUntil ? new Date(status.lockedUntil).getTime() > Date.now() : false

  return (
    <Card
      title={
        <Space size={8}>
          <LockOutlined className="text-primary text-base" />
          <span className="font-semibold text-text">{t("profile.pin.title", { fallback: "Mã PIN ví" })}</span>
        </Space>
      }
      className="rounded-lg border-border bg-surface h-full"
    >
      {failed ? (
        <Alert type="info" showIcon title={t("profile.pin.loadFailed", { fallback: "Chưa tải được trạng thái mã PIN. Vui lòng thử lại sau." })} />
      ) : status === null || accountId === null ? (
        <Skeleton active paragraph={{ rows: 2 }} />
      ) : editing ? (
        <WalletPinSetupForm
          transitAccountId={accountId}
          isSet={status.pinSet}
          onDone={() => {
            setEditing(false)
            void load()
          }}
        />
      ) : (
        <div className="flex flex-col gap-3">
          <div className="flex items-center gap-2">
            <Tag color={status.pinSet ? "success" : "warning"} className="!m-0 font-semibold">
              {status.pinSet ? t("profile.pin.set", { fallback: "Đã đặt mã PIN" }) : t("profile.pin.notSet", { fallback: "Chưa đặt mã PIN" })}
            </Tag>
          </div>
          <p className="m-0 text-sm text-text-muted">
            {status.pinSet
              ? t("profile.pin.setHint", { fallback: "Mã PIN 6 số xác nhận mỗi lần nạp tiền và thanh toán vé từ ví. Không chia sẻ mã này cho ai." })
              : t("profile.pin.notSetHint", { fallback: "Cần đặt mã PIN 6 số trước khi nạp tiền hoặc thanh toán vé từ ví." })}
          </p>
          {locked && status.lockedUntil ? (
            <Alert
              type="warning"
              showIcon
              title={t("profile.pin.locked", {
                fallback: "Mã PIN tạm khóa do nhập sai nhiều lần, thử lại sau {{time}}.",
                time: new Date(status.lockedUntil).toLocaleTimeString(locale === "en" ? "en-GB" : "vi-VN", { hour: "2-digit", minute: "2-digit" }),
              })}
            />
          ) : null}
          <Button type={status.pinSet ? "default" : "primary"} onClick={() => setEditing(true)}>
            {status.pinSet ? t("profile.pin.change", { fallback: "Đổi mã PIN" }) : t("profile.pin.setup", { fallback: "Đặt mã PIN" })}
          </Button>
        </div>
      )}
    </Card>
  )
}
