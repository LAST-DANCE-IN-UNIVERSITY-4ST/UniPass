"use client"

import { AimOutlined, ClockCircleOutlined, EnvironmentOutlined } from "@ant-design/icons"
import { Button, Input } from "antd"
import { useEffect, useRef, useState } from "react"
import { useTranslation, type Translate } from "../../../lib/i18n/i18nContext"
import { addressSearchEnabled, searchAddresses, type AddressSuggestion } from "../lib/geocode"
import { MIN_QUERY_LENGTH, isInHanoi } from "../lib/geocodeCore"
import { isTouchDevice } from "../lib/device"
import { APPROXIMATE_ACCURACY_M, locate, type LocateFailure } from "../lib/locate"
import type { RecentPoint } from "../lib/recentPoints"
import type { PointValue } from "../types"
import type { PreviewSpot } from "./PointPickerModal"

type PickerAddressTabProps = {
  /** Only the start offers "my location" (UNI-91 Q8). */
  allowLocation: boolean
  recents: readonly RecentPoint[]
  onChoose: (value: PointValue, label: string) => void
  onChooseRecent: (recent: RecentPoint) => void
  onClearRecents: () => void
  /** Shows a spot on the preview map while the pointer or focus is on a result (large screens). */
  onPreview?: (spot: PreviewSpot) => void
  /** Moves to the Bản đồ tab, near the best match, so the passenger can click the exact spot of an address the list lacks. */
  onOpenMap: (start: { near: { latitude: number; longitude: number } | null; hint: string }) => void
}

const SEARCH_DELAY_MS = 400

type LocationProblem = { failure: Exclude<LocateFailure, "cancelled">; detail: string }

/** The message for each reason "my location" failed, with what the passenger can do about it. */
function locationMessage(failure: LocationProblem["failure"], t: Translate): string {
  switch (failure) {
    case "insecure":
      return t("journey.locationInsecure", {
        fallback:
          "Trình duyệt chỉ cho dùng vị trí khi trang mở bằng HTTPS (trên máy tính, localhost cũng được). Trang này đang mở bằng địa chỉ không bảo mật nên vị trí bị chặn. Hãy mở trang bằng địa chỉ https://, hoặc chọn trên bản đồ.",
      })
    case "denied":
      return t("journey.locationDenied", {
        fallback:
          "Trình duyệt đang chặn vị trí của trang này. Bấm biểu tượng ổ khóa cạnh thanh địa chỉ, đặt Vị trí là Cho phép rồi bấm lại; hoặc chọn trên bản đồ.",
      })
    case "unsupported":
      return t("journey.locationUnsupported", { fallback: "Trình duyệt này không hỗ trợ định vị. Hãy chọn trên bản đồ." })
    case "timeout":
      return t("journey.locationTimeout", { fallback: "Chưa xác định được vị trí. Hãy thử lại hoặc chọn trên bản đồ." })
    case "unavailable":
      return t("journey.locationUnavailable", {
        fallback: "Thiết bị chưa xác định được vị trí. Hãy bật dịch vụ định vị của máy rồi thử lại, hoặc chọn trên bản đồ.",
      })
  }
}

