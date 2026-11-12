import { Pressable, StyleSheet, View } from "react-native"
import { colors, MIN_TOUCH, radius } from "../../theme/tokens"
import { Text } from "./Text"

export interface SegmentedOption<T extends string> {
  value: T
  label: string
}

/** A row of mutually exclusive choices, like the web's Segmented and the statement chips. */
export function Segmented<T extends string>({
  value,
  options,
  onChange,
}: {
  value: T
  options: readonly SegmentedOption<T>[]
  onChange: (value: T) => void
}) {
  return (
    <View style={styles.row} accessibilityRole="tablist">
      {options.map((option) => {
        const active = option.value === value
        return (
          <Pressable
            key={option.value}
            accessibilityRole="tab"
            accessibilityState={{ selected: active }}
            onPress={() => onChange(option.value)}
            style={[styles.item, active ? styles.active : null]}
          >
            <Text variant="body" color={active ? colors.primaryDark : colors.textMuted} style={active ? styles.activeText : undefined}>
              {option.label}
            </Text>
          </Pressable>
        )
      })}
    </View>
  )
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", backgroundColor: colors.surfaceMuted, borderRadius: radius.md, padding: 3 },
  item: { flex: 1, minHeight: MIN_TOUCH - 6, alignItems: "center", justifyContent: "center", borderRadius: radius.md - 3, paddingHorizontal: 6 },
  active: { backgroundColor: colors.surface },
  activeText: { fontWeight: "700" },
})
