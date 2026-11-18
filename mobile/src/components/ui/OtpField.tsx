import { useRef, type ComponentRef } from "react"
import { Pressable, StyleSheet, TextInput, View } from "react-native"
import { colors, fontSize, radius } from "../../theme/tokens"
import { Text } from "./Text"

/**
 * Six digit boxes for a PIN or a one-time code. One hidden input holds the digits, so the number pad, paste and the
 * "code from SMS or mail" suggestion all work. `secure` shows dots (the wallet PIN).
 */
export function OtpField({
  value,
  onChange,
  length = 6,
  secure = false,
  label,
  autoFocus = false,
}: {
  value: string
  onChange: (digits: string) => void
  length?: number
  secure?: boolean
  label: string
  autoFocus?: boolean
}) {
  const input = useRef<ComponentRef<typeof TextInput>>(null)
  return (
    <View style={styles.wrap}>
      <Text variant="label">{label}</Text>
      <Pressable accessibilityRole="none" onPress={() => input.current?.focus()} style={styles.boxes}>
        {Array.from({ length }, (_, index) => {
          const digit = value[index]
          const active = index === Math.min(value.length, length - 1)
          return (
            <View key={index} style={[styles.box, active ? styles.boxActive : null]}>
              <Text variant="heading" style={styles.digit}>
                {digit ? (secure ? "•" : digit) : ""}
              </Text>
            </View>
          )
        })}
      </Pressable>
      <TextInput
        ref={input}
        accessibilityLabel={label}
        value={value}
        autoFocus={autoFocus}
        onChangeText={(text) => onChange(text.replace(/\D/g, "").slice(0, length))}
        keyboardType="number-pad"
        textContentType="oneTimeCode"
        autoComplete="one-time-code"
        maxLength={length}
        secureTextEntry={secure}
        style={styles.hidden}
      />
    </View>
  )
}

const styles = StyleSheet.create({
  wrap: { gap: 8, alignItems: "center" },
  boxes: { flexDirection: "row", gap: 8 },
  box: {
    width: 46,
    height: 54,
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: radius.md,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.surface,
  },
  boxActive: { borderColor: colors.primary, borderWidth: 2 },
  digit: { fontSize: fontSize.xl },
  hidden: { position: "absolute", opacity: 0, height: 1, width: 1 },
})
