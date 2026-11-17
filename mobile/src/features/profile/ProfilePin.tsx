import { useCallback, useEffect, useState } from "react"
import { AlertBox, Button, Card, Skeleton, Tag, Text } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { fetchMyTransitAccount } from "../../services/transitAccountService"
import { getWalletPinStatus } from "../../services/walletService"
import type { WalletPinStatusDto } from "../../types/wallet"
import { PinSetupSheet } from "../wallet/PinSheet"

/** The wallet PIN: set or not, a lockout, and set or change it. The PIN confirms every ticket payment and every top-up (UNI-90 Q15). */
export function ProfilePin() {
  const { t } = useTranslation()
  const [accountId, setAccountId] = useState<string | null>(null)
  const [status, setStatus] = useState<WalletPinStatusDto | null>(null)
  const [failed, setFailed] = useState(false)
  const [open, setOpen] = useState(false)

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
    <Card style={{ gap: 12 }}>
      <Text variant="heading">{t("profile.pin.title", { fallback: "Mã PIN ví" })}</Text>
      {failed ? (
        <AlertBox kind="info" message={t("profile.pin.loadFailed", { fallback: "Chưa tải được trạng thái mã PIN. Vui lòng thử lại sau." })} />
      ) : status === null || accountId === null ? (
        <Skeleton rows={2} />
      ) : (
        <>
          <Tag tone={status.pinSet ? "success" : "warning"} label={status.pinSet ? t("profile.pin.set", { fallback: "Đã đặt mã PIN" }) : t("profile.pin.notSet", { fallback: "Chưa đặt mã PIN" })} />
          <Text variant="muted">
            {status.pinSet
              ? t("profile.pin.setHint", { fallback: "Mã PIN 6 số xác nhận mỗi lần nạp tiền và thanh toán vé từ ví. Không chia sẻ mã này cho ai." })
              : t("profile.pin.notSetHint", { fallback: "Cần đặt mã PIN 6 số trước khi nạp tiền hoặc thanh toán vé từ ví." })}
          </Text>
          {locked ? <AlertBox kind="warning" message={t("profile.pin.locked", { fallback: "Mã PIN tạm khóa do nhập sai nhiều lần, thử lại sau {{time}}.", time: new Date(status.lockedUntil ?? "").toLocaleTimeString("vi-VN", { hour: "2-digit", minute: "2-digit" }) })} /> : null}
          <Button kind={status.pinSet ? undefined : "primary"} title={status.pinSet ? t("profile.pin.change", { fallback: "Đổi mã PIN" }) : t("profile.pin.setup", { fallback: "Đặt mã PIN" })} onPress={() => setOpen(true)} />
          <PinSetupSheet
            visible={open}
            transitAccountId={accountId}
            isSet={status.pinSet}
            onClose={() => setOpen(false)}
            onDone={() => {
              setOpen(false)
              void load()
            }}
          />
        </>
      )}
    </Card>
  )
}
