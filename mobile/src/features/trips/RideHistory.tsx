import { useCallback, useEffect, useMemo, useRef, useState } from "react"
import { Pressable, StyleSheet, View } from "react-native"
import { AlertBox, Button, Card, EmptyState, Field, FieldList, Segmented, Sheet, Skeleton, Tag, Text, TextField, type Tone } from "../../components/ui"
import { ApiError } from "../../lib/api/apiClient"
import { useTranslation, type Translate } from "../../lib/i18n/i18nContext"
import { shortDashes } from "../../lib/util/shortDashes"
import { listMyRides } from "../../services/rideService"
import { colors, radius } from "../../theme/tokens"
import type { RideHistory as Ride } from "../../types/ride"
import { formatDateTime } from "../clearing/lib/clearingFormat"
import type { MapStop } from "../map/buildMapHtml"
import { MapView } from "../map/MapView"
import { formatRideDistance } from "../ride/lib/formatRideDistance"
import { EMPTY_RIDE_FILTER, hasRideFilter, toRideQuery, type RideFilterState } from "../ride/lib/rideFilter"
import { formatVnd } from "../wallet/lib/ledgerLabel"

const PAGE_SIZE = 10
const TEXT_DEBOUNCE_MS = 350
const STATUS_TONE: Record<Ride["status"], Tone> = { OPEN: "info", COMPLETED: "success", EXIT_INFERRED: "warning", CANCELLED: "neutral", DISPUTED: "danger", FARE_FAILED: "danger" }

/** `dd/mm/yyyy` as `yyyy-MM-dd`, or null. */
function dayOf(text: string): string | null {
  const match = /^(\d{1,2})\/(\d{1,2})\/(\d{4})$/.exec(text.trim())
  if (!match) return null
  const iso = `${match[3]}-${match[2].padStart(2, "0")}-${match[1].padStart(2, "0")}`
  return Number.isNaN(Date.parse(iso)) ? null : iso
}

function durationLabel(from: string, to: string | null, t: Translate): string {
  if (!to) return t("ride.onBoard", { fallback: "Đang trên xe" })
  const minutes = Math.max(0, Math.round((Date.parse(to) - Date.parse(from)) / 60_000))
  if (Number.isNaN(minutes)) return "-"
  return minutes >= 60 ? `${Math.floor(minutes / 60)} giờ ${minutes % 60} phút` : `${minutes} phút`
}

function rideMapStops(ride: Ride, t: Translate): MapStop[] {
  const stops: MapStop[] = []
  if (ride.originLatitude != null && ride.originLongitude != null) {
    stops.push({ id: "board", code: ride.originStopCode ?? "", name: ride.originStopName ?? t("ride.unknownStop", { fallback: "Không rõ điểm dừng" }), latitude: ride.originLatitude, longitude: ride.originLongitude, kind: "board" })
  }
  if (ride.destinationLatitude != null && ride.destinationLongitude != null) {
    stops.push({ id: "alight", code: ride.destinationStopCode ?? "", name: ride.destinationStopName ?? t("ride.unknownStop", { fallback: "Không rõ điểm dừng" }), latitude: ride.destinationLatitude, longitude: ride.destinationLongitude, kind: "alight" })
  }
  return stops
}

