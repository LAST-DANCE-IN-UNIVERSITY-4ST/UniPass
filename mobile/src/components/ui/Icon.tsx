import { AntDesign } from "@expo/vector-icons"
import type { ComponentProps } from "react"
import { colors } from "../../theme/tokens"

export type IconName = ComponentProps<typeof AntDesign>["name"]

/** The same icon family as the web (`@ant-design/icons`), by the same names, so a screen reads the same on both. */
export function Icon({ name, size = 20, color = colors.text }: { name: IconName; size?: number; color?: string }) {
  return <AntDesign name={name} size={size} color={color} accessible={false} />
}
