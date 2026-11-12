import { forwardRef, type ComponentRef } from "react"
import { StyleSheet, TextInput, View, type TextInputProps } from "react-native"
import { colors, fontSize, MIN_TOUCH, radius } from "../../theme/tokens"
import { Text } from "./Text"

export interface TextFieldProps extends Omit<TextInputProps, "style"> {
  label: string
  error?: string | null
  hint?: string
}

/** A labelled input with an error line. The label is also the accessibility label. */
export const TextField = forwardRef<ComponentRef<typeof TextInput>, TextFieldProps>(function TextField({ label, error, hint, ...input }, ref) {
  return (
    <View style={styles.wrap}>
      <Text variant="label">{label}</Text>
      <TextInput
        ref={ref}
        accessibilityLabel={label}
        placeholderTextColor={colors.textMuted}
        style={[styles.input, error ? styles.inputError : null]}
        {...input}
      />
      {error ? (
        <Text variant="caption" color={colors.danger}>
          {error}
        </Text>
      ) : hint ? (
        <Text variant="caption">{hint}</Text>
      ) : null}
    </View>
  )
})

const styles = StyleSheet.create({
  wrap: { gap: 6 },
  input: {
    minHeight: MIN_TOUCH + 4,
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: radius.md,
    paddingHorizontal: 14,
    fontSize: fontSize.md,
    color: colors.text,
    backgroundColor: colors.surface,
  },
  inputError: { borderColor: colors.danger },
})