/** The rider's own rides, newest first, with a text box, bus or metro, and a date range (UNI-80 Q8). "Load more" adds the next page. */
export function RideHistory({ active }: { active: boolean }) {
  const { t } = useTranslation()
  const [fromText, setFromText] = useState("")
  const [toText, setToText] = useState("")
  const [filter, setFilter] = useState<RideFilterState>(EMPTY_RIDE_FILTER)
  const [debouncedText, setDebouncedText] = useState("")
  const [items, setItems] = useState<Ride[]>([])
  const [total, setTotal] = useState(0)
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [more, setMore] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [selected, setSelected] = useState<Ride | null>(null)
  const latestRequest = useRef(0)

  // The text box waits for a pause in typing before it asks the server.
  useEffect(() => {
    const timer = setTimeout(() => setDebouncedText(filter.text), TEXT_DEBOUNCE_MS)
    return () => clearTimeout(timer)
  }, [filter.text])

  const fromDay = fromText ? dayOf(fromText) : null
  const toDay = toText ? dayOf(toText) : null
  const dateError = Boolean((fromText && !fromDay) || (toText && !toDay))
  const query = useMemo(() => toRideQuery({ ...filter, text: debouncedText, fromDay, toDay }), [filter, debouncedText, fromDay, toDay])
  const queryKey = JSON.stringify(query)

  const load = useCallback(
    async (nextPage: number) => {
      const request = ++latestRequest.current
      if (dateError) {
        setLoading(false)
        setMore(false)
        return
      }
      if (nextPage === 0) setLoading(true)
      else setMore(true)
      setError(null)
      try {
        const result = await listMyRides(nextPage, PAGE_SIZE, JSON.parse(queryKey) as ReturnType<typeof toRideQuery>)
        if (request !== latestRequest.current) return
        const rides = result.items.map((ride) => ({
          ...ride,
          routeCode: ride.routeCode && shortDashes(ride.routeCode),
          routeName: ride.routeName && shortDashes(ride.routeName),
          originStopName: ride.originStopName && shortDashes(ride.originStopName),
          destinationStopName: ride.destinationStopName && shortDashes(ride.destinationStopName),
        }))
        setItems((current) => (nextPage === 0 ? rides : [...current, ...rides]))
        setTotal(result.totalElements)
        setPage(nextPage)
      } catch (err) {
        if (request !== latestRequest.current) return
        setError(err instanceof ApiError && err.message ? err.message : t("ride.loadError", { fallback: "Không tải được lịch sử chuyến đi" }))
      } finally {
        if (request === latestRequest.current) {
          setLoading(false)
          setMore(false)
        }
      }
    },
    [queryKey, dateError, t],
  )

  useEffect(() => {
    if (!active) return
    void load(0)
    return () => {
      // A request from before opening search must not overwrite the refreshed history.
      latestRequest.current++
    }
  }, [active, load])

  // Keep the current filters while the passenger is looking up another trip.
  if (!active) return null

  const filtered = hasRideFilter({ ...filter, text: debouncedText, fromDay, toDay })

  return (
    <View style={{ gap: 12 }}>
      <Card style={{ gap: 12 }}>
        <TextField
          label={t("ride.filterSearchPlaceholder", { fallback: "Tìm tuyến hoặc điểm lên, điểm xuống" })}
          value={filter.text}
          onChangeText={(text) => setFilter((current) => ({ ...current, text }))}
          maxLength={100}
          autoCapitalize="none"
        />
        <Segmented<RideFilterState["mode"]>
          value={filter.mode}
          onChange={(mode) => setFilter((current) => ({ ...current, mode }))}
          options={[
            { value: "ALL", label: t("ride.filterModeAll", { fallback: "Tất cả" }) },
            { value: "BUS", label: t("ride.filterModeBus", { fallback: "Xe buýt" }) },
            { value: "METRO", label: t("ride.filterModeMetro", { fallback: "Metro" }) },
          ]}
        />
        <View style={styles.range}>
          <View style={{ flex: 1 }}>
            <TextField label={t("ride.filterFrom", { fallback: "Từ ngày" })} value={fromText} onChangeText={setFromText} placeholder="dd/mm/yyyy" keyboardType="numbers-and-punctuation" maxLength={10} />
          </View>
          <View style={{ flex: 1 }}>
            <TextField label={t("ride.filterTo", { fallback: "Đến ngày" })} value={toText} onChangeText={setToText} placeholder="dd/mm/yyyy" keyboardType="numbers-and-punctuation" maxLength={10} />
          </View>
        </View>
        {dateError ? <AlertBox kind="warning" message={t("mobile.dateFormat", { fallback: "Nhập ngày theo dạng dd/mm/yyyy, ví dụ 05/11/2026." })} /> : null}
        {filtered ? (
          <Button
            kind="link"
            title={t("ride.filterClear", { fallback: "Xóa bộ lọc" })}
            onPress={() => {
              setFilter(EMPTY_RIDE_FILTER)
              setFromText("")
              setToText("")
            }}
          />
        ) : null}
      </Card>

      {error ? <AlertBox kind="error" message={error} /> : null}
      {loading ? (
        <Card>
          <Skeleton rows={5} />
        </Card>
      ) : items.length === 0 ? (
        <Card>
          <EmptyState message={filtered ? t("ride.emptyFiltered", { fallback: "Không có chuyến nào khớp bộ lọc" }) : t("ride.empty", { fallback: "Bạn chưa có chuyến đi nào" })} />
        </Card>
      ) : (
        <>
          <Text variant="caption">{t("ride.tripCount", { count: total, fallback: "{{count}} chuyến" })}</Text>
          {items.map((ride) => (
            <Pressable key={ride.rideId} accessibilityRole="button" onPress={() => setSelected(ride)} style={[styles.row, { borderLeftColor: ride.mode === "METRO" ? colors.metro : colors.info }]}>
              <View style={{ flex: 1, gap: 2 }}>
                <View style={styles.badges}>
                  <Tag tone={ride.mode === "METRO" ? "success" : "info"} label={t(`ride.mode.${ride.mode}`, { fallback: ride.mode })} />
                  <Text variant="body" style={{ fontWeight: "700", flexShrink: 1 }} numberOfLines={1}>
                    {ride.routeCode ?? ride.routeName ?? t("ride.unknownRoute", { fallback: "Tuyến chưa rõ" })}
                  </Text>
                </View>
                {ride.routeName ? <Text variant="caption" numberOfLines={1}>{ride.routeName}</Text> : null}
                <Text variant="body" numberOfLines={1}>{`${ride.originStopName ?? t("ride.unknownStop", { fallback: "Không rõ điểm dừng" })} → ${ride.destinationStopName ?? t("ride.notYetAlighted", { fallback: "Chưa quẹt xuống" })}`}</Text>
                <Text variant="caption">{formatDateTime(ride.boardedAt)}</Text>
              </View>
              <View style={{ alignItems: "flex-end", gap: 4 }}>
                <Tag tone={STATUS_TONE[ride.status]} label={t(`ride.status.${ride.status}`, { fallback: ride.status })} />
                <Text variant="body" color={ride.fareAmountVnd != null ? colors.primary : colors.textMuted} style={{ fontWeight: "700" }}>
                  {ride.fareAmountVnd != null ? formatVnd(ride.fareAmountVnd) : "-"}
                </Text>
              </View>
            </Pressable>
          ))}
          {items.length < total ? <Button loading={more} title={t("mobile.loadMore", { fallback: "Xem thêm" })} onPress={() => void load(page + 1)} /> : null}
        </>
      )}

      <Sheet visible={selected != null} title={t("ride.detailTitle", { fallback: "Chi tiết chuyến đi" })} onClose={() => setSelected(null)}>
        {selected ? <RideDetail ride={selected} /> : null}
      </Sheet>
    </View>
  )
}

