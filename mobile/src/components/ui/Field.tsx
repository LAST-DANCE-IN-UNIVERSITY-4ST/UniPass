import type { ReactNode } from "react"
import { StyleSheet, View } from "react-native"
import { colors } from "../../theme/tokens"
import { Text } from "./Text"

/** A label on the left and its value on the right, one line of a detail list. */
export function Field({ label, children, strong = false }: { label: string; children: ReactNode; strong?: boolean }) {
  return (
    <View style={styles.row}>
      <Text variant="muted" style={styles.label}>
        {label}
      </Text>
      <View style={styles.value}>
        {typeof children === "string" || typeof children === "number" ? (
          <Text variant="body" align="right" style={strong ? styles.strong : styles.medium}>
            {children}
          </Text>
        ) : (
          children
        )}
      </View>
    </View>
  )
}

/** A list of Field rows with thin dividers. */
export function FieldList({ children }: { children: ReactNode }) {
  return <View style={styles.list}>{children}</View>
}

const styles = StyleSheet.create({
  list: { borderWidth: 1, borderColor: colors.border, borderRadius: 12, paddingHorizontal: 14, backgroundColor: colors.surface },
  row: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", gap: 12, minHeight: 46, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: colors.border },
  label: { flexShrink: 0 },
  value: { flex: 1, alignItems: "flex-end" },
  medium: { fontWeight: "500" },
  strong: { fontWeight: "700" },
})
