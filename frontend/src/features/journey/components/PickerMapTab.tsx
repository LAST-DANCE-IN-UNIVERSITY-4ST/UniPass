"use client"

import { Button } from "antd"
import { useEffect, useState } from "react"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { locate } from "../lib/locate"
import { PointsMap, type GeoSpot } from "./PointsMap"

type PickerMapTabProps = {
  /** Which end is being chosen, so the pin shows A or B. */
  target: "origin" | "destination"
  /** The point already chosen for this end, shown as the starting pin when it is a coordinate. */
  initial: { latitude: number; longitude: number } | null
  onChoose: (latitude: number, longitude: number, label: string) => void
  /** Coming from an address the list lacks: open near this spot instead of the passenger's position (UNI-91 Q31). */
  startNear?: { latitude: number; longitude: number } | null
  /** The address the passenger typed; the chosen point carries this name instead of its coordinates. */
  nameHint?: string
}

/** Tab "Bản đồ": click anywhere on the map to drop a pin, then use that point. The point is used once and never stored (Q8). */
export function PickerMapTab({ target, initial, onChoose, startNear = null, nameHint = "" }: PickerMapTabProps) {
  const { t } = useTranslation()
  const [picked, setPicked] = useState<{ latitude: number; longitude: number } | null>(initial)
  // The passenger's own position, only to open the map around them and draw a dot; it is not chosen and never stored (UNI-91 Q8).
  const [here, setHere] = useState<GeoSpot | null>(null)
  // Coming from a typed address, the map opens near that address, so the passenger's position is not looked for.
  const fromAddress = Boolean(startNear || nameHint)
  const [finding, setFinding] = useState(!fromAddress)

  useEffect(() => {
    if (fromAddress) return
    const controller = new AbortController()
    void locate({ signal: controller.signal, waitMs: 20_000, highAccuracyAfterMs: 3_000 }).then((outcome) => {
      if (controller.signal.aborted) return
      setFinding(false)
      if (outcome.ok) setHere({ latitude: outcome.position.latitude, longitude: outcome.position.longitude })
    })
    return () => controller.abort()
    // Looked up once when the tab opens.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])
  const label = (point: { latitude: number; longitude: number }) => ({
    ...point,
    label:
      nameHint ||
      t("journey.mapPoint", {
        fallback: "Điểm trên bản đồ ({{lat}}, {{lon}})",
        lat: point.latitude.toFixed(5),
        lon: point.longitude.toFixed(5),
      }),
  })
  const pin = picked ? label(picked) : null

  return (
    <div className="flex h-full min-h-0 flex-col gap-2">
      <p className="m-0 text-sm text-text-muted">
        {nameHint
          ? t("journey.mapNearHint", { fallback: "Bấm đúng vị trí của “{{name}}” trên bản đồ.", name: nameHint })
          : t("journey.mapPickHint", { fallback: "Bấm vào bản đồ để chọn một điểm." })}{" "}
        {finding && !initial && !nameHint
          ? t("journey.mapFinding", { fallback: "Đang xác định vị trí của bạn để hiện bản đồ quanh đó…" })
          : !here && !initial && !nameHint
            ? t("journey.mapNoHere", { fallback: "Chưa xác định được vị trí của bạn, bản đồ đang hiện Hà Nội." })
            : null}
      </p>
      <div className="relative min-h-64 flex-1 overflow-hidden rounded-xl border border-border">
        <PointsMap
          origin={target === "origin" ? pin : null}
          destination={target === "destination" ? pin : null}
          picking={target}
          onPick={(latitude, longitude) => setPicked({ latitude, longitude })}
          focus={initial ?? startNear ?? here}
          here={here}
          hereLabel={t("journey.hereLabel", { fallback: "Vị trí của bạn" })}
          ariaLabel={t("journey.mapLabel", { fallback: "Bản đồ chọn điểm" })}
          className="absolute inset-0 z-0"
        />
      </div>
      <div className="flex items-center justify-between gap-3">
        <p className="m-0 min-w-0 flex-1 break-words text-sm text-text">{pin ? pin.label : t("journey.mapNone", { fallback: "Chưa chọn điểm nào." })}</p>
        <Button type="primary" disabled={!picked} onClick={() => picked && onChoose(picked.latitude, picked.longitude, label(picked).label)}>
          {t("journey.mapPickUse", { fallback: "Dùng điểm này" })}
        </Button>
      </div>
    </div>
  )
}
