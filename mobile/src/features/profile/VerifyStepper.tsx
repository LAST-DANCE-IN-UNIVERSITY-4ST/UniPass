import { StyleSheet, View } from "react-native"
import { Icon, Text, type IconName } from "../../components/ui"
import { colors } from "../../theme/tokens"

export type VerifyStep = { key: string; title: string; icon: IconName }

/**
 * The process bar of the citizen ID check, the same as the web's: numbered circles joined by a line that fills as the rider goes on.
 * `current` is the step in progress; a value equal to the number of steps means every step is done.
 */
export function VerifyStepper({ steps, current }: { steps: readonly VerifyStep[]; current: number }) {
  return (
    <View style={styles.row}>
      {steps.map((step, index) => {
        const done = index < current
        const active = index === current
        const last = index === steps.length - 1
        return (
          <View key={step.key} style={styles.item} accessibilityRole="text" accessibilityState={{ selected: active }}>
            {last ? null : (
              <View style={styles.line}>
                <View style={[styles.lineFill, { width: done ? "100%" : active ? "50%" : "0%" }]} />
              </View>
            )}
            <View style={[styles.circle, done ? styles.circleDone : active ? styles.circleActive : styles.circleIdle]}>
              <Icon name={done ? "check" : step.icon} size={18} color={done ? colors.textInverse : active ? colors.primary : colors.textMuted} />
            </View>
            <Text variant="caption" align="center" color={done || active ? colors.text : colors.textMuted} style={{ fontWeight: "700", marginTop: 6 }}>
              {step.title}
            </Text>
          </View>
        )
      })}
    </View>
  )
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", paddingVertical: 4 },
  item: { flex: 1, alignItems: "center", paddingHorizontal: 2 },
  line: { position: "absolute", top: 19, left: "50%", width: "100%", height: 3, borderRadius: 2, backgroundColor: colors.border, overflow: "hidden" },
  lineFill: { height: 3, backgroundColor: colors.primary },
  circle: { width: 40, height: 40, borderRadius: 20, alignItems: "center", justifyContent: "center", zIndex: 1 },
  circleDone: { backgroundColor: colors.primary },
  circleActive: { backgroundColor: colors.surface, borderWidth: 2, borderColor: colors.primary },
  circleIdle: { backgroundColor: colors.surfaceMuted, borderWidth: 1, borderColor: colors.border },
})
