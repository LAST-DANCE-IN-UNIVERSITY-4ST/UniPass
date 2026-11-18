import type { ReactNode } from "react"
import { Text as RNText, type StyleProp, type TextStyle } from "react-native"
import { colors, fontSize } from "../../theme/tokens"

type Variant = "title" | "heading" | "body" | "muted" | "caption" | "label" | "amount"

const STYLES: Record<Variant, TextStyle> = {
  title: { fontSize: fontSize.xl, fontWeight: "700", color: colors.text },
  heading: { fontSize: fontSize.md, fontWeight: "700", color: colors.text },
  body: { fontSize: fontSize.sm, color: colors.text, lineHeight: 20 },
  muted: { fontSize: fontSize.sm, color: colors.textMuted, lineHeight: 20 },
  caption: { fontSize: fontSize.xs, color: colors.textMuted },
  label: { fontSize: fontSize.sm, fontWeight: "600", color: colors.textMuted },
  amount: { fontSize: fontSize.hero, fontWeight: "700", color: colors.text, fontVariant: ["tabular-nums"] },
}

export interface TextProps {
  variant?: Variant
  color?: string
  align?: TextStyle["textAlign"]
  numberOfLines?: number
  selectable?: boolean
  style?: StyleProp<TextStyle>
  children: ReactNode
}

/** The app's one text component: a few named variants so sizes and colours match the web. */
export function Text({ variant = "body", color, align, numberOfLines, selectable, style, children }: TextProps) {
  return (
    <RNText
      numberOfLines={numberOfLines}
      selectable={selectable}
      style={[STYLES[variant], color ? { color } : null, align ? { textAlign: align } : null, style]}
    >
      {children}
    </RNText>
  )
}
