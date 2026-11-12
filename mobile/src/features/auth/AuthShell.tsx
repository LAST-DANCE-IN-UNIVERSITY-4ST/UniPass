import type { ReactNode } from "react"
import { KeyboardAvoidingView, Platform, Pressable, ScrollView, StyleSheet, View } from "react-native"
import { useSafeAreaInsets } from "react-native-safe-area-context"
import { Icon, Text } from "../../components/ui"
import { useLocaleSwitch } from "../../lib/i18n/PersistentI18n"
import { colors, radius } from "../../theme/tokens"

/** The frame of the login, sign-up and reset screens: a green band with the name, a white sheet with the form, and the language switch. */
export function AuthShell({ title, subtitle, children }: { title: string; subtitle?: string; children: ReactNode }) {
  const insets = useSafeAreaInsets()
  const { locale, change } = useLocaleSwitch()
  return (
    <KeyboardAvoidingView behavior={Platform.OS === "ios" ? "padding" : undefined} style={styles.fill}>
      <View style={[styles.band, { paddingTop: insets.top + 12 }]}>
        <View style={styles.bandRow}>
          <View style={styles.brand}>
            <Icon name="idcard" size={26} color={colors.textInverse} />
            <Text variant="title" color={colors.textInverse}>
              UniPass
            </Text>
          </View>
          <Pressable
            accessibilityRole="button"
            accessibilityLabel={locale === "vi" ? "English" : "Tiếng Việt"}
            onPress={() => change(locale === "vi" ? "en" : "vi")}
            style={styles.lang}
          >
            <Icon name="global" size={16} color={colors.textInverse} />
            <Text variant="caption" color={colors.textInverse} style={styles.langText}>
              {locale === "vi" ? "VI" : "EN"}
            </Text>
          </Pressable>
        </View>
      </View>
      <ScrollView style={styles.sheet} contentContainerStyle={styles.sheetBody} keyboardShouldPersistTaps="handled">
        <Text variant="title" color={colors.primary}>
          {title}
        </Text>
        {subtitle ? <Text variant="muted">{subtitle}</Text> : null}
        <View style={styles.form}>{children}</View>
      </ScrollView>
    </KeyboardAvoidingView>
  )
}

const styles = StyleSheet.create({
  fill: { flex: 1, backgroundColor: colors.primaryDark },
  band: { backgroundColor: colors.primaryDark, paddingHorizontal: 20, paddingBottom: 28 },
  bandRow: { flexDirection: "row", justifyContent: "space-between", alignItems: "center" },
  brand: { flexDirection: "row", alignItems: "center", gap: 8 },
  lang: { flexDirection: "row", gap: 6, alignItems: "center", paddingHorizontal: 12, minHeight: 36, borderRadius: radius.pill, backgroundColor: "rgba(255,255,255,0.18)" },
  langText: { fontWeight: "700" },
  sheet: { flex: 1, backgroundColor: colors.surface, borderTopLeftRadius: 24, borderTopRightRadius: 24 },
  sheetBody: { padding: 24, gap: 8, paddingBottom: 48 },
  form: { gap: 16, marginTop: 12 },
})
