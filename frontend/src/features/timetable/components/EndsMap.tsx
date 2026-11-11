"use client"

import { useState } from "react"
import { Modal } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { RouteMap, type RouteMapStop } from "../../gate/components/RouteMap"

export type MapStop = {
  stopName: string
  latitude: number
  longitude: number
}

function point(latitude: number | null | undefined, longitude: number | null | undefined): { latitude: number; longitude: number } | null {
  if (latitude == null || longitude == null || !Number.isFinite(latitude) || !Number.isFinite(longitude)) return null
  return { latitude, longitude }
}

/** Map of one published direction. Stops come from the timetable API, in travel order. */
export function EndsMap({
  fromName,
  toName,
  fromLatitude,
  fromLongitude,
  toLatitude,
  toLongitude,
  stops,
  mode,
  compact = false,
}: {
  fromName: string
  toName: string
  fromLatitude: number | null
  fromLongitude: number | null
  toLatitude: number | null
  toLongitude: number | null
  stops: readonly MapStop[]
  mode: "bus" | "metro"
  compact?: boolean
}) {
  const { t } = useTranslation()
  const [open, setOpen] = useState(false)
  const along = stops.filter((stop) => Number.isFinite(stop.latitude) && Number.isFinite(stop.longitude))
  const markers: RouteMapStop[] = []
  if (along.length >= 2) {
    along.forEach((stop, index) => {
      const kind = index === 0 ? "board" : index === along.length - 1 ? "alight" : "stop"
      markers.push({
        id: `${kind}-${index}`,
        code: String(index + 1),
        name: stop.stopName,
        latitude: stop.latitude,
        longitude: stop.longitude,
        kind,
      })
    })
  } else {
    const from = point(fromLatitude, fromLongitude)
    const to = point(toLatitude, toLongitude)
    if (from && to) {
      markers.push(
        { id: "from", code: fromName, name: fromName, latitude: from.latitude, longitude: from.longitude, kind: "board" },
        { id: "to", code: toName, name: toName, latitude: to.latitude, longitude: to.longitude, kind: "alight" },
      )
    }
  }

  const title = t("recommendation.fromTo", { from: fromName, to: toName, fallback: "{{from}} → {{to}}" })
  const stopCount =
    along.length >= 2 ? t("recommendation.lineMapStops", { count: along.length, fallback: "{{count}} điểm dừng" }) : ""
  const caption =
    along.length >= 2
      ? t("recommendation.lineMapStopPath", {
          count: along.length,
          fallback: "{{count}} điểm dừng theo chiều này. Nét nối theo thứ tự điểm dừng, chưa phải mép đường.",
        })
      : t("recommendation.lineMapEnds", {
          fallback: "Hai đầu bến. Nét nối là hướng đi, chưa phải lộ trình từng điểm dừng.",
        })
  const mapLabel = t("recommendation.lineMapTitle", { fallback: "Lộ trình trên bản đồ" })

  const openButton =
    markers.length >= 2 ? (
      <button
        type="button"
        onClick={() => setOpen(true)}
        className="inline-flex min-h-10 items-center rounded-lg border border-primary-border bg-surface px-3 text-sm font-semibold text-primary-dark"
      >
        {t("recommendation.lineMapOpen", { fallback: "Xem chi tiết" })}
      </button>
    ) : null

  const map = (
    <>
      <RouteMap stops={markers} mode={mode} frameClassName={compact ? "h-[320px]" : undefined} ariaLabel={mapLabel} />
      {markers.length >= 2 ? <p className="m-0 mt-2 text-xs text-text-muted">{caption}</p> : null}
    </>
  )

  const detail = (
    <Modal
      title={
        <span className="block pr-8">
          <span className="block text-base font-bold text-text">{title}</span>
          {stopCount ? <span className="mt-0.5 block text-xs font-normal text-text-muted">{stopCount}</span> : null}
        </span>
      }
      open={open}
      onCancel={() => setOpen(false)}
      footer={null}
      destroyOnHidden
      centered={false}
      width="calc(100vw - 16px)"
      zIndex={1600}
      style={{ top: 8, maxWidth: "none", paddingBottom: 0 }}
      styles={{ body: { paddingTop: 8 } }}
    >
      <div className="flex flex-col gap-3 lg:flex-row">
        <div className="min-w-0 flex-1">
          <RouteMap
            stops={markers}
            mode={mode}
            frameClassName="h-[68dvh] lg:h-[calc(100dvh-8.5rem)]"
            ariaLabel={mapLabel}
          />
          <p className="m-0 mt-2 text-xs text-text-muted">{caption}</p>
        </div>
        <div className="lg:w-80">
          <h4 className="m-0 text-sm font-bold text-text">{t("recommendation.lineMapStopList", { fallback: "Điểm dừng" })}</h4>
          <ol className="m-0 mt-2 max-h-[24dvh] list-none space-y-1 overflow-y-auto p-0 lg:max-h-[calc(100dvh-10rem)]">
            {markers.map((stop, index) => (
              <li key={stop.id} className="flex gap-2 rounded-lg px-1 py-1 text-sm text-text">
                <span className="w-7 shrink-0 font-semibold tabular-nums text-text-muted">{index + 1}</span>
                <span className={index === 0 || index === markers.length - 1 ? "font-semibold" : undefined}>{stop.name}</span>
              </li>
            ))}
          </ol>
        </div>
      </div>
    </Modal>
  )

  if (compact) {
    return (
      <div>
        <div className="mb-2 flex justify-end">{openButton}</div>
        {map}
        {detail}
      </div>
    )
  }

  return (
    <aside className="overflow-hidden rounded-2xl border border-border bg-surface shadow-card xl:sticky xl:top-4 xl:self-start">
      <div className="flex items-start justify-between gap-3 border-b border-border px-4 py-3">
        <div className="min-w-0">
          <h3 className="m-0 text-sm font-bold text-text">{mapLabel}</h3>
          <p className="m-0 mt-1 text-xs text-text-muted">
            {title}
            {stopCount ? ` · ${stopCount}` : ""}
          </p>
        </div>
        {openButton}
      </div>
      <div className="p-3">
        {map}
        {detail}
      </div>
    </aside>
  )
}
