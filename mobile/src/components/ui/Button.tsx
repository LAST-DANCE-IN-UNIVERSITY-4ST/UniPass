import type { ReactNode } from "react"
import { ActivityIndicator, Pressable, StyleSheet, View } from "react-native"
import { colors, MIN_TOUCH, radius } from "../../theme/tokens"
import { Icon, type IconName } from "./Icon"
import { Text } from "./Text"

type Kind = "primary" | "default" | "link" | "danger"

export interface ButtonProps {
  title: string
  onPress: () => void
  kind?: Kind
  loading?: boolean
  disabled?: boolean
  icon?: IconName
  /** Fills the row (the default for primary and default buttons). Set false for an inline button. */
  block?: boolean
  accessibilityLabel?: string
  children?: ReactNode
}

const BG: Record<Kind, string> = {
  primary: colors.primary,
  default: colors.surface,
  link: "transparent",
  danger: colors.danger,
}

/** A button with a touch target of at least 44 points, a spinner while it works, and the same kinds as the web. */
export function Button({ title, onPress, kind = "default", loading = false, disabled = false, icon, block, accessibilityLabel }: ButtonProps) {
  const inactive = disabled || loading
  const filled = kind === "primary" || kind === "danger"
  const textColor = filled ? colors.textInverse : kind === "link" ? colors.info : colors.text
  const fills = block ?? kind !== "link"
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={accessibilityLabel ?? title}
      accessibilityState={{ disabled: inactive, busy: loading }}
      disabled={inactive}
      onPress={onPress}
      style={({ pressed }) => [
        styles.base,
        { backgroundColor: BG[kind], opacity: inactive ? 0.55 : pressed ? 0.85 : 1 },
        kind === "default" ? styles.bordered : null,
        fills ? styles.block : null,
      ]}
    >
      {loading ? <ActivityIndicator color={textColor} /> : icon ? <Icon name={icon} size={18} color={textColor} /> : null}
      <View>
        <Text variant="body" color={textColor} style={styles.title}>
          {title}
        </Text>
      </View>
    </Pressable>
  )
}

const styles = StyleSheet.create({
  base: {
    minHeight: MIN_TOUCH + 4,
    paddingHorizontal: 18,
    borderRadius: radius.md,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "center",
    gap: 8,
  },
  block: { alignSelf: "stretch" },
  bordered: { borderWidth: 1, borderColor: colors.border },
  title: { fontWeight: "600", fontSize: 16 },
})
