import { View } from "react-native"
import { AlertBox, Button, OtpField, Text } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { OTP_VALID_MINUTES, RESEND_WAIT_SECONDS, useCountdown } from "../../lib/useCountdown"

/** The six-digit code field of sign-up and password reset, with the 3-minute note and "resend" locked for 60 seconds (UNI-14 Q18). */
export function OtpStep({
  code,
  onCode,
  onResend,
  resending,
  error,
}: {
  code: string
  onCode: (digits: string) => void
  onResend: () => void
  resending: boolean
  error: string | null
}) {
  const { t } = useTranslation()
  const wait = useCountdown(RESEND_WAIT_SECONDS)
  return (
    <View style={{ gap: 12 }}>
      <OtpField label={t("auth.otp.label", { fallback: "Mã xác thực (6 chữ số)" })} value={code} onChange={onCode} autoFocus />
      <Text variant="caption" align="center">
        {t("auth.otp.validFor", { minutes: OTP_VALID_MINUTES, fallback: "Mã có hiệu lực {{minutes}} phút và chỉ dùng được một lần." })}
      </Text>
      {error ? <AlertBox kind="error" message={error} /> : null}
      <Button
        kind="link"
        loading={resending}
        disabled={wait.secondsLeft > 0}
        title={
          wait.secondsLeft > 0
            ? t("auth.otp.resendIn", { seconds: wait.secondsLeft, fallback: "Gửi lại mã sau {{seconds}} giây" })
            : t("auth.otp.resend", { fallback: "Gửi lại mã" })
        }
        onPress={() => {
          wait.restart(RESEND_WAIT_SECONDS)
          onResend()
        }}
      />
    </View>
  )
}
