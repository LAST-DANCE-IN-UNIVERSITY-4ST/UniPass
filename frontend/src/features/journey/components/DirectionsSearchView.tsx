"use client"

import { Alert, Button, Segmented } from "antd"
import { SearchOutlined, SwapOutlined } from "@ant-design/icons"
import { useState } from "react"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { StopDto } from "../../../types/network"
import { labelledPointOf } from "../lib/points"
import type { JourneyPriority, PointValue } from "../types"
import { DirectionsPointField } from "./DirectionsPointField"
import { PointPickerModal } from "./PointPickerModal"
import { PointsMap } from "./PointsMap"

type Editing = "origin" | "destination" | null

type DirectionsSearchViewProps = {
  stops: readonly StopDto[]
  origin: PointValue | null
  destination: PointValue | null
  priority: JourneyPriority
  loading: boolean
  error: string | null
  onOrigin: (value: PointValue | null) => void
  onDestination: (value: PointValue | null) => void
  onPriority: (value: JourneyPriority) => void
  onSwap: () => void
  onSearch: () => void
}

/**
 * The search screen: a fixed section on top with two buttons, the start (A) and the end (B), and the map below it. Pressing a
 * button opens a full-screen dialog with the tabs Địa chỉ, Bản đồ and Điểm dừng to choose that point; the chosen point drops a
 * pulsing pin on the map at once. On a phone A and B are stacked; from the medium width they sit side by side. UNI-91 SPECS 1.20, 1.21.
 */
export function DirectionsSearchView({
  stops,
  origin,
  destination,
  priority,
  loading,
  error,
  onOrigin,
  onDestination,
  onPriority,
  onSwap,
  onSearch,
}: DirectionsSearchViewProps) {
  const { t } = useTranslation()
  const [editing, setEditing] = useState<Editing>(null)
  const ready = origin !== null && destination !== null
  const originPoint = labelledPointOf(origin, stops)
  const destinationPoint = labelledPointOf(destination, stops)

  return (
    <div className="flex flex-1 flex-col gap-3">
      <section
        aria-label={t("journey.title", { fallback: "Tìm đường" })}
        className="flex flex-col gap-3 rounded-2xl border border-border bg-surface p-3 shadow-card sm:p-4"
      >
        <div className="flex items-stretch gap-2">
          <div className="relative grid min-w-0 flex-1 grid-cols-[minmax(0,1fr)] gap-3 md:grid-cols-[repeat(2,minmax(0,1fr))] md:gap-3">
            <span aria-hidden className="absolute bottom-6 left-[13px] top-8 w-0 border-l-2 border-dotted border-border md:hidden" />
            <DirectionsPointField
              letter="A"
              placeholder={t("journey.pickOriginTitle", { fallback: "Chọn điểm đi" })}
              label={originPoint?.label ?? null}
              value={origin}
              onOpen={() => setEditing("origin")}
              onClear={() => onOrigin(null)}
            />
            <DirectionsPointField
              letter="B"
              placeholder={t("journey.pickDestinationTitle", { fallback: "Chọn điểm đến" })}
              label={destinationPoint?.label ?? null}
              value={destination}
              onOpen={() => setEditing("destination")}
              onClear={() => onDestination(null)}
            />
          </div>
          <Button
            shape="circle"
            size="large"
            aria-label={t("journey.swap", { fallback: "Đổi điểm đi và điểm đến" })}
            title={t("journey.swap", { fallback: "Đổi điểm đi và điểm đến" })}
            icon={<SwapOutlined className="rotate-90 md:rotate-0" />}
            onClick={onSwap}
            disabled={!origin && !destination}
            className="self-center"
          />
        </div>

        {error ? <Alert type="error" showIcon title={error} /> : null}

        <div className="flex flex-col gap-2 md:flex-row md:items-center md:justify-between md:gap-4">
          <Segmented<JourneyPriority>
            block
            size="middle"
            value={priority}
            onChange={onPriority}
            className="md:w-80"
            options={[
              { value: "FASTEST", label: t("journey.priorityFastest", { fallback: "Nhanh nhất" }) },
              { value: "BALANCED", label: t("journey.priorityBalanced", { fallback: "Cân bằng" }) },
              { value: "SAVER", label: t("journey.prioritySaver", { fallback: "Tiết kiệm" }) },
            ]}
          />
          <Button type="primary" size="large" icon={<SearchOutlined />} loading={loading} disabled={!ready} onClick={onSearch} className="w-full md:w-52">
            {t("journey.findRoute", { fallback: "TÌM ĐƯỜNG" })}
          </Button>
        </div>
      </section>

      {/* The map fills the width of the page (it cancels the page padding) and the rest of the screen height. */}
      <div className="relative -mx-3 -mb-3 min-h-[22rem] flex-1 overflow-hidden border-y border-border bg-surface-muted sm:-mx-6 sm:-mb-6 md:-mx-8 md:-mb-8">
        <PointsMap
          origin={originPoint}
          destination={destinationPoint}
          ariaLabel={t("journey.mapLabel", { fallback: "Bản đồ điểm đi và điểm đến" })}
          className="absolute inset-0 z-0"
        />
      </div>

      {editing ? (
        <PointPickerModal
          target={editing}
          stops={stops}
          current={editing === "origin" ? origin : destination}
          onSelect={(value) => {
            if (editing === "origin") onOrigin(value)
            else onDestination(value)
            setEditing(null)
          }}
          onClose={() => setEditing(null)}
        />
      ) : null}
    </div>
  )
}
