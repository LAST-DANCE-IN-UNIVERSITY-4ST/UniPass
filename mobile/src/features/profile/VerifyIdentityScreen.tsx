import { useRouter } from "expo-router"
import { useCallback, useState } from "react"
import { StyleSheet, View } from "react-native"
import { AlertBox, Button, Card, Icon, Screen, Text } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { activateAppQr, listMyFareMedia } from "../../services/fareMediumService"
import { fetchMyTransitAccount } from "../../services/transitAccountService"
import type { PassengerIdentityStatusDto } from "../../types/identity"
import { colors, radius } from "../../theme/tokens"
import { IdentitySection } from "./IdentitySection"
import { VerifyStepper, type VerifyStep } from "./VerifyStepper"

/** The one-step citizen ID check, apart from buying a ticket; the QR code is activated once the ID is verified (UNI-90, 16/11/2026). */
export function VerifyIdentityScreen() {
  const { t } = useTranslation()
  const router = useRouter()
  const [done, setDone] = useState(false)
  const [stage, setStage] = useState(0)
  const steps: readonly VerifyStep[] = [
    { key: "photos", title: t("identity.flow.step1Title", { fallback: "Chụp 2 mặt căn cước" }), icon: "camera" },
    { key: "read", title: t("identity.flow.step2Title", { fallback: "Đọc thông tin" }), icon: "scan" },
    { key: "confirm", title: t("identity.flow.step3Title", { fallback: "Kiểm tra và xác nhận" }), icon: "file-search" },
    { key: "qr", title: t("identity.flow.step4Title", { fallback: "Nhận mã QR" }), icon: "qrcode" },
  ]

  const onChanged = useCallback((status: PassengerIdentityStatusDto) => {
    if (!(status.verifiedEnoughForEntitlement || status.reviewStatus === "APPROVED")) return
    void (async () => {
      try {
        const cards = await listMyFareMedia()
        if (!cards.some((card) => card.mediumType === "APP_QR" && card.status === "ACTIVE")) {
          const account = await fetchMyTransitAccount()
          await activateAppQr(account.transitAccountId)
        }
      } catch {
        // The home screen offers its own activate button.
      } finally {
        setDone(true)
      }
    })()
  }, [])

  return (
    <Screen
      title={t("identity.verifyPageTitle", { fallback: "Xác thực căn cước công dân" })}
      subtitle={t("identity.verifyPageSubtitle", { fallback: "Chụp hai mặt căn cước để nhận mã QR đi xe bằng số dư ví." })}
      icon="idcard"
    >
      <View style={styles.hero}>
        <Text variant="heading" color={colors.textInverse}>
          {t("identity.flow.heroTitle", { fallback: "Xác thực căn cước một lần, đi xe bằng ví" })}
        </Text>
        <Text variant="caption" color={colors.textInverse}>
          {t("identity.flow.heroSub", { fallback: "Chụp hai mặt căn cước, hệ thống tự đọc thông tin và cấp mã QR ngay khi khớp." })}
        </Text>
        <View style={styles.chips}>
          {[
            { icon: "clock-circle" as const, text: t("identity.flow.chipOnce", { fallback: "Chỉ làm một lần" }) },
            { icon: "thunderbolt" as const, text: t("identity.flow.chipAuto", { fallback: "Tự động đọc thông tin" }) },
            { icon: "qrcode" as const, text: t("identity.flow.chipQr", { fallback: "Có mã QR ngay" }) },
          ].map((chip) => (
            <View key={chip.text} style={styles.chip}>
              <Icon name={chip.icon} size={13} color={colors.textInverse} />
              <Text variant="caption" color={colors.textInverse} style={{ fontWeight: "600" }}>
                {chip.text}
              </Text>
            </View>
          ))}
        </View>
      </View>
      <Card>
        <VerifyStepper steps={steps} current={stage} />
      </Card>
      <IdentitySection onChanged={onChanged} onStage={setStage} />
      {done ? (
        <Card>
          <AlertBox kind="success" message={t("identity.verifyDoneTitle", { fallback: "Đã xác thực căn cước, mã QR đi xe đã sẵn sàng" })} />
          <Button kind="primary" title={t("identity.verifyDoneAction", { fallback: "Mở mã QR" })} onPress={() => router.replace("/tickets")} />
        </Card>
      ) : null}
    </Screen>
  )
}

const styles = StyleSheet.create({
  hero: { gap: 8, padding: 18, borderRadius: radius.lg, backgroundColor: colors.primaryDark },
  chips: { flexDirection: "row", flexWrap: "wrap", gap: 8, marginTop: 4 },
  chip: { flexDirection: "row", alignItems: "center", gap: 5, paddingHorizontal: 10, paddingVertical: 4, borderRadius: radius.pill, backgroundColor: "rgba(255,255,255,0.18)" },
})
