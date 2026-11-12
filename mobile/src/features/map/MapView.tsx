import { useMemo } from "react"
import { StyleSheet, View } from "react-native"
import { WebView } from "react-native-webview"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { mapTileUrl } from "../../lib/config"
import { colors, radius } from "../../theme/tokens"
import { buildMapHtml, type MapMode, type MapStop } from "./buildMapHtml"

/**
 * A real map (OpenStreetMap tiles, Leaflet in a WebView) of the stops of a route or the two stops of a ride, at the coordinates
 * stored for each stop (UNI-83 Q19). It only draws. A link inside the map never opens in the app.
 */
export function MapView({ stops, mode, drawLine = true, height = 260, label }: { stops: readonly MapStop[]; mode: MapMode; drawLine?: boolean; height?: number; label: string }) {
  const { t } = useTranslation()
  const html = useMemo(() => buildMapHtml(stops, mode, drawLine, t("gate.mapEmpty", { fallback: "Chưa có toạ độ để vẽ bản đồ." }), mapTileUrl()), [stops, mode, drawLine, t])
  return (
    <View style={[styles.frame, { height }]} accessible accessibilityLabel={label}>
      <WebView
        originWhitelist={["*"]}
        source={{ html }}
        style={styles.web}
        javaScriptEnabled
        domStorageEnabled
        setSupportMultipleWindows={false}
        // The page is built in the app; no link or redirect may take the map elsewhere (tiles are sub-resources, not navigations).
        onShouldStartLoadWithRequest={(request) => request.url === "about:blank"}
      />
    </View>
  )
}

const styles = StyleSheet.create({
  frame: { borderRadius: radius.md, overflow: "hidden", borderWidth: 1, borderColor: colors.border },
  web: { flex: 1, backgroundColor: colors.surfaceMuted },
})
