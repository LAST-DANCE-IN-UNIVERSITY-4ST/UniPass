"use client"

import { CloseCircleFilled, RightOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { PointValue } from "../types"

type DirectionsPointFieldProps = {
  /** A is the start, B is the end; the badge matches the pin on the map. */
  letter: "A" | "B"
  placeholder: string
  /** The label of the chosen point, or null when none is chosen. */
  label: string | null
  value: PointValue | null
  onOpen: () => void
  onClear: () => void
}

/** The A or B row of the search card: a button that opens the point dialog, showing the chosen point, with a clear button. */
export function DirectionsPointField({ letter, placeholder, label, value, onOpen, onClear }: DirectionsPointFieldProps) {
  const { t } = useTranslation()
  const badgeColor = letter === "A" ? "bg-primary" : "bg-warning"
  const note = value?.kind === "coords" ? value.note : undefined

  return (
    <div className="flex min-w-0 flex-col gap-1">
      <div className="flex min-w-0 items-center gap-2">
        <span aria-hidden className={`flex h-7 w-7 shrink-0 items-center justify-center rounded-full text-xs font-bold text-text-inverse shadow-sm ${badgeColor}`}>
          {letter}
        </span>
        <button
          type="button"
          onClick={onOpen}
          title={label ?? undefined}
          className="flex min-h-11 min-w-0 flex-1 cursor-pointer touch-manipulation items-center justify-between gap-2 overflow-hidden rounded-lg border border-border bg-surface px-3 py-1.5 text-left text-base"
        >
          <span className={`line-clamp-2 min-w-0 flex-1 break-words ${label ? "font-medium text-text" : "text-text-muted"}`}>{label ?? placeholder}</span>
          <RightOutlined aria-hidden className="text-xs text-text-muted" />
        </button>
        {label ? (
          <button
            type="button"
            onClick={onClear}
            aria-label={t("journey.clear", { fallback: "Bỏ chọn" })}
            className="flex h-10 w-10 shrink-0 cursor-pointer touch-manipulation items-center justify-center rounded-full border-0 bg-transparent text-lg text-text-muted"
          >
            <CloseCircleFilled />
          </button>
        ) : null}
      </div>
      {note ? (
        <p role="note" className="m-0 pl-8 text-xs text-warning">
          {note === "outsideHanoi"
            ? t("journey.locationOutside", {
                fallback: "Vị trí này có vẻ ở ngoài Hà Nội nên có thể không có trạm gần. Hãy kiểm tra trên bản đồ hoặc chọn điểm khác.",
              })
            : t("journey.locationApproximate", {
                fallback: "Vị trí chỉ gần đúng (sai số lớn). Hãy kiểm tra ghim A trên bản đồ, hoặc chọn lại trên bản đồ.",
              })}
        </p>
      ) : null}
    </div>
  )
}