function RideDetail({ ride }: { ride: Ride }) {
  const { t, locale } = useTranslation()
  const mapStops = rideMapStops(ride, t)
  return (
    <View style={{ gap: 12 }}>
      <View style={styles.badges}>
        <Tag tone={ride.mode === "METRO" ? "success" : "info"} label={t(`ride.mode.${ride.mode}`, { fallback: ride.mode })} />
        <Text variant="heading">{ride.routeCode ?? ride.routeName ?? ""}</Text>
      </View>
      {ride.routeName ? <Text variant="muted">{ride.routeName}</Text> : null}
      <FieldList>
        <Field label={t("ride.boardedAt", { fallback: "Giờ lên" })}>{formatDateTime(ride.boardedAt)}</Field>
        <Field label={t("ride.originStop", { fallback: "Điểm lên" })}>{ride.originStopName ?? t("ride.unknownStop", { fallback: "Không rõ điểm dừng" })}</Field>
        <Field label={t("ride.alightedAt", { fallback: "Giờ xuống" })}>{ride.alightedAt ? formatDateTime(ride.alightedAt) : "-"}</Field>
        <Field label={t("ride.destinationStop", { fallback: "Điểm xuống" })}>{ride.destinationStopName ?? (ride.alightedAt ? t("ride.unknownStop", { fallback: "Không rõ điểm dừng" }) : t("ride.notYetAlighted", { fallback: "Chưa quẹt xuống" }))}</Field>
        <Field label={t("ride.duration", { fallback: "Thời gian trên xe" })}>{durationLabel(ride.boardedAt, ride.alightedAt, t)}</Field>
        <Field label={t("ride.distance", { fallback: "Quãng đường" })}>{formatRideDistance(ride.distanceM, locale, t)}</Field>
        <Field label={t("ride.farePending", { fallback: "Cước" })} strong>
          {ride.fareAmountVnd != null ? formatVnd(ride.fareAmountVnd) : t("ride.farePending", { fallback: "Chưa chốt cước" })}
        </Field>
        <Field label={t("ride.payment", { fallback: "Thanh toán" })}>{ride.paymentClass ? t(`ride.paymentClass.${ride.paymentClass}`, { fallback: ride.paymentClass }) : t("ride.paymentUnknown", { fallback: "Không rõ" })}</Field>
        <Field label={t("ride.coverage", { fallback: "Nguồn cước" })}>{t(`ride.coverageType.${ride.coverageType}`, { fallback: ride.coverageType })}</Field>
        <Field label={t("ride.rideId", { fallback: "Mã chuyến" })}>{`#${ride.rideId}`}</Field>
      </FieldList>
      {mapStops.length > 0 ? <MapView stops={mapStops} mode={ride.mode === "METRO" ? "metro" : "bus"} drawLine={false} label={t("ride.mapAria", { fallback: "Bản đồ điểm lên và điểm xuống của chuyến đi" })} /> : null}
    </View>
  )
}

const styles = StyleSheet.create({
  range: { flexDirection: "row", gap: 10 },
  row: { flexDirection: "row", gap: 10, padding: 12, borderRadius: radius.md, borderWidth: 1, borderColor: colors.border, borderLeftWidth: 4, backgroundColor: colors.surface },
  badges: { flexDirection: "row", alignItems: "center", gap: 8 },
})
