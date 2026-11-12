import { useEffect, useMemo, useState } from "react"
import { Pressable, ScrollView, StyleSheet, Switch, View } from "react-native"
import { AlertBox, Button, Card, EmptyState, Field, FieldList, Sheet, Skeleton, Text } from "../../components/ui"
import { ApiError } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { getMetroStation, getTimetable, listMetroLines, listTimetables } from "../../services/timetableService"
import { colors, MIN_TOUCH, radius } from "../../theme/tokens"
import type { MetroLine, MetroStationTimetable, PublishedRouteStop, TimetableDetail, TimetableRoute } from "../../types/timetable"
import { useNow } from "../home/useNow"
import type { MapStop } from "../map/buildMapHtml"
import { MapView } from "../map/MapView"
import { addDays, dayTypeOf, formatSlash, isoDate, isSameDay, minutesOf, periodOf, startOfToday, type Period } from "../timetable/lib/schedule"

type Trip = {
  id: string
  time: string
  title: string
  subtitle: string
  past: boolean
  next: boolean
  mode: "bus" | "metro"
  lineCode: string
  lineName: string
  boardPlace: string
  destination: string
  extras: { label: string; value: string }[]
  note: string
  waitMinutes: number | null
  stops: PublishedRouteStop[]
  ends: MapStop[]
}

const PERIODS: Period[] = ["all", "morning", "afternoon", "evening"]

function nowMinutesOf(nowMs: number): number {
  const now = new Date(nowMs)
  return now.getHours() * 60 + now.getMinutes()
}

/**
 * Published departure times of buses (from the two ends of a route) and metro trains (at one station), with a day strip, a part of
 * the day and "upcoming only". Times are published clocks, never a fare (UNI-80 Q9). A tap opens the trip with its map.
 */
export function Schedule({ mode, query }: { mode: "bus" | "metro"; query: string }) {
  const { t } = useTranslation()
  const nowMs = useNow(30_000)
  const [day, setDay] = useState(startOfToday)
  const [period, setPeriod] = useState<Period>("all")
  const [upcomingOnly, setUpcomingOnly] = useState(true)
  const [selected, setSelected] = useState<Trip | null>(null)
  const nowMinutes = nowMinutesOf(nowMs)

  return (
    <View style={{ gap: 12 }}>
      <Card style={{ gap: 12 }}>
        <Text variant="muted">
          {`${t(`recommendation.weekdayFull${day.getDay()}`, { fallback: ["Chủ nhật", "Thứ hai", "Thứ ba", "Thứ tư", "Thứ năm", "Thứ sáu", "Thứ bảy"][day.getDay()] ?? "" })}, ${formatSlash(isoDate(day))}`}
        </Text>
        <DateStrip value={day} onChange={setDay} />
        <View style={styles.chips}>
          {PERIODS.map((value) => (
            <Chip
              key={value}
              active={period === value}
              onPress={() => setPeriod(value)}
              label={t(`recommendation.period${value[0].toUpperCase()}${value.slice(1)}`, { fallback: { all: "Cả ngày", morning: "Sáng", afternoon: "Chiều", evening: "Tối" }[value] })}
            />
          ))}
        </View>
        <View style={styles.switchRow}>
          <Text variant="body">{t("recommendation.upcomingOnly", { fallback: "Sắp tới" })}</Text>
          <Switch value={upcomingOnly} onValueChange={setUpcomingOnly} trackColor={{ true: colors.primary, false: colors.border }} />
        </View>
      </Card>
      {mode === "bus" ? (
        <BusBoard day={day} period={period} upcomingOnly={upcomingOnly} query={query} nowMinutes={nowMinutes} onOpen={setSelected} />
      ) : (
        <MetroBoard day={day} period={period} upcomingOnly={upcomingOnly} query={query} nowMinutes={nowMinutes} onOpen={setSelected} />
      )}
      <Sheet visible={selected != null} title={t("recommendation.tripDetail", { fallback: "Chi tiết chuyến" })} onClose={() => setSelected(null)}>
        {selected ? <TripDetail trip={selected} day={day} /> : null}
      </Sheet>
    </View>
  )
}

