import { useEffect, useState } from "react"
import { AlertBox, Button, OtpField, Sheet, Text } from "../../components/ui"
import { ApiError } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { setWalletPin } from "../../services/walletService"

/** Set the wallet PIN the first time (6 digits, typed twice), MoMo-style (UNI-75 Q8). */
export function PinSetupSheet({ visible, transitAccountId, onClose, onDone, isSet = false }: { visible: boolean; transitAccountId: string; onClose: () => void; onDone: () => void; isSet?: boolean }) {
  const { t } = useTranslation()
  const [pin, setPin] = useState("")
  const [confirm, setConfirm] = useState("")
  // A PIN that already exists is changed only with the current one (the same rule as the web form).
  const [current, setCurrent] = useState("")
  const [error, setError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)

  const save = async () => {
    if (pin.length !== 6) return setError(t("wallet.pin.digitsRule", { fallback: "Mã PIN gồm đúng 6 chữ số" }))
    if (pin !== confirm) return setError(t("wallet.pin.mismatch", { fallback: "Mã PIN nhập lại không khớp" }))
    setSaving(true)
    setError(null)
    try {
      await setWalletPin(transitAccountId, pin, isSet ? current : undefined)
      setCurrent("")
      setPin("")
      setConfirm("")
      onDone()
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("wallet.pin.setError", { fallback: "Thiết lập mã PIN thất bại" }))
    } finally {
      setSaving(false)
    }
  }

  return (
    <Sheet visible={visible} title={isSet ? t("wallet.pin.changeTitle", { fallback: "Đổi mã PIN ví" }) : t("wallet.pin.setupTitle", { fallback: "Thiết lập mã PIN ví" })} onClose={onClose}>
      <Text variant="muted">{t("wallet.pin.setupHint", { fallback: "Mã PIN 6 số dùng để xác nhận mỗi lần nạp tiền và thanh toán vé từ ví." })}</Text>
      {error ? <AlertBox kind="error" message={error} /> : null}
      {isSet ? <OtpField secure label={t("wallet.pin.currentLabel", { fallback: "Mã PIN hiện tại" })} value={current} onChange={setCurrent} /> : null}
      <OtpField secure label={t("wallet.pin.newLabel", { fallback: "Mã PIN mới" })} value={pin} onChange={setPin} />
      <OtpField secure label={t("wallet.pin.confirmLabel", { fallback: "Nhập lại mã PIN mới" })} value={confirm} onChange={setConfirm} />
      <Button kind="primary" loading={saving} title={t("wallet.pin.setupNow", { fallback: "Thiết lập mã PIN ngay" })} onPress={() => void save()} />
    </Sheet>
  )
}

/** Asks for the wallet PIN to confirm one top-up. The caller does the work and returns the error text, or null on success. */
export function PinConfirmSheet({
  visible,
  amountText,
  submitting,
  error,
  onClose,
  onConfirm,
}: {
  visible: boolean
  amountText: string
  submitting: boolean
  error: string | null
  onClose: () => void
  onConfirm: (pin: string) => void
}) {
  const { t } = useTranslation()
  const [pin, setPin] = useState("")
  // A closed sheet forgets the digits, so the next amount starts empty.
  useEffect(() => {
    if (!visible) setPin("")
  }, [visible])
  return (
    <Sheet visible={visible} title={t("wallet.pin.confirmTitle", { fallback: "Xác nhận bằng mã PIN" })} onClose={onClose}>
      <Text variant="muted">{t("wallet.pin.confirmHint", { amount: amountText, fallback: "Nhập mã PIN để xác nhận nạp {{amount}}đ vào ví." })}</Text>
      {error ? <AlertBox kind="error" message={error} /> : null}
      <OtpField secure autoFocus label={t("wallet.pin.confirmTitle", { fallback: "Xác nhận bằng mã PIN" })} value={pin} onChange={setPin} />
      <Button
        kind="primary"
        loading={submitting}
        disabled={pin.length !== 6}
        title={t("wallet.pin.confirmAction", { fallback: "Xác nhận nạp tiền" })}
        onPress={() => {
          onConfirm(pin)
        }}
      />
    </Sheet>
  )
}
