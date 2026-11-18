import { StyleSheet, View } from "react-native"
import { colors, radius } from "../../theme/tokens"
import { Text } from "./Text"

export type Tone = "success" | "info" | "warning" | "danger" | "neutral"

const TONES: Record<Tone, { bg: string; fg: string }> = {
  success: { bg: colors.successSoft, fg: colors.success },
  info: { bg: colors.infoSoft, fg: colors.info },
  warning: { bg: colors.warningSoft, fg: colors.warning },
  danger: { bg: colors.dangerSoft, fg: colors.danger },
  neutral: { bg: colors.surfaceMuted, fg: colors.textMuted },
}

/** A small rounded status label. */
export function Tag({ label, tone = "neutral" }: { label: string; tone?: Tone }) {
  const { bg, fg } = TONES[tone]
  return (
    <View style={[styles.tag, { backgroundColor: bg }]}>
      <Text variant="caption" color={fg} style={styles.text}>
        {label}
      </Text>
    </View>
  )
}

const styles = StyleSheet.create({
  tag: { alignSelf: "flex-start", borderRadius: radius.pill, paddingHorizontal: 10, paddingVertical: 3 },
  text: { fontWeight: "600" },
})
