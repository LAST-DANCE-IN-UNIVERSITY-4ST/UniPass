"use client"

import { ArrowLeftOutlined } from "@ant-design/icons"
import { Button } from "antd"
import { useEffect, useState } from "react"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { StopDto } from "../../../types/network"
import { addRecent, clearRecents, loadRecents, saveRecents, toPointValue, type RecentPoint } from "../lib/recentPoints"
import type { PointValue } from "../types"
import { PickerAddressTab } from "./PickerAddressTab"
import { PickerMapTab } from "./PickerMapTab"
import { PickerStopsTab } from "./PickerStopsTab"
import { PointsMap } from "./PointsMap"

type Tab = "address" | "map" | "stops"

/** A spot shown on the preview map beside the list, or null for none. */
export type PreviewSpot = { latitude: number; longitude: number; label: string } | null

type PointPickerModalProps = {
  /** Which end is being chosen. */
  target: "origin" | "destination"
  stops: readonly StopDto[]
  /** The point now set for this end, if any. */
  current: PointValue | null
  onSelect: (value: PointValue) => void
  onClose: () => void
}

/**
 * The full-screen dialog to choose the start or the end of a journey, with three tabs: Địa chỉ (type, my location for the start,
 * recent points), Bản đồ (click a point) and Điểm dừng (list of stops). It covers the whole screen, locks the page behind it and
 * closes with Esc or the back button. UNI-91 SPECS 1.21, Q31.
 */
export function PointPickerModal({ target, stops, current, onSelect, onClose }: PointPickerModalProps) {
  const { t } = useTranslation()
  const [tab, setTab] = useState<Tab>("address")
  // The spot of the result the pointer is on, drawn on the map beside the list on large screens.
  const [preview, setPreview] = useState<PreviewSpot>(null)
  // Set when the passenger leaves the address tab for the map because the address was not in the list.
  const [mapStart, setMapStart] = useState<{ near: { latitude: number; longitude: number } | null; hint: string } | null>(null)
  // Read once when the dialog opens. The dialog only mounts after a click in the browser, so storage is available.
  const [recents, setRecents] = useState<RecentPoint[]>(() => loadRecents())

  // The page behind does not scroll while the dialog is open, and Esc closes it.
  useEffect(() => {
    const previous = document.body.style.overflow
    document.body.style.overflow = "hidden"
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape") onClose()
    }
    window.addEventListener("keydown", onKey)
    return () => {
      document.body.style.overflow = previous
      window.removeEventListener("keydown", onKey)
    }
  }, [onClose])

  // Keeps the point in the recent list (except the device position) and hands it to the page.
  function choose(value: PointValue, label: string) {
    saveRecents(addRecent(loadRecents(), value, label))
    onSelect(value)
  }

  const title = target === "origin" ? t("journey.pickOriginTitle", { fallback: "Chọn điểm đi" }) : t("journey.pickDestinationTitle", { fallback: "Chọn điểm đến" })
  const tabs: { key: Tab; label: string }[] = [
    { key: "address", label: t("journey.tabAddress", { fallback: "Địa chỉ" }) },
    { key: "map", label: t("journey.tabMap", { fallback: "Bản đồ" }) },
    { key: "stops", label: t("journey.tabStops", { fallback: "Điểm dừng" }) },
  ]

  return (
    <div className="fixed inset-0 z-[3000] flex bg-text/40 md:items-center md:justify-center md:p-6" onMouseDown={(event) => event.target === event.currentTarget && onClose()}>
    <div
      role="dialog"
      aria-modal="true"
      aria-label={title}
      className="flex h-dvh w-screen flex-col overflow-hidden bg-surface text-text md:h-[min(44rem,92dvh)] md:w-[min(64rem,100%)] md:rounded-2xl md:shadow-popover"
    >
      <header className="flex items-center gap-1 border-b border-border bg-surface px-2 pb-1 pt-[max(0.25rem,env(safe-area-inset-top))] md:px-3 md:py-2">
        <Button type="text" size="large" aria-label={t("journey.back", { fallback: "Quay lại" })} icon={<ArrowLeftOutlined />} onClick={onClose} />
        <h2 className="m-0 min-w-0 flex-1 text-lg font-bold text-text">{title}</h2>
      </header>

      <div role="tablist" aria-label={title} className="flex border-b border-border bg-surface">
        {tabs.map((item) => (
          <button
            key={item.key}
            type="button"
            role="tab"
            aria-selected={tab === item.key}
            onClick={() => {
              setMapStart(null)
              setTab(item.key)
            }}
            className={`min-h-12 flex-1 cursor-pointer touch-manipulation border-0 border-b-2 bg-transparent px-2 text-base font-semibold ${
              tab === item.key ? "border-primary text-primary" : "border-transparent text-text-muted"
            }`}
          >
            {item.label}
          </button>
        ))}
      </div>

      <div className="flex min-h-0 flex-1">
      <div
        role="tabpanel"
        className={`flex min-h-0 w-full flex-1 flex-col overflow-y-auto px-4 pb-[max(1rem,env(safe-area-inset-bottom))] pt-3 ${
          tab === "map" ? "" : "md:w-[26rem] md:flex-none md:border-r md:border-border"
        }`}
      >
        {tab === "address" ? (
          <PickerAddressTab
            allowLocation={target === "origin"}
            recents={recents}
            onChoose={choose}
            onChooseRecent={(recent) => choose(toPointValue(recent), recent.label)}
            onClearRecents={() => {
              clearRecents()
              setRecents([])
            }}
            onPreview={(spot) => spot && setPreview(spot)}
            onOpenMap={(start) => {
              setMapStart(start)
              setTab("map")
            }}
          />
        ) : null}
        {tab === "map" ? (
          <PickerMapTab
            target={target}
            initial={current?.kind === "coords" && !current.fromDevice ? { latitude: current.latitude, longitude: current.longitude } : null}
            startNear={mapStart?.near ?? null}
            nameHint={mapStart?.hint ?? ""}
            onChoose={(latitude, longitude, label) => choose({ kind: "coords", latitude, longitude, label }, label)}
          />
        ) : null}
        {tab === "stops" ? (
          <PickerStopsTab stops={stops} onChoose={(stop) => choose({ kind: "stop", stopId: stop.stopId }, stop.stopName)} onPreview={(spot) => spot && setPreview(spot)} />
        ) : null}
      </div>
      {tab !== "map" ? (
        <div className="relative hidden min-w-0 flex-1 bg-surface-muted md:block">
          <PointsMap
            origin={target === "origin" ? preview : null}
            destination={target === "destination" ? preview : null}
            focus={preview}
            ariaLabel={t("journey.previewMap", { fallback: "Bản đồ xem trước" })}
            className="absolute inset-0 z-0"
          />
          {!preview ? (
            <p className="pointer-events-none absolute inset-x-0 top-4 z-[500] mx-auto w-fit max-w-[80%] rounded-full bg-surface px-4 py-2 text-center text-sm text-text-muted shadow-card">
              {t("journey.previewHint", { fallback: "Rê chuột vào một kết quả để xem vị trí trên bản đồ." })}
            </p>
          ) : null}
        </div>
      ) : null}
      </div>
    </div>
    </div>
  )
}