function Chip({ active, onPress, label }: { active: boolean; onPress: () => void; label: string }) {
  return (
    <Pressable accessibilityRole="button" accessibilityState={{ selected: active }} onPress={onPress} style={[styles.chip, active ? styles.chipOn : null]}>
      <Text variant="caption" color={active ? colors.primaryDark : colors.textMuted} style={{ fontWeight: "700" }}>
        {label}
      </Text>
    </Pressable>
  )
}

function DateStrip({ value, onChange }: { value: Date; onChange: (day: Date) => void }) {
  const { t } = useTranslation()
  const today = startOfToday()
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8 }} accessibilityLabel={t("recommendation.pickDate", { fallback: "Chọn ngày đi" })}>
      {Array.from({ length: 7 }, (_, offset) => {
        const day = addDays(today, offset)
        const active = isSameDay(day, value)
        const title = offset === 0 ? t("recommendation.today", { fallback: "Hôm nay" }) : offset === 1 ? t("recommendation.tomorrow", { fallback: "Ngày mai" }) : t(`recommendation.weekdayShort${day.getDay()}`, { fallback: ["CN", "T2", "T3", "T4", "T5", "T6", "T7"][day.getDay()] ?? "" })
        return (
          <Pressable key={isoDate(day)} accessibilityRole="button" accessibilityState={{ selected: active }} onPress={() => onChange(day)} style={[styles.day, active ? styles.dayOn : null]}>
            <Text variant="caption" color={active ? colors.textInverse : colors.textMuted} style={{ fontWeight: "700" }}>
              {title}
            </Text>
            <Text variant="heading" color={active ? colors.textInverse : colors.text}>
              {String(day.getDate())}
            </Text>
          </Pressable>
        )
      })}
    </ScrollView>
  )
}

interface BoardProps {
  day: Date
  period: Period
  upcomingOnly: boolean
  query: string
  nowMinutes: number
  onOpen: (trip: Trip) => void
}

function Timeline({ trips, onOpen }: { trips: Trip[]; onOpen: (trip: Trip) => void }) {
  const { t } = useTranslation()
  if (trips.length === 0) return <EmptyState icon="clock-circle" message={t("recommendation.noTrips", { fallback: "Không có chuyến khớp bộ lọc." })} />
  return (
    <View style={{ gap: 6 }}>
      {trips.map((trip) => (
        <Pressable key={trip.id} accessibilityRole="button" onPress={() => onOpen(trip)} style={[styles.trip, trip.next ? styles.tripNext : null, trip.past ? { opacity: 0.55 } : null]}>
          <Text variant="heading" style={{ width: 62, fontVariant: ["tabular-nums"] }}>
            {trip.time}
          </Text>
          <View style={{ flex: 1 }}>
            <Text variant="body" numberOfLines={1} style={{ fontWeight: "600" }}>
              {trip.title}
            </Text>
            <Text variant="caption">{trip.subtitle}</Text>
          </View>
          {trip.next ? <Text variant="caption" color={colors.primary} style={{ fontWeight: "700" }}>{t("recommendation.nextBanner", { fallback: "Chuyến kế tiếp" })}</Text> : trip.past ? <Text variant="caption">{t("recommendation.passed", { fallback: "Đã qua" })}</Text> : null}
        </Pressable>
      ))}
    </View>
  )
}

function Picker<T extends string>({ items, value, onPick, label }: { items: { key: T; title: string; sub: string }[]; value: T | null; onPick: (key: T) => void; label: string }) {
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8 }} accessibilityLabel={label}>
      {items.map((item) => {
        const active = item.key === value
        return (
          <Pressable key={item.key} accessibilityRole="button" accessibilityState={{ selected: active }} onPress={() => onPick(item.key)} style={[styles.pick, active ? styles.pickOn : null]}>
            <Text variant="body" style={{ fontWeight: "700" }}>
              {item.title}
            </Text>
            <Text variant="caption" numberOfLines={1}>
              {item.sub}
            </Text>
          </Pressable>
        )
      })}
    </ScrollView>
  )
}