/** Tab "Địa chỉ": type an address or place, use my location (start only), or pick one of the points chosen lately. */
export function PickerAddressTab({ allowLocation, recents, onChoose, onChooseRecent, onClearRecents, onOpenMap, onPreview }: PickerAddressTabProps) {
  const { t } = useTranslation()
  const [query, setQuery] = useState("")
  // The answer of the last search, tagged with the text it answered, so a stale answer is never shown for new text.
  const [found, setFound] = useState<{ query: string; items: AddressSuggestion[]; failed: boolean } | null>(null)
  const [locating, setLocating] = useState(false)
  const [locationError, setLocationError] = useState<LocationProblem | null>(null)
  const locateRequest = useRef<AbortController | null>(null)
  const searchOn = addressSearchEnabled()
  const [autoFocus] = useState(() => !isTouchDevice())

  const typedEnough = searchOn && query.trim().length >= MIN_QUERY_LENGTH
  const current = found !== null && found.query === query ? found : null
  const searching = typedEnough && current === null

  // Looks the typed text up after a short pause so each keystroke does not call the geocoder; the last request wins.
  useEffect(() => {
    if (!typedEnough) return
    const controller = new AbortController()
    const timer = window.setTimeout(() => {
      void searchAddresses(query, controller.signal).then((result) => {
        if (!controller.signal.aborted) setFound({ query, items: result.items, failed: result.failed })
      })
    }, SEARCH_DELAY_MS)
    return () => {
      window.clearTimeout(timer)
      controller.abort()
    }
  }, [query, typedEnough])

  // Stops a position search still running when the dialog closes.
  useEffect(() => () => locateRequest.current?.abort(), [])

  // Reads the device position with `locate`. The position is used once and never stored (UNI-91 Q8, Q30, Q31).
  async function findMyLocation() {
    locateRequest.current?.abort()
    const controller = new AbortController()
    locateRequest.current = controller
    setLocationError(null)
    setLocating(true)
    const outcome = await locate({ signal: controller.signal })
    if (controller.signal.aborted) return
    setLocating(false)
    if (!outcome.ok) {
      if (outcome.failure !== "cancelled") {
        console.warn("[journey.locate]", outcome.failure, outcome.detail)
        setLocationError({ failure: outcome.failure, detail: outcome.detail })
      }
      return
    }
    const { latitude, longitude, accuracyM } = outcome.position
    const label = t("journey.myLocation", { fallback: "Vị trí của tôi" })
    onChoose(
      {
        kind: "coords",
        latitude,
        longitude,
        label,
        fromDevice: true,
        note: !isInHanoi(latitude, longitude) ? "outsideHanoi" : accuracyM > APPROXIMATE_ACCURACY_M ? "approximate" : undefined,
      },
      label,
    )
  }

  function cancelLocating() {
    locateRequest.current?.abort()
    setLocating(false)
  }

  // Says why nothing is listed, so a missing result is never a silent "not found".
  function emptyText(): string {
    if (!searchOn) return t("journey.addressOff", { fallback: "Tìm địa chỉ đang tắt, hãy dùng tab Bản đồ hoặc Điểm dừng." })
    if (query.trim().length < MIN_QUERY_LENGTH) return t("journey.typeMore", { fallback: "Gõ ít nhất 3 ký tự để tìm địa chỉ." })
    if (searching) return t("journey.searching", { fallback: "Đang tìm…" })
    if (current?.failed) return t("journey.searchUnavailable", { fallback: "Chưa tìm địa chỉ được lúc này. Hãy chọn trên bản đồ." })
    return t("journey.noResultHint", { fallback: "Không thấy kết quả. Thử gõ tên đường hoặc địa danh, hoặc chọn trên bản đồ." })
  }

  const items = typedEnough && current ? current.items : []

  return (
    <div className="flex flex-col gap-3">
      <Input
        // On a phone the keyboard must not open by itself: it covers the list, and a font below 16 px makes iOS zoom in.
        autoFocus={autoFocus}
        allowClear
        size="middle"
        styles={{ input: { fontSize: 16 } }}
        value={query}
        onChange={(event) => setQuery(event.target.value)}
        placeholder={t("journey.typeAddress", { fallback: "Nhập địa chỉ hoặc địa danh" })}
        prefix={<EnvironmentOutlined className="text-text-muted" />}
      />

      {allowLocation ? (
        <div className="flex flex-col gap-1">
          <Button icon={<AimOutlined />} loading={locating} onClick={() => void findMyLocation()} className="self-start">
            {t("journey.useMyLocation", { fallback: "Vị trí của tôi" })}
          </Button>
          {locating ? (
            <p role="status" className="m-0 flex items-center gap-2 text-xs text-text-muted">
              <span>{t("journey.locating", { fallback: "Đang xác định vị trí của bạn… nếu trình duyệt hỏi, hãy chọn Cho phép." })}</span>
              <button type="button" onClick={cancelLocating} className="cursor-pointer border-0 bg-transparent p-0 text-xs text-primary underline">
                {t("journey.cancelPick", { fallback: "Hủy" })}
              </button>
            </p>
          ) : null}
          {locationError ? (
            <div role="alert" className="flex flex-col gap-0.5 text-xs text-danger">
              <p className="m-0">{locationMessage(locationError.failure, t)}</p>
              <p className="m-0 text-text-muted">{t("journey.locationDetail", { fallback: "Chi tiết: {{detail}}", detail: locationError.detail })}</p>
            </div>
          ) : null}
        </div>
      ) : null}

      {query.trim() !== "" ? (
        items.length > 0 ? (
          <ul className="m-0 flex list-none flex-col divide-y divide-border p-0">
            {items.map((item) => (
              <li key={item.id}>
                <button
                  type="button"
                  onClick={() => onChoose({ kind: "coords", latitude: item.latitude, longitude: item.longitude, label: item.label }, item.label)}
                  onMouseEnter={() => onPreview?.({ latitude: item.latitude, longitude: item.longitude, label: item.label })}
                  onFocus={() => onPreview?.({ latitude: item.latitude, longitude: item.longitude, label: item.label })}
                  className="flex w-full cursor-pointer items-start gap-3 border-0 bg-transparent px-1 py-3.5 text-left text-base text-text"
                >
                  <EnvironmentOutlined aria-hidden className="mt-0.5 text-primary" />
                  <span className="min-w-0 break-words">{item.label}</span>
                </button>
              </li>
            ))}
          </ul>
        ) : (
          <p className="m-0 text-sm text-text-muted">{emptyText()}</p>
        )
      ) : recents.length > 0 ? (
        <section aria-label={t("journey.recentTitle", { fallback: "Điểm đã chọn gần đây" })} className="flex flex-col gap-1">
          <div className="flex items-center justify-between">
            <h3 className="m-0 text-xs font-bold uppercase text-text-muted">{t("journey.recentTitle", { fallback: "Điểm đã chọn gần đây" })}</h3>
            <button type="button" onClick={onClearRecents} className="cursor-pointer border-0 bg-transparent p-0 text-xs text-primary underline">
              {t("journey.recentClear", { fallback: "Xóa" })}
            </button>
          </div>
          <ul className="m-0 flex list-none flex-col divide-y divide-border p-0">
            {recents.map((recent) => (
              <li key={recent.key}>
                <button
                  type="button"
                  onClick={() => onChooseRecent(recent)}
                  onMouseEnter={() => onPreview?.(recent.point.kind === "coords" ? { latitude: recent.point.latitude, longitude: recent.point.longitude, label: recent.label } : null)}
                  className="flex w-full cursor-pointer items-start gap-3 border-0 bg-transparent px-1 py-3.5 text-left text-base text-text"
                >
                  <ClockCircleOutlined aria-hidden className="mt-0.5 text-text-muted" />
                  <span className="min-w-0 break-words">{recent.label}</span>
                </button>
              </li>
            ))}
          </ul>
        </section>
      ) : (
        <p className="m-0 text-sm text-text-muted">{emptyText()}</p>
      )}

      {query.trim() !== "" ? (
        <section className="flex flex-col gap-2 rounded-lg bg-surface-muted p-3">
          <p className="m-0 text-sm text-text">{t("journey.notFoundTitle", { fallback: "Không thấy đúng địa chỉ của bạn?" })}</p>
          <Button
            icon={<EnvironmentOutlined />}
            onClick={() => onOpenMap({ near: items[0] ? { latitude: items[0].latitude, longitude: items[0].longitude } : null, hint: query.trim() })}
            className="self-start"
          >
            {t("journey.pickExactOnMap", { fallback: "Chọn vị trí chính xác trên bản đồ" })}
          </Button>
        </section>
      ) : null}

      {searchOn ? (
        <p className="m-0 text-xs text-text-muted">{t("journey.addressCredit", { fallback: "Tìm địa chỉ: © OpenStreetMap contributors (Photon)." })}</p>
      ) : null}
    </div>
  )
}
