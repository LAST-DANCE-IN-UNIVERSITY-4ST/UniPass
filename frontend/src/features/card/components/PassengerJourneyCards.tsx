"use client"

import { useEffect, useRef, useState } from "react"
import Link from "next/link"
import { CheckCircleFilled, ClockCircleOutlined, DownloadOutlined, QrcodeOutlined } from "@ant-design/icons"
import { App, Button, Tag } from "antd"
import { useTranslation, type Translate } from "../../../lib/i18n/i18nContext"
import type { RideHistory } from "../../../types/ride"
import { downloadReceiptPng } from "../lib/downloadReceiptPng"

function formatVnd(amount: number): string {
  return `${amount.toLocaleString("vi-VN")} ₫`
}

function localeTag(locale: string): string {
  return locale === "en" ? "en-GB" : "vi-VN"
}

function formatClock(iso: string | null, locale: string): string {
  if (!iso) return "—"
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return "—"
  return date.toLocaleTimeString(localeTag(locale), { hour: "2-digit", minute: "2-digit", hour12: false })
}

function formatDate(iso: string, locale: string): string {
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return "—"
  return date.toLocaleDateString(localeTag(locale), { day: "2-digit", month: "2-digit", year: "numeric" })
}

function routeDisplay(ride: RideHistory, t: Translate): string {
  const code = ride.routeCode?.trim()
  const name = ride.routeName?.trim()
  if (code && name) return `${code} · ${name}`
  if (name) return name
  if (code) return code
  return t("card.tapInRouteUnknown", { fallback: "Không rõ tuyến" })
}

function modeDisplay(mode: RideHistory["mode"], t: Translate): string {
  if (mode === "METRO") return t("gate.diagramModeMetro", { fallback: "Metro" })
  if (mode === "BRT") return t("card.tapInModeBrt", { fallback: "BRT" })
  return t("gate.diagramModeBus", { fallback: "Buýt" })
}

function distanceDisplay(distanceM: number | null, locale: string): string | null {
  if (distanceM == null || distanceM <= 0) return null
  const km = (distanceM / 1000).toLocaleString(localeTag(locale), { maximumFractionDigits: 2 })
  return `${km} km`
}

// Receipt number shown to the rider: UP-<yyyymmdd of boarding>-<ride id, 6 digits>. Display only; the ride id is the real key.
function receiptNumber(ride: RideHistory): string {
  const date = new Date(ride.boardedAt)
  const day = Number.isNaN(date.getTime())
    ? "00000000"
    : `${date.getFullYear()}${String(date.getMonth() + 1).padStart(2, "0")}${String(date.getDate()).padStart(2, "0")}`
  return `UP-${day}-${String(ride.rideId).padStart(6, "0")}`
}

/**
 * Shown on the virtual card while a ride is OPEN: route, boarding stop, boarding time, and coverage state.
 * Pass riders see "Vé hợp lệ · Không trừ ví"; wallet riders see the awaiting-settlement note.
 */
function useElapsedClock(boardedAt: string): string {
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    const timer = window.setInterval(() => setNow(Date.now()), 1000)
    return () => window.clearInterval(timer)
  }, [])
  const start = Date.parse(boardedAt)
  if (Number.isNaN(start)) return "—"
  const total = Math.max(0, Math.floor((now - start) / 1000))
  const hours = Math.floor(total / 3600)
  const minutes = Math.floor((total % 3600) / 60)
  const seconds = total % 60
  const clock = `${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}`
  return hours > 0 ? `${hours}:${clock}` : clock
}

