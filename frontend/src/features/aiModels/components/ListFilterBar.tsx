"use client"

import type { ReactNode } from "react"
import { SearchOutlined } from "@ant-design/icons"
import { Button, DatePicker, Input } from "antd"
import dayjs, { type Dayjs } from "dayjs"
import { useTranslation } from "../../../lib/i18n/i18nContext"

const DAY_FORMAT = "YYYY-MM-DD"

type ListFilterBarProps = {
  text: string
  onText: (text: string) => void
  searchPlaceholder: string
  /** The select boxes of this list, between the search box and the day range. */
  children?: ReactNode
  /** The day range as yyyy-mm-dd, empty when not set. */
  from: string
  to: string
  onRange: (from: string, to: string) => void
  rangeLabel: string
  shown: number
  total: number
  filtered: boolean
  onClear: () => void
}

/** The filter row above a list: a search box, the select boxes, one day range, how many rows show and a clear link. UNI-91 SPECS Q81. */
export function ListFilterBar({ text, onText, searchPlaceholder, children, from, to, onRange, rangeLabel, shown, total, filtered, onClear }: ListFilterBarProps) {
  const { t } = useTranslation()
  const range: [Dayjs | null, Dayjs | null] = [from ? dayjs(from, DAY_FORMAT) : null, to ? dayjs(to, DAY_FORMAT) : null]

  return (
    <div className="mb-4 flex flex-wrap items-center gap-2 rounded-lg bg-surface-muted p-3">
      <Input
        allowClear
        prefix={<SearchOutlined className="text-text-muted" aria-hidden />}
        value={text}
        onChange={(event) => onText(event.target.value)}
        placeholder={searchPlaceholder}
        aria-label={searchPlaceholder}
        maxLength={100}
        className="w-full sm:w-64"
      />
      {children}
      <DatePicker.RangePicker
        value={range}
        format="DD/MM/YYYY"
        allowEmpty={[true, true]}
        onChange={(next) => onRange(next?.[0] ? next[0].format(DAY_FORMAT) : "", next?.[1] ? next[1].format(DAY_FORMAT) : "")}
        placeholder={[t("aiModels.fromDate", { fallback: "Từ ngày" }), t("aiModels.toDate", { fallback: "Đến ngày" })]}
        aria-label={rangeLabel}
      />
      <div className="ml-auto flex items-center gap-3">
        <span className="text-sm text-text-muted">{t("aiModels.filterCount", { fallback: "{{shown}} / {{total}}", shown, total })}</span>
        {filtered ? (
          <Button type="link" className="p-0" onClick={onClear}>
            {t("aiModels.filterClear", { fallback: "Xóa bộ lọc" })}
          </Button>
        ) : null}
      </div>
    </div>
  )
}
