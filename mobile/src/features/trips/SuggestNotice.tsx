import { View } from "react-native"
import { AlertBox, Card, Icon, Text } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { colors } from "../../theme/tokens"

/** Trip suggestions are not built yet; the card says so and calls no suggestion API (UNI-80 Q3). */
export function SuggestNotice() {
  const { t } = useTranslation()
  return (
    <Card style={{ alignItems: "center", gap: 12, paddingVertical: 28 }}>
      <View style={{ width: 48, height: 48, borderRadius: 24, backgroundColor: colors.primarySoft, alignItems: "center", justifyContent: "center" }}>
        <Icon name="bulb" size={26} color={colors.primary} />
      </View>
      <Text variant="heading">{t("trips.suggestTitle", { fallback: "Gợi ý chuyến đi" })}</Text>
      <AlertBox kind="info" message={t("trips.suggestInDevelopment", { fallback: "Tính năng đang phát triển. Bạn có thể dùng Tìm chuyến để xem giờ chạy và bản đồ tuyến." })} />
    </Card>
  )
}
