import { useEffect, useMemo, useState } from "react"
import { Pressable, StyleSheet, View } from "react-native"
import { AlertBox, Button, Card, EmptyState, Field, FieldList, Icon, Sheet, Skeleton, Tag, Text } from "../../components/ui"
import { ApiError } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { shortDashes } from "../../lib/util/shortDashes"
import { fetchRouteStopSequence, listRoutes } from "../../services/networkCatalogService"
import { colors, radius } from "../../theme/tokens"
import type { RouteDto } from "../../types/network"
import type { RouteStopSequenceDto } from "../../types/routeDiagram"
import type { MapStop } from "../map/buildMapHtml"
import { MapView } from "../map/MapView"

const PAGE_SIZE = 8

function isMetro(route: RouteDto): boolean {
  return route.modeId === 2 || route.routeCode.toUpperCase().startsWith("METRO")
}

/** Rough ETA from cumulative metres (bus about 18 km/h, metro about 35 km/h), labelled as an estimate on the web too. */
function estimateMinutes(totalMetres: number, routeCode: string): number {
  const kmh = routeCode.toUpperCase().startsWith("BUS") ? 18 : 35
  return Math.max(1, Math.ceil((totalMetres / 1000 / kmh) * 60))
}

/** The route list with its stops and map. The bus or metro choice and the search text come from the Trips screen (UNI-80 Q9). */
export function Routes({ mode, query }: { mode: "bus" | "metro"; query: string }) {
  const { t } = useTranslation()
  const [routes, setRoutes] = useState<RouteDto[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [visibleCount, setVisibleCount] = useState(PAGE_SIZE)
  const [selected, setSelected] = useState<RouteDto | null>(null)

  useEffect(() => {
    let cancelled = false
    listRoutes()
      .then((data) => {
        if (cancelled) return
        setRoutes(data
          .filter((route) => (route.status === "ACTIVE" || !route.status) && !route.routeCode.toUpperCase().startsWith("DEMO-"))
          .map((route) => ({ ...route, routeCode: shortDashes(route.routeCode), routeName: shortDashes(route.routeName) })))
      })
      .catch((err: unknown) => {
        if (!cancelled) setError(err instanceof ApiError && err.message ? err.message : t("ticket.routeLoadError", { fallback: "Không tải được danh sách tuyến." }))
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [t])

  const filtered = useMemo(() => {
    const needle = shortDashes(query).trim().toLowerCase()
    return routes
      .filter((route) => (mode === "metro" ? isMetro(route) : !isMetro(route)))
      .filter((route) => !needle || route.routeCode.toLowerCase().includes(needle) || route.routeName.toLowerCase().includes(needle) || route.routeKind.toLowerCase().includes(needle))
  }, [routes, mode, query])

  if (loading) return <Card><Skeleton rows={4} /></Card>
  return (
    <View style={{ gap: 10 }}>
      {error ? <AlertBox kind="error" message={error} /> : null}
      {filtered.length === 0 ? (
        <Card><EmptyState message={t("ticket.routeSearchEmpty", { fallback: "Không có tuyến khớp từ khóa." })} /></Card>
      ) : (
        <>
          <Text variant="caption">{t("ticket.routeResultCount", { count: filtered.length, fallback: "{{count}} tuyến" })}</Text>
          {filtered.slice(0, visibleCount).map((route) => {
            const metro = isMetro(route)
            return (
              <Pressable key={route.routeId} accessibilityRole="button" accessibilityLabel={`${route.routeCode} ${route.routeName}`} onPress={() => setSelected(route)} style={[styles.row, { borderLeftColor: metro ? colors.metro : colors.bus }]}>
                <View style={[styles.badge, { backgroundColor: metro ? colors.primarySoft : colors.warningSoft }]}>
                  <Text variant="heading" color={metro ? colors.primaryDark : colors.warning}>{metro ? "M" : "B"}</Text>
                </View>
                <View style={{ flex: 1, gap: 2 }}>
                  <Text variant="body" style={{ fontWeight: "700" }}>{route.routeCode}</Text>
                  <Text variant="caption" numberOfLines={1}>{route.routeName}</Text>
                </View>
                {route.isSubsidized ? <Tag tone="success" label={t("ticket.routeSubsidized", { fallback: "Trợ giá" })} /> : null}
                <Icon name="right" size={16} color={colors.textMuted} />
              </Pressable>
            )
          })}
          {visibleCount < filtered.length ? <Button title={t("mobile.loadMore", { fallback: "Xem thêm" })} onPress={() => setVisibleCount((count) => count + PAGE_SIZE)} /> : null}
        </>
      )}
      <Sheet visible={selected != null} title={selected ? `${selected.routeCode} - ${selected.routeName}` : t("ticket.routeDetailTitle", { fallback: "Chi tiết tuyến" })} onClose={() => setSelected(null)}>
        {selected ? <RouteDetail route={selected} /> : null}
      </Sheet>
    </View>
  )
}

function RouteDetail({ route }: { route: RouteDto }) {
  const { t } = useTranslation()
  const [sequence, setSequence] = useState<RouteStopSequenceDto | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    fetchRouteStopSequence(route.routeId).then(
      (data) => {
        if (!cancelled) setSequence(data)
      },
      (err: unknown) => {
        if (!cancelled) setError(err instanceof ApiError && err.message ? err.message : t("ticket.routeDetailLoadError", { fallback: "Không tải được chi tiết tuyến." }))
      },
    )
    return () => {
      cancelled = true
    }
  }, [route.routeId, t])

  if (error) return <AlertBox kind="error" message={error} />
  if (!sequence) return <Skeleton rows={4} />
  const last = sequence.stops[sequence.stops.length - 1]
  const mapStops: MapStop[] = sequence.stops.map((stop, index) => ({
    id: stop.stopId,
    code: stop.stopCode,
    name: shortDashes(stop.stopName),
    latitude: stop.latitude as number,
    longitude: stop.longitude as number,
    kind: index === 0 || index === sequence.stops.length - 1 ? "terminal" : "stop",
    detail: `${(stop.cumulativeDistanceM ?? 0).toLocaleString("vi-VN")} m`,
  }))
  return (
    <View style={{ gap: 12 }}>
      {last ? (
        <FieldList>
          <Field label={t("ticket.routeTotalDistance", { fallback: "Tổng quãng đường" })}>{`${last.cumulativeDistanceM.toLocaleString("vi-VN")} m`}</Field>
          <Field label={t("ticket.routeStopCount", { fallback: "Số điểm dừng" })}>{String(sequence.stops.length)}</Field>
          <Field label={t("ticket.routeEta", { fallback: "Thời gian ước tính" })}>{`~${estimateMinutes(last.cumulativeDistanceM, sequence.routeCode)} ${t("ticket.routeEtaUnit", { fallback: "phút" })}`}</Field>
        </FieldList>
      ) : null}
      <MapView stops={mapStops} mode={isMetro(route) ? "metro" : "bus"} label={t("recommendation.lineMapTitle", { fallback: "Lộ trình trên bản đồ" })} height={300} />
      <Text variant="label">{t("recommendation.lineMapStopList", { fallback: "Điểm dừng" })}</Text>
      {sequence.stops.map((stop, index) => (
        <View key={stop.stopId} style={styles.stop}>
          <Text variant="caption" style={{ width: 26 }}>{String(index + 1)}</Text>
          <Text variant="body" style={{ flex: 1 }}>{shortDashes(stop.stopName)}</Text>
          <Text variant="caption">{`${stop.cumulativeDistanceM.toLocaleString("vi-VN")} m`}</Text>
        </View>
      ))}
    </View>
  )
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "center", gap: 12, padding: 12, borderRadius: radius.md, borderWidth: 1, borderColor: colors.border, borderLeftWidth: 4, backgroundColor: colors.surface, minHeight: 64 },
  badge: { width: 40, height: 40, borderRadius: radius.md, alignItems: "center", justifyContent: "center" },
  stop: { flexDirection: "row", alignItems: "center", gap: 8, paddingVertical: 6, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: colors.border },
})
