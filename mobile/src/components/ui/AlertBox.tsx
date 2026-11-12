import { StyleSheet, View } from "react-native"
import { colors, radius } from "../../theme/tokens"
import { Icon, type IconName } from "./Icon"
import { Text } from "./Text"

type Kind = "info" | "success" | "warning" | "error"

const LOOK: Record<Kind, { bg: string; fg: string; icon: IconName }> = {
  info: { bg: colors.infoSoft, fg: colors.info, icon: "info-circle" },
  success: { bg: colors.successSoft, fg: colors.success, icon: "check-circle" },
  warning: { bg: colors.warningSoft, fg: colors.warning, icon: "exclamation-circle" },
  error: { bg: colors.dangerSoft, fg: colors.danger, icon: "close-circle" },
}

/** An inline notice with an icon, like the web's Alert. Errors are announced to a screen reader. */
export function AlertBox({ kind = "info", message }: { kind?: Kind; message: string }) {
  const look = LOOK[kind]
  return (
    <View
      accessibilityRole={kind === "error" ? "alert" : undefined}
      accessibilityLiveRegion={kind === "error" ? "assertive" : "polite"}
      style={[styles.box, { backgroundColor: look.bg }]}
    >
      <Icon name={look.icon} size={18} color={look.fg} />
      <View style={styles.text}>
        <Text variant="body">{message}</Text>
      </View>
    </View>
  )
}

const styles = StyleSheet.create({
  box: { flexDirection: "row", gap: 10, padding: 12, borderRadius: radius.md, alignItems: "flex-start" },
  text: { flex: 1 },
})
