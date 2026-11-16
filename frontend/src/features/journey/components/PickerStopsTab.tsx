"use client"

import { SearchOutlined } from "@ant-design/icons"
import { Input, Tag } from "antd"
import { useMemo, useState } from "react"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { StopDto } from "../../../types/network"
import { stopMatches } from "../lib/journeyText"
import type { PreviewSpot } from "./PointPickerModal"
import { BusIcon, MetroIcon } from "./TransitIcons"

type PickerStopsTabProps = {
  stops: readonly StopDto[]
  onChoose: (stop: StopDto) => void
  /** Shows a spot on the preview map while the pointer or focus is on a stop (large screens). */
  onPreview?: (spot: PreviewSpot) => void
}

/** Tab "Điểm dừng": every stop and station, with a box to narrow the list by name or code (accents ignored). */
export function PickerStopsTab({ stops, onChoose, onPreview }: PickerStopsTabProps) {
  const { t } = useTranslation()
  const [query, setQuery] = useState("")
  const shown = useMemo(() => stops.filter((stop) => stopMatches(stop, query)), [stops, query])

  return (
    <div className="flex flex-col gap-3">
      <Input
        allowClear
        size="middle"
        styles={{ input: { fontSize: 16 } }}
        value={query}
        onChange={(event) => setQuery(event.target.value)}
        placeholder={t("journey.filterStops", { fallback: "Lọc theo tên trạm hoặc ga" })}
        prefix={<SearchOutlined className="text-text-muted" />}
      />
      {shown.length === 0 ? (
        <p className="m-0 text-sm text-text-muted">{t("journey.noStopFound", { fallback: "Không tìm thấy kết quả" })}</p>
      ) : (
        <ul className="m-0 flex list-none flex-col divide-y divide-border p-0">
          {shown.map((stop) => {
            const metro = stop.stopKind === "METRO_STATION"
            return (
              <li key={stop.stopId}>
                <button
                  type="button"
                  onClick={() => onChoose(stop)}
                  onMouseEnter={() => onPreview?.({ latitude: stop.latitude, longitude: stop.longitude, label: stop.stopName })}
                  onFocus={() => onPreview?.({ latitude: stop.latitude, longitude: stop.longitude, label: stop.stopName })}
                  className="flex w-full cursor-pointer items-center gap-3 border-0 bg-transparent px-1 py-3.5 text-left text-base text-text"
                >
                  <span aria-hidden className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-base ${metro ? "bg-success-soft text-metro" : "bg-info-soft text-info"}`}>
                    {metro ? <MetroIcon /> : <BusIcon />}
                  </span>
                  <span className="min-w-0 flex-1">
                    <span className="block break-words font-medium">{stop.stopName}</span>
                    <span className="block text-xs text-text-muted">{stop.stopCode}</span>
                  </span>
                  <Tag color={metro ? "success" : "processing"} className="m-0 shrink-0">
                    {metro ? t("journey.metro", { fallback: "Metro" }) : t("journey.bus", { fallback: "Xe buýt" })}
                  </Tag>
                </button>
              </li>
            )
          })}
        </ul>
      )}
    </div>
  )
}