export function ActiveJourneyCard({ ride, onOpenDetail }: { ride: RideHistory; onOpenDetail: () => void }) {
  const { t, locale } = useTranslation()
  const isPass = ride.coverageType === "TIME_PASS"
  const isFree = ride.coverageType === "FREE_ENTITLEMENT"
  const elapsed = useElapsedClock(ride.boardedAt)

  return (
    <button
      type="button"
      onClick={onOpenDetail}
      aria-live="polite"
      className="w-full max-w-md cursor-pointer rounded-xl border border-primary-border bg-primary-soft px-4 py-3 text-left"
    >
      <div className="flex flex-wrap items-center justify-between gap-2">
        <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-primary">
          <span className="h-2 w-2 animate-pulse rounded-full bg-primary" aria-hidden />
          {t("card.onJourneyStatus", { fallback: "Đang di chuyển" })}
        </span>
        <Tag color="processing" className="m-0">
          {modeDisplay(ride.mode, t)}
        </Tag>
      </div>

      <p className="m-0 mt-1.5 text-sm font-bold text-text">{routeDisplay(ride, t)}</p>

      <div className="mt-2 grid grid-cols-1 gap-1.5 text-xs text-text sm:grid-cols-2">
        {ride.originStopName ? (
          <p className="m-0">
            <span className="text-text-muted">{t("card.tapInStop", { fallback: "Trạm lên" })}: </span>
            <span className="font-semibold">{ride.originStopName}</span>
          </p>
        ) : null}
        <p className="m-0 inline-flex items-center gap-1">
          <ClockCircleOutlined className="text-text-muted" aria-hidden />
          <span className="text-text-muted">{t("card.onJourneyBoardedAt", { fallback: "Giờ lên" })}: </span>
          <span className="font-semibold tabular-nums">{formatClock(ride.boardedAt, locale)}</span>
        </p>
        <p className="m-0 sm:col-span-2">
          <span className="text-text-muted">{t("card.onJourneyElapsed", { fallback: "Đã đi" })}: </span>
          <span className="font-semibold tabular-nums text-primary">{elapsed}</span>
        </p>
      </div>

      <div className="mt-2 flex flex-wrap items-center justify-between gap-2 border-t border-primary-border pt-2 text-xs">
        <span className="font-medium text-primary">
          {isPass
            ? t("card.onJourneyPassValid", { fallback: "Vé hợp lệ · Không trừ ví" })
            : isFree
              ? t("card.onJourneyFree", { fallback: "Miễn cước" })
              : ride.mode === "METRO"
                ? t("card.onJourneyMetroAwaitingExit", { fallback: "Chưa trừ ví · Sẽ tính cước khi quẹt ra ga" })
                : t("card.onJourneyAwaitingSettle", { fallback: "Đang chờ quyết toán khi xuống xe" })}
        </span>
        {!isPass && !isFree && ride.heldAmountVnd != null ? (
          <span className="font-semibold tabular-nums text-text">
            {t("card.onJourneyHeld", { amount: formatVnd(ride.heldAmountVnd), fallback: "Tạm giữ {{amount}}" })}
          </span>
        ) : null}
        <span className="font-semibold text-primary">{t("card.onJourneyOpenDetail", { fallback: "Xem chi tiết và bản đồ" })}</span>
      </div>
    </button>
  )
}

/**
 * The bill shown right after tap-out (COMPLETED or EXIT_INFERRED), as a dialog over the QR screen: receipt number,
 * the fare, the trip, then three actions: save as an image, back to the QR, open the ride history. It never
 * navigates by itself, and the fare shown is the fare the server wrote on the ride, never recomputed here.
 */
