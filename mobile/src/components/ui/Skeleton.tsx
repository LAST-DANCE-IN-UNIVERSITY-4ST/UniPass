import { StyleSheet, View } from "react-native"
import { colors, radius } from "../../theme/tokens"

/** Grey blocks that hold a place while data loads. */
export function Skeleton({ rows = 3 }: { rows?: number }) {
  return (
    <View style={styles.wrap} accessibilityLabel="Đang tải" accessibilityRole="progressbar">
      {Array.from({ length: rows }, (_, index) => (
        <View key={index} style={[styles.row, { width: index === rows - 1 ? "60%" : "100%" }]} />
      ))}
    </View>
  )
}

const styles = StyleSheet.create({
  wrap: { gap: 10 },
  row: { height: 16, borderRadius: radius.sm, backgroundColor: colors.surfaceMuted },
})
