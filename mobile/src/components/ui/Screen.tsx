import type { ReactNode } from "react"
import { RefreshControl, ScrollView, StyleSheet, View } from "react-native"
import { useSafeAreaInsets } from "react-native-safe-area-context"
import { colors } from "../../theme/tokens"
import { Icon, type IconName } from "./Icon"
import { Text } from "./Text"

/**
 * The page of a tab: a green title bar like the web's, then a scrolling body. Pull down to refresh when `onRefresh` is given.
 * The body keeps clear of the notch and of the tab bar.
 */
export function Screen({
  title,
  subtitle,
  icon,
  children,
  onRefresh,
  refreshing = false,
  footer,
}: {
  title: string
  subtitle?: string
  icon?: IconName
  children: ReactNode
  onRefresh?: () => void
  refreshing?: boolean
  footer?: ReactNode
}) {
  const insets = useSafeAreaInsets()
  return (
    <View style={styles.page}>
      <View style={[styles.bar, { paddingTop: insets.top + 12 }]}>
        <View style={styles.titleRow}>
          {icon ? <Icon name={icon} size={22} color={colors.textInverse} /> : null}
          <Text variant="title" color={colors.textInverse}>
            {title}
          </Text>
        </View>
        {subtitle ? (
          <Text variant="body" color="rgba(255,255,255,0.85)">
            {subtitle}
          </Text>
        ) : null}
      </View>
      <ScrollView
        contentContainerStyle={styles.body}
        keyboardShouldPersistTaps="handled"
        refreshControl={onRefresh ? <RefreshControl refreshing={refreshing} onRefresh={onRefresh} colors={[colors.primary]} tintColor={colors.primary} /> : undefined}
      >
        {children}
      </ScrollView>
      {footer}
    </View>
  )
}

const styles = StyleSheet.create({
  page: { flex: 1, backgroundColor: colors.page },
  bar: { backgroundColor: colors.primaryDark, paddingHorizontal: 16, paddingBottom: 16, gap: 4 },
  titleRow: { flexDirection: "row", alignItems: "center", gap: 10 },
  body: { padding: 16, gap: 16, paddingBottom: 32 },
})
