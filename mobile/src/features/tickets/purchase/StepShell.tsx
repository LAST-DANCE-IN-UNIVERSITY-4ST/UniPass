import type { ReactNode } from "react"
import { StyleSheet, View } from "react-native"
import { Icon, Text, type IconName } from "../../../components/ui"
import { colors } from "../../../theme/tokens"

/**
 * The one frame of every step of buying a ticket, the same as the web's PurchaseStepShell: a round icon, the title, one line of
 * help, the content, and the actions centered at the bottom. Keeps the steps looking alike (UNI-90).
 */
export function StepShell({ icon, title, subtitle, children, footer }: { icon: IconName; title: string; subtitle?: string; children: ReactNode; footer?: ReactNode }) {
  return (
    <View style={{ gap: 16 }}>
      <View style={styles.head}>
        <View style={styles.circle}>
          <Icon name={icon} size={26} color={colors.primary} />
        </View>
        <Text variant="heading" align="center">
          {title}
        </Text>
        {subtitle ? (
          <Text variant="muted" align="center">
            {subtitle}
          </Text>
        ) : null}
      </View>
      {children}
      {footer ? <View style={{ gap: 10 }}>{footer}</View> : null}
    </View>
  )
}

const styles = StyleSheet.create({
  head: { alignItems: "center", gap: 6 },
  circle: { width: 56, height: 56, borderRadius: 28, backgroundColor: colors.primarySoft, alignItems: "center", justifyContent: "center" },
})
