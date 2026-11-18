"use client"

import { SearchOutlined } from "@ant-design/icons"
import { Button, DatePicker, Input, Segmented } from "antd"
import dayjs, { type Dayjs } from "dayjs"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { EMPTY_RIDE_FILTER, hasRideFilter, type RideFilterState } from "../lib/rideFilter"

export interface RideHistoryFiltersProps {
  value: RideFilterState
  onChange: (next: RideFilterState) => void
}

const DAY_FORMAT = "YYYY-MM-DD"

/** Date range, bus or metro, and a text box for the route or stop name (UNI-80 Q8). */
export function RideHistoryFilters({ value, onChange }: RideHistoryFiltersProps) {
  const { t } = useTranslation()
  const range: [Dayjs | null, Dayjs | null] = [
    value.fromDay ? dayjs(value.fromDay, DAY_FORMAT) : null,
    value.toDay ? dayjs(value.toDay, DAY_FORMAT) : null,
  ]

  return (
    <div className="flex flex-col gap-3 px-4 py-3 sm:px-5" style={{ borderBottom: "1px solid var(--color-border)" }}>
      <Input
        allowClear
        prefix={<SearchOutlined className="text-text-muted" aria-hidden />}
        value={value.text}
        onChange={(event) => onChange({ ...value, text: event.target.value })}
        placeholder={t("ride.filterSearchPlaceholder", { fallback: "Tìm tuyến hoặc điểm lên, điểm xuống" })}
        aria-label={t("ride.filterSearchPlaceholder", { fallback: "Tìm tuyến hoặc điểm lên, điểm xuống" })}
        maxLength={100}
      />
      <div className="flex flex-wrap items-center gap-2">
        <Segmented<RideFilterState["mode"]>
          value={value.mode}
          onChange={(mode) => onChange({ ...value, mode })}
          options={[
            { value: "ALL", label: t("ride.filterModeAll", { fallback: "Tất cả" }) },
            { value: "BUS", label: t("ride.filterModeBus", { fallback: "Xe buýt" }) },
            { value: "METRO", label: t("ride.filterModeMetro", { fallback: "Metro" }) },
          ]}
        />
        <DatePicker.RangePicker
          value={range}
          format="DD/MM/YYYY"
          allowEmpty={[true, true]}
          onChange={(next) =>
            onChange({
              ...value,
              fromDay: next?.[0] ? next[0].format(DAY_FORMAT) : null,
              toDay: next?.[1] ? next[1].format(DAY_FORMAT) : null,
            })
          }
          placeholder={[t("ride.filterFrom", { fallback: "Từ ngày" }), t("ride.filterTo", { fallback: "Đến ngày" })]}
        />
        {hasRideFilter(value) ? (
          <Button type="link" onClick={() => onChange(EMPTY_RIDE_FILTER)}>
            {t("ride.filterClear", { fallback: "Xóa bộ lọc" })}
          </Button>
        ) : null}
      </div>
    </div>
  )
}
