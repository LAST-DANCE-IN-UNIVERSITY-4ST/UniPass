import { StyleSheet, View } from "react-native"
import { colors } from "../../theme/tokens"
import { Icon, type IconName } from "./Icon"
import { Text } from "./Text"

/** A centred message for a list with nothing in it. */
export function EmptyState({ message, icon = "inbox" }: { message: string; icon?: IconName }) {
  return (
    <View style={styles.box}>
      <Icon name={icon} size={36} color={colors.border} />
      <Text variant="muted" align="center">
        {message}
      </Text>
    </View>
  )
}

const styles = StyleSheet.create({ box: { alignItems: "center", gap: 8, paddingVertical: 28 } })