export function TapOutReceiptModal({ ride, onClose }: { ride: RideHistory | null; onClose: () => void }) {
  const { t, locale } = useTranslation()
  const { message } = App.useApp()
  const [saving, setSaving] = useState(false)
  const panelRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!ride) return
    const panel = panelRef.current
    if (panel && typeof panel.focus === "function") panel.focus()
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape") onClose()
    }
    document.addEventListener("keydown", onKey)
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = "hidden"
    return () => {
      document.removeEventListener("keydown", onKey)
      document.body.style.overflow = previousOverflow
    }
  }, [ride, onClose])

  if (!ride) return null

  const isPass = ride.coverageType === "TIME_PASS"
  const isFree = ride.coverageType === "FREE_ENTITLEMENT"
  const missedTapOut = ride.status === "EXIT_INFERRED"
  const fareText = isPass || isFree ? formatVnd(0) : formatVnd(ride.fareAmountVnd ?? 0)
  const statusText = missedTapOut
    ? t("card.tapOutNoTapOut", { fallback: "Không quẹt xuống · Tính đến cuối tuyến" })
    : isPass
      ? t("card.tapOutCoveredByPass", { fallback: "Thuộc vé kỳ hạn · Không trừ ví" })
      : isFree
        ? t("card.tapOutCoveredFree", { fallback: "Chuyến miễn cước" })
        : t("card.tapOutPaid", { fallback: "Đã quyết toán" })
  const number = receiptNumber(ride)
  const distance = distanceDisplay(ride.distanceM, locale)

  const rows: { label: string; value: string }[] = [
    { label: t("card.receiptNumber", { fallback: "Số biên lai" }), value: number },
    { label: t("card.receiptDate", { fallback: "Ngày" }), value: formatDate(ride.boardedAt, locale) },
    { label: t("card.tapInRoute", { fallback: "Tuyến" }), value: routeDisplay(ride, t) },
    { label: t("card.tapInMode", { fallback: "Phương tiện" }), value: modeDisplay(ride.mode, t) },
  ]
  if (ride.originStopName) rows.push({ label: t("card.tapInStop", { fallback: "Trạm lên" }), value: ride.originStopName })
  if (ride.destinationStopName) {
    rows.push({ label: t("card.tapOutAlightStop", { fallback: "Điểm xuống" }), value: ride.destinationStopName })
  }
  rows.push({
    label: t("card.tapOutTime", { fallback: "Thời gian" }),
    value: `${formatClock(ride.boardedAt, locale)} – ${formatClock(ride.alightedAt, locale)}`,
  })
  if (distance) rows.push({ label: t("card.tapOutDistance", { fallback: "Quãng đường" }), value: distance })
  rows.push({
    label: t("card.tapOutCoverage", { fallback: "Phương thức" }),
    value: t(`ride.coverageType.${ride.coverageType}`, { fallback: ride.coverageType }),
  })

  const onSave = async () => {
    setSaving(true)
    try {
      await downloadReceiptPng({
        brand: "UniPass",
        title: t("card.receiptTitle", { fallback: "Biên lai chuyến đi" }),
        subtitle: t("card.tapOutSubtitle", { fallback: "Giao dịch đã được ghi nhận thành công" }),
        amountLabel: t("card.tapOutTotalFare", { fallback: "Tổng tiền vé" }),
        amountText: fareText,
        statusText,
        rows,
        footer: t("card.receiptFooter", { fallback: "Cảm ơn bạn đã đi cùng UniPass" }),
        fileName: `${number}.png`,
      })
    } catch {
      void message.error(t("card.receiptSaveError", { fallback: "Không lưu được biên lai. Hãy thử lại." }))
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="fixed inset-0 z-[1000] flex items-center justify-center bg-black/45 p-4" onMouseDown={onClose}>
      <div
        ref={panelRef}
        role="dialog"
        aria-modal="true"
        aria-label={t("card.receiptTitle", { fallback: "Biên lai chuyến đi" })}
        tabIndex={-1}
        className="max-h-[min(90dvh,40rem)] w-full max-w-[440px] overflow-y-auto rounded-2xl bg-surface p-4 shadow-card outline-none"
        onMouseDown={(event) => event.stopPropagation()}
      >
        <div className="flex flex-col gap-3 pt-2" role="status" aria-live="polite">
        <div className="flex flex-col items-center text-center">
          <span className="text-xs font-bold uppercase tracking-widest text-primary">UniPass</span>
          <CheckCircleFilled className="mt-2 text-4xl text-success" aria-hidden />
          <h3 className="m-0 mt-1.5 text-lg font-bold text-text">
            {t("card.tapOutTitle", { fallback: "Hành trình hoàn tất!" })}
          </h3>
          <p className="m-0 mt-0.5 text-xs text-text-muted">
            {t("card.tapOutSubtitle", { fallback: "Giao dịch đã được ghi nhận thành công" })}
          </p>
        </div>

        <div className="flex flex-col items-center rounded-xl border border-border bg-surface-muted px-4 py-3 text-center">
          <span className="text-xs text-text-muted">{t("card.tapOutTotalFare", { fallback: "Tổng tiền vé" })}</span>
          <p className="m-0 mt-0.5 text-3xl font-bold tabular-nums text-success">{fareText}</p>
          <Tag color={missedTapOut ? "warning" : "success"} className="m-0 mt-1.5">
            {statusText}
          </Tag>
        </div>

        <dl className="m-0 space-y-2 border-y border-dashed border-border py-3 text-sm">
          {rows.map((row) => (
            <div key={row.label} className="flex items-baseline justify-between gap-3">
              <dt className="shrink-0 text-xs text-text-muted">{row.label}</dt>
              <dd className="m-0 min-w-0 break-words text-right font-semibold text-text">{row.value}</dd>
            </div>
          ))}
        </dl>

        <p className="m-0 text-center text-xs text-text-muted">
          {t("card.receiptFooter", { fallback: "Cảm ơn bạn đã đi cùng UniPass" })}
        </p>

        <div className="flex flex-col gap-2">
          <Button type="primary" icon={<DownloadOutlined />} loading={saving} onClick={() => void onSave()} block>
            {t("card.receiptDownload", { fallback: "Tải biên lai" })}
          </Button>
          <div className="grid grid-cols-2 gap-2">
            <Button icon={<QrcodeOutlined />} onClick={onClose} block>
              {t("card.tapOutBackToQr", { fallback: "Về mã QR" })}
            </Button>
            <Link href="/trips?tab=history" className="block">
              <Button block>{t("card.tapOutViewHistory", { fallback: "Xem lịch sử hành trình" })}</Button>
            </Link>
          </div>
        </div>
        </div>
      </div>
    </div>
  )
}