function BusBoard({ day, period, upcomingOnly, query, nowMinutes, onOpen }: BoardProps) {
  const { t } = useTranslation()
  const [routes, setRoutes] = useState<TimetableRoute[]>([])
  const [selectedCode, setSelectedCode] = useState<string | null>(null)
  const [detail, setDetail] = useState<TimetableDetail | null>(null)
  const [direction, setDirection] = useState<"A" | "B">("A")
  const [listLoading, setListLoading] = useState(true)
  const [detailLoading, setDetailLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    listTimetables()
      .then((data) => {
        if (cancelled) return
        setRoutes(data)
        setSelectedCode((current) => current ?? data[0]?.routeCode ?? null)
      })
      .catch((err: unknown) => {
        if (!cancelled) setError(err instanceof ApiError && err.message ? err.message : t("recommendation.loadError", { fallback: "Không tải được giờ xuất bến." }))
      })
      .finally(() => {
        if (!cancelled) setListLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [t])

  const needle = query.trim().toLowerCase()
  const visible = useMemo(
    () => routes.filter((route) => !needle || route.routeCode.toLowerCase().includes(needle) || route.routeName.toLowerCase().includes(needle) || route.terminalAName.toLowerCase().includes(needle) || route.terminalBName.toLowerCase().includes(needle)),
    [routes, needle],
  )
  const code = visible.some((route) => route.routeCode === selectedCode) ? selectedCode : (visible[0]?.routeCode ?? null)

  useEffect(() => {
    if (!code) {
      setDetail(null)
      return
    }
    let cancelled = false
    setDetailLoading(true)
    getTimetable(code)
      .then((data) => {
        if (!cancelled) setDetail(data)
      })
      .catch((err: unknown) => {
        if (!cancelled) {
          setDetail(null)
          setError(err instanceof ApiError && err.message ? err.message : t("recommendation.loadError", { fallback: "Không tải được giờ xuất bến." }))
        }
      })
      .finally(() => {
        if (!cancelled) setDetailLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [code, t])

  const isToday = isoDate(day) === isoDate(new Date())
  const trips = useMemo<Trip[]>(() => {
    if (!detail) return []
    const from = direction === "A" ? detail.terminalAName : detail.terminalBName
    const to = direction === "A" ? detail.terminalBName : detail.terminalAName
    const fromLat = direction === "A" ? detail.terminalALatitude : detail.terminalBLatitude
    const fromLng = direction === "A" ? detail.terminalALongitude : detail.terminalBLongitude
    const toLat = direction === "A" ? detail.terminalBLatitude : detail.terminalALatitude
    const toLng = direction === "A" ? detail.terminalBLongitude : detail.terminalALongitude
    const ends: MapStop[] = []
    if (fromLat != null && fromLng != null) ends.push({ id: "from", name: from, latitude: fromLat, longitude: fromLng, kind: "terminal" })
    if (toLat != null && toLng != null) ends.push({ id: "to", name: to, latitude: toLat, longitude: toLng, kind: "terminal" })
    const stops = detail.stops.filter((stop) => stop.directionCode === direction)
    const rows = detail.departures
      .filter((row) => row.directionCode === direction)
      .filter((row) => period === "all" || periodOf(row.departTime) === period)
      .map<Trip>((row) => {
        const wait = isToday ? minutesOf(row.departTime) - nowMinutes : null
        return {
          id: `${detail.routeCode}-${direction}-${row.vehicleNo}-${row.sortOrder}`,
          time: row.departTime,
          title: t("recommendation.fromTo", { from, to, fallback: "{{from}} → {{to}}" }),
          subtitle: t("recommendation.duty", { no: row.vehicleNo, fallback: "Nốt {{no}}" }),
          past: wait != null && wait < 0,
          next: false,
          mode: "bus",
          lineCode: detail.routeCode,
          lineName: detail.routeName,
          boardPlace: from,
          destination: to,
          extras: [
            { label: t("recommendation.dutyLabel", { fallback: "Nốt xe" }), value: String(row.vehicleNo) },
            { label: t("recommendation.windowLabel", { fallback: "Khung giờ" }), value: `${direction === "A" ? detail.terminalAFirst : detail.terminalBFirst}–${direction === "A" ? detail.terminalALast : detail.terminalBLast}` },
          ],
          note: t("recommendation.notice", { notice: detail.noticeNumber, date: formatSlash(detail.effectiveFrom), fallback: "Đây là giờ xe rời hai đầu tuyến, không phải giờ từng điểm dừng. Nguồn: thông báo Transerco số {{notice}}, hiệu lực {{date}}." }),
          waitMinutes: wait,
          stops,
          ends,
        }
      })
      .filter((trip) => !upcomingOnly || !trip.past)
    const nextIndex = rows.findIndex((trip) => !trip.past)
    return rows.map((trip, index) => ({ ...trip, next: isToday && index === nextIndex && nextIndex >= 0 }))
  }, [detail, direction, period, isToday, nowMinutes, upcomingOnly, t])

  if (listLoading) return <Card><Skeleton rows={4} /></Card>
  return (
    <View style={{ gap: 12 }}>
      {error ? <AlertBox kind="error" message={error} /> : null}
      {visible.length === 0 ? (
        <Card><EmptyState message={t("recommendation.empty", { fallback: "Chưa có biểu đồ giờ xuất bến." })} /></Card>
      ) : (
        <>
          <Picker
            label={t("ticket.routeFilterBus", { fallback: "Xe buýt" })}
            value={code}
            onPick={(key) => {
              setSelectedCode(key)
              setDirection("A")
            }}
            items={visible.map((route) => ({ key: route.routeCode, title: route.routeCode, sub: route.routeName }))}
          />
          {detail ? (
            <View style={styles.directions}>
              <Chip active={direction === "A"} onPress={() => setDirection("A")} label={t("recommendation.directionA", { name: detail.terminalAName, fallback: "Đầu A · {{name}}" })} />
              <Chip active={direction === "B"} onPress={() => setDirection("B")} label={t("recommendation.directionB", { name: detail.terminalBName, fallback: "Đầu B · {{name}}" })} />
            </View>
          ) : null}
          <Card>{detailLoading ? <Skeleton rows={5} /> : <Timeline trips={trips} onOpen={onOpen} />}</Card>
        </>
      )}
    </View>
  )
}

function MetroBoard({ day, period, upcomingOnly, query, nowMinutes, onOpen }: BoardProps) {
  const { t } = useTranslation()
  const [lines, setLines] = useState<MetroLine[]>([])
  const [lineCode, setLineCode] = useState<string | null>(null)
  const [slug, setSlug] = useState<string | null>(null)
  const [direction, setDirection] = useState<"outbound" | "inbound">("outbound")
  const [detail, setDetail] = useState<MetroStationTimetable | null>(null)
  const [listLoading, setListLoading] = useState(true)
  const [detailLoading, setDetailLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const dayType = dayTypeOf(day)

  useEffect(() => {
    let cancelled = false
    listMetroLines()
      .then((rows) => {
        if (cancelled) return
        setLines(rows)
        setLineCode((current) => current ?? rows[0]?.lineCode ?? null)
        setSlug((current) => current ?? rows[0]?.stations[0]?.stationSlug ?? null)
      })
      .catch((err: unknown) => {
        if (!cancelled) setError(err instanceof ApiError && err.message ? err.message : t("recommendation.loadError", { fallback: "Không tải được giờ xuất bến." }))
      })
      .finally(() => {
        if (!cancelled) setListLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [t])

  const needle = query.trim().toLowerCase()
  const visibleLines = lines.filter((line) => !needle || line.lineCode.toLowerCase().includes(needle) || line.lineName.toLowerCase().includes(needle) || line.stations.some((station) => station.stationName.toLowerCase().includes(needle)))
  const line = visibleLines.find((item) => item.lineCode === lineCode) ?? visibleLines[0] ?? null
  const station = line?.stations.find((item) => item.stationSlug === slug) ?? line?.stations[0] ?? null

  useEffect(() => {
    if (!line || !station) return
    let cancelled = false
    setDetailLoading(true)
    getMetroStation(line.lineCode, station.stationSlug, dayType)
      .then((board) => {
        if (cancelled) return
        setDetail(board)
        setError(null)
      })
      .catch((err: unknown) => {
        if (!cancelled) {
          setDetail(null)
          setError(err instanceof ApiError && err.message ? err.message : t("recommendation.loadError", { fallback: "Không tải được giờ xuất bến." }))
        }
      })
      .finally(() => {
        if (!cancelled) setDetailLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [line, station, dayType, t])

  const isToday = isoDate(day) === isoDate(new Date())
  const directionHas = (value: "outbound" | "inbound") => detail?.departures.some((row) => row.directionCode === value) ?? false
  const activeDirection = directionHas(direction) ? direction : directionHas(direction === "outbound" ? "inbound" : "outbound") ? (direction === "outbound" ? "inbound" : "outbound") : direction

  const trips = useMemo<Trip[]>(() => {
    if (!detail) return []
    const rows = detail.departures
      .filter((row) => row.directionCode === activeDirection)
      .filter((row) => period === "all" || periodOf(row.departTime) === period)
      .map<Trip>((row) => {
        const wait = isToday ? minutesOf(row.departTime) - nowMinutes : null
        return {
          id: `${detail.lineCode}-${detail.stationSlug}-${row.directionCode}-${row.sortOrder}`,
          time: row.departTime,
          title: t("recommendation.fromTo", { from: row.originName ?? detail.stationName, to: row.destName ?? "", fallback: "{{from}} → {{to}}" }),
          subtitle: detail.stationName,
          past: wait != null && wait < 0,
          next: false,
          mode: "metro",
          lineCode: detail.lineCode,
          lineName: detail.lineName,
          boardPlace: detail.stationName,
          destination: row.destName ?? "",
          extras: [
            ...(detail.hoursStart && detail.hoursEnd ? [{ label: t("recommendation.windowLabel", { fallback: "Khung giờ" }), value: `${detail.hoursStart}–${detail.hoursEnd}` }] : []),
            ...(detail.frequencyText ? [{ label: t("recommendation.frequencyLabel", { fallback: "Tần suất" }), value: detail.frequencyText }] : []),
          ],
          note: t("recommendation.metroSource", { date: formatSlash(isoDate(new Date())), fallback: "Nguồn metrohanoi.vn. Giờ tại ga, không dùng để tính cước." }),
          waitMinutes: wait,
          stops: [],
          ends: [],
        }
      })
      .filter((trip) => !upcomingOnly || !trip.past)
    const nextIndex = rows.findIndex((trip) => !trip.past)
    return rows.map((trip, index) => ({ ...trip, next: isToday && index === nextIndex && nextIndex >= 0 }))
  }, [detail, activeDirection, period, isToday, nowMinutes, upcomingOnly, t])

  if (listLoading) return <Card><Skeleton rows={4} /></Card>
  return (
    <View style={{ gap: 12 }}>
      {error ? <AlertBox kind="error" message={error} /> : null}
      {!line ? (
        <Card><EmptyState message={t("recommendation.empty", { fallback: "Chưa có biểu đồ giờ xuất bến." })} /></Card>
      ) : (
        <>
          <Picker label={t("ticket.routeFilterMetro", { fallback: "Metro" })} value={line.lineCode} onPick={(key) => { setLineCode(key); setSlug(null) }} items={visibleLines.map((item) => ({ key: item.lineCode, title: item.lineCode, sub: item.lineName }))} />
          <Picker label={t("recommendation.searchPlaceholder", { fallback: "Tìm tuyến, ga hoặc bến" })} value={station?.stationSlug ?? null} onPick={setSlug} items={line.stations.map((item) => ({ key: item.stationSlug, title: item.stationName, sub: item.hoursStart && item.hoursEnd ? `${item.hoursStart}–${item.hoursEnd}` : "" }))} />
          <View style={styles.directions}>
            <Chip active={activeDirection === "outbound"} onPress={() => setDirection("outbound")} label={t("recommendation.metroOutbound", { dest: detail?.departures.find((row) => row.directionCode === "outbound")?.destName ?? "", fallback: "Chiều đi · {{dest}}" })} />
            <Chip active={activeDirection === "inbound"} onPress={() => setDirection("inbound")} label={t("recommendation.metroInbound", { dest: detail?.departures.find((row) => row.directionCode === "inbound")?.destName ?? "", fallback: "Chiều về · {{dest}}" })} />
          </View>
          <Text variant="caption">{dayType === "weekday" ? t("recommendation.metroWeekday", { fallback: "Ngày thường" }) : t("recommendation.metroWeekend", { fallback: "Cuối tuần" })}</Text>
          <Card>{detailLoading ? <Skeleton rows={5} /> : trips.length === 0 && detail && !directionHas(activeDirection) ? <EmptyState message={t("recommendation.metroEmptyDirection", { fallback: "Chiều này không có chuyến tại ga." })} /> : <Timeline trips={trips} onOpen={onOpen} />}</Card>
        </>
      )}
    </View>
  )
}

function TripDetail({ trip, day }: { trip: Trip; day: Date }) {
  const { t } = useTranslation()
  const mapStops: MapStop[] = trip.stops.length > 1 ? trip.stops.map((stop) => ({ id: stop.sortOrder, name: stop.stopName, latitude: stop.latitude, longitude: stop.longitude, kind: "stop" as const })) : trip.ends
  return (
    <View style={{ gap: 12 }}>
      <Text variant="title" style={{ fontVariant: ["tabular-nums"] }}>{trip.time}</Text>
      <Text variant="heading">{`${trip.lineCode} — ${trip.lineName}`}</Text>
      <FieldList>
        <Field label={t("recommendation.boardAt", { fallback: "Lên xe tại" })}>{trip.boardPlace}</Field>
        {trip.destination ? <Field label={t("recommendation.towards", { fallback: "Hướng đi" })}>{trip.destination}</Field> : null}
        <Field label={t("recommendation.pickDate", { fallback: "Chọn ngày đi" })}>{formatSlash(isoDate(day))}</Field>
        {trip.waitMinutes != null ? <Field label={t("recommendation.nextBanner", { fallback: "Chuyến kế tiếp" })}>{trip.waitMinutes <= 0 ? t("recommendation.departsNow", { fallback: "Đúng giờ" }) : t("recommendation.inMinutes", { count: trip.waitMinutes, fallback: "Còn {{count}} phút" })}</Field> : null}
        {trip.extras.map((extra) => <Field key={extra.label} label={extra.label}>{extra.value}</Field>)}
      </FieldList>
      {mapStops.length > 0 ? <MapView stops={mapStops} mode={trip.mode} drawLine={trip.stops.length > 1} label={t("recommendation.lineMapTitle", { fallback: "Lộ trình trên bản đồ" })} /> : null}
      <Text variant="caption">{trip.note}</Text>
      <Text variant="caption">{t("recommendation.terminalOnly", { fallback: "Chỉ dùng để xem giờ và gợi ý chuyến. Không dùng để tính cước." })}</Text>
    </View>
  )
}

const styles = StyleSheet.create({
  chips: { flexDirection: "row", flexWrap: "wrap", gap: 8 },
  chip: { minHeight: MIN_TOUCH - 8, paddingHorizontal: 14, borderRadius: radius.pill, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.surface, alignItems: "center", justifyContent: "center" },
  chipOn: { backgroundColor: colors.primarySoft, borderColor: colors.primary },
  switchRow: { flexDirection: "row", alignItems: "center", justifyContent: "space-between" },
  day: { minWidth: 70, paddingVertical: 8, paddingHorizontal: 8, borderRadius: radius.md, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.surface, alignItems: "center" },
  dayOn: { backgroundColor: colors.primary, borderColor: colors.primary },
  directions: { flexDirection: "row", flexWrap: "wrap", gap: 8 },
  trip: { flexDirection: "row", alignItems: "center", gap: 10, minHeight: MIN_TOUCH + 8, paddingHorizontal: 10, borderRadius: radius.md, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.surface },
  tripNext: { borderColor: colors.primary, backgroundColor: colors.primarySoft },
  pick: { minWidth: 120, maxWidth: 220, padding: 10, borderRadius: radius.md, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.surface, gap: 2 },
  pickOn: { borderColor: colors.primary, backgroundColor: colors.primarySoft },
})
