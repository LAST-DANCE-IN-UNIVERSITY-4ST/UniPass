"use client"

import { useCallback, useEffect, useMemo, useState } from "react"
import { Alert, Button, Drawer, Input, Segmented, Select, Tag } from "antd"
import {
  NodeIndexOutlined,
  QrcodeOutlined,
  SettingOutlined,
} from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { useAuthStore } from "../../../stores/authStore"
import { fetchRouteStopSequence, listDevices, listRoutes } from "../../../services/networkCatalogService"
import type { AfcDeviceDto, GateDirection, RouteDto } from "../../../types/network"
import type { RouteStopOnRouteDto } from "../../../types/routeDiagram"
import type { TapResponseDto } from "../../../types/tap"
import { playBeep } from "../lib/beep"
import { catalogOptionLabel } from "../lib/direction"
import { pickDeviceForStop } from "../lib/routeStopFilter"
import { routesForStaffOrg } from "../lib/routesForStaffOrg"
import { describeTapError, describeTapOutcome, resolveAfcToastMs, type TapOutcomeView } from "../lib/tapOutcome"
import { AfcTapToast } from "./AfcTapToast"
import { GateTapPanel, type GateTapContextLabels } from "./GateTapPanel"
import { RouteStopDiagramModal } from "./RouteStopDiagramModal"

const STORAGE_KEY = "unipass.gate.device"

type SavedDevice = { routeId: number; stopId: number }

function loadSaved(): SavedDevice | null {
  try {
    const raw: unknown = JSON.parse(window.localStorage.getItem(STORAGE_KEY) ?? "null")
    const saved = raw as Partial<SavedDevice> | null
    return saved && typeof saved.routeId === "number" && typeof saved.stopId === "number" ? { routeId: saved.routeId, stopId: saved.stopId } : null
  } catch {
    return null
  }
}

function save(device: SavedDevice | null): void {
  try {
    if (device) window.localStorage.setItem(STORAGE_KEY, JSON.stringify(device))
    else window.localStorage.removeItem(STORAGE_KEY)
  } catch {
    // The setting is a convenience; a blocked store only means the gate asks again after a reload.
  }
}

function Clock() {
  const [now, setNow] = useState(() => new Date())
  useEffect(() => {
    const timer = window.setInterval(() => setNow(new Date()), 1000)
    return () => window.clearInterval(timer)
  }, [])
  return (
    <span className="tabular-nums text-sm font-semibold text-text" aria-label="clock">
      {now.toLocaleTimeString("vi-VN", { hour12: false })}
    </span>
  )
}

/**
 * Simulated AFC gate kiosk for staff (/gate):
 * - Clean desktop layout with place, device, entry/exit switch, and QR scanner.
 * - Every scan result (tap-in pass/wallet or tap-out receipt) pops up as a floating AFC toast with green checkmark,
 *   date/time, route, station/stop, ticket type (Vé ngày / Vé tuần / Vé tháng / Vé cự ly / Vé lượt), and server fare/hold,
 *   then auto-dismisses after `NEXT_PUBLIC_AFC_TOAST_SECONDS` (5–10s).
 */
export function GateKiosk() {
  const { t, locale } = useTranslation()
  const staffUser = useAuthStore((s) => s.user)
  const toastDurationMs = useMemo(
    () => resolveAfcToastMs(process.env.NEXT_PUBLIC_AFC_TOAST_SECONDS),
    [],
  )
  const [allRoutes, setAllRoutes] = useState<RouteDto[]>([])
  const [devices, setDevices] = useState<AfcDeviceDto[]>([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [routeId, setRouteId] = useState<number | null>(null)
  const [stopId, setStopId] = useState<number | null>(null)
  const [routeStops, setRouteStops] = useState<RouteStopOnRouteDto[]>([])
  const [direction, setDirection] = useState<GateDirection>("BOARD")
  const [busRouteDirection, setBusRouteDirection] = useState<"AUTO" | "OUT" | "IN">("AUTO")
  const [setupOpen, setSetupOpen] = useState(false)
  const [diagramOpen, setDiagramOpen] = useState(false)
  const [shown, setShown] = useState<{ view: TapOutcomeView; seq: number } | null>(null)

  const routes = useMemo(
    () =>
      routesForStaffOrg(allRoutes, {
        organizationType: staffUser?.organizationType,
        organizationCode: staffUser?.organizationCode,
        email: staffUser?.email,
      }),
    [allRoutes, staffUser?.organizationType, staffUser?.organizationCode, staffUser?.email],
  )

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      try {
        const [r, d] = await Promise.all([listRoutes(), listDevices()])
        if (cancelled) return
        setAllRoutes(r)
        setDevices(d)
      } catch (err) {
        if (!cancelled) {
          setLoadError(err instanceof ApiError && err.message ? err.message : "")
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [])

  const [restored, setRestored] = useState(false)
  useEffect(() => {
    if (loading || restored) return
    setRestored(true)
    const saved = loadSaved()
    if (saved && routes.some((route) => route.routeId === saved.routeId)) {
      setRouteId(saved.routeId)
      setStopId(saved.stopId)
    } else {
      setSetupOpen(true)
    }
  }, [loading, restored, routes])

  useEffect(() => {
    if (routeId == null) return
    let cancelled = false
    void fetchRouteStopSequence(routeId)
      .then((sequence) => {
        if (!cancelled) setRouteStops(sequence.stops)
      })
      .catch(() => {
        if (!cancelled) setRouteStops([])
      })
    return () => {
      cancelled = true
    }
  }, [routeId])

  const route = routes.find((item) => item.routeId === routeId)
  const stop = routeStops.find((item) => item.stopId === stopId)
  const device = stopId != null ? pickDeviceForStop(devices, stopId) : undefined
  const ready = route !== undefined && stop !== undefined && device !== undefined

  const labels: GateTapContextLabels | null = useMemo(() => {
    if (!route || !stop || !device) return null
    return {
      routeLabel: catalogOptionLabel(route.routeCode, route.routeName),
      stopLabel: catalogOptionLabel(stop.stopCode, stop.stopName),
      deviceLabel: `${device.deviceSerial} (${device.deviceType})`,
      mode: route.modeId === 2 ? "METRO" : "BUS",
    }
  }, [route, stop, device])

  const show = useCallback((view: TapOutcomeView) => {
    playBeep(view.tone)
    setShown((previous) => ({ view, seq: (previous?.seq ?? 0) + 1 }))
  }, [])

  useEffect(() => {
    if (!shown) return
    const timer = window.setTimeout(() => setShown(null), toastDurationMs)
    return () => window.clearTimeout(timer)
  }, [shown, toastDurationMs])

  const onFeedback = useCallback(
    (result: TapResponseDto, tapDirection: GateDirection, tapLabels: GateTapContextLabels | null) =>
      show(
        describeTapOutcome(t, result, tapDirection, {
          mode: tapLabels?.mode,
          routeLabel: tapLabels?.routeLabel ?? null,
          stopLabel: tapLabels?.stopLabel ?? null,
          deviceLabel: tapLabels?.deviceLabel ?? null,
          locale,
        }),
      ),
    [locale, show, t],
  )
  const onError = useCallback(
    (
      message: string,
      tapDirection: GateDirection,
      tapLabels: GateTapContextLabels | null,
      insufficient: Parameters<typeof describeTapError>[2],
    ) => show(describeTapError(t, message, insufficient, tapDirection, tapLabels?.mode, locale)),
    [locale, show, t],
  )

  const changeRoute = (next: number) => {
    setRouteId(next)
    setStopId(null)
    setRouteStops([])
    setBusRouteDirection("AUTO")
    save(null)
  }
  const changeStop = (next: number) => {
    setStopId(next)
    if (routeId != null) save({ routeId, stopId: next })
  }

  const isMetro = labels?.mode === "METRO"
  const firstStopName = routeStops[0]?.stopName
  const lastStopName = routeStops.length > 1 ? routeStops[routeStops.length - 1]?.stopName : null

  return (
    <div className="mx-auto flex w-full max-w-4xl flex-col gap-3">
      <AfcTapToast
        view={shown?.view ?? null}
        seq={shown?.seq ?? 0}
        durationMs={toastDurationMs}
        onClose={() => setShown(null)}
      />

      <header className="flex flex-col gap-3 rounded-xl border border-border bg-surface p-3.5 shadow-card sm:p-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              {labels ? (
                <Tag color="processing" className="m-0 font-semibold">
                  {isMetro
                    ? t("gate.diagramModeMetro", { fallback: "Metro" })
                    : t("gate.diagramModeBus", { fallback: "Buýt" })}
                </Tag>
              ) : null}
              <p className="m-0 truncate text-base font-bold text-text">
                {labels ? labels.stopLabel : t("gate.kiosk.notConfigured", { fallback: "Chưa cấu hình máy quét" })}
              </p>
            </div>
            <p className="m-0 mt-0.5 truncate text-xs text-text-muted sm:text-sm">
              {labels ? `${labels.routeLabel} · ${labels.deviceLabel}` : t("gate.kiosk.pickPlace", { fallback: "Chọn tuyến và điểm đặt máy" })}
            </p>
          </div>
          <div className="flex items-center gap-2">
            <Clock />
            <Button size="small" icon={<NodeIndexOutlined aria-hidden />} disabled={routeId == null} onClick={() => setDiagramOpen(true)}>
              {t("gate.diagramButton", { fallback: "Xem sơ đồ trạm dừng" })}
            </Button>
            <Button size="small" icon={<SettingOutlined aria-hidden />} onClick={() => setSetupOpen(true)}>
              {t("gate.kiosk.setup", { fallback: "Cấu hình" })}
            </Button>
          </div>
        </div>
        <Segmented<GateDirection>
          block
          size="middle"
          value={direction}
          onChange={setDirection}
          aria-label={t("gate.direction", { fallback: "Chiều" })}
          options={[
            {
              value: "BOARD",
              label: isMetro
                ? t("gate.kiosk.metroGateIn", { fallback: "CỔNG VÀO GA · Quẹt vào" })
                : t("gate.kiosk.gateIn", { fallback: "MÁY VÀO · Quẹt lên" }),
            },
            {
              value: "ALIGHT",
              label: isMetro
                ? t("gate.kiosk.metroGateOut", { fallback: "CỔNG RA GA · Quẹt ra" })
                : t("gate.kiosk.gateOut", { fallback: "MÁY RA · Quẹt xuống" }),
            },
          ]}
        />
        {!isMetro && ready && firstStopName && lastStopName ? (
          <Segmented<"AUTO" | "OUT" | "IN">
            block
            size="small"
            value={busRouteDirection}
            onChange={setBusRouteDirection}
            aria-label={t("gate.kiosk.travelDirection", { fallback: "Chiều di chuyển" })}
            options={[
              {
                value: "AUTO",
                label: t("gate.kiosk.busDirAuto", { fallback: "Hai chiều tự động" }),
              },
              {
                value: "OUT",
                label: `${t("gate.kiosk.busDirOut", { fallback: "Chiều đi" })}: ${firstStopName} → ${lastStopName}`,
              },
              {
                value: "IN",
                label: `${t("gate.kiosk.busDirIn", { fallback: "Chiều về" })}: ${lastStopName} → ${firstStopName}`,
              },
            ]}
          />
        ) : null}
      </header>

      {loadError !== null ? <Alert type="error" showIcon title={t("gate.loadError", { fallback: "Không tải được danh mục mạng. Kiểm tra kết nối máy chủ." })} /> : null}
      {!loading && !loadError && routes.length === 0 ? (
        <Alert
          type="warning"
          showIcon
          title={t("gate.noRoutesForOrg", { fallback: "Tài khoản của bạn không có tuyến phù hợp trên cổng (bus/BRT hoặc metro)." })}
        />
      ) : null}

      {!shown ? (
        <div className="flex items-center justify-between gap-3 rounded-xl border border-info bg-info-soft px-4 py-3">
          <div className="flex items-center gap-3">
            <QrcodeOutlined className="text-2xl text-info" aria-hidden />
            <div className="min-w-0">
              <p className="m-0 text-base font-bold text-text">
                {t("gate.kiosk.ready", { fallback: "Sẵn sàng · Đưa mã QR vào" })}
              </p>
              {!ready ? (
                <p className="m-0 mt-0.5 text-sm font-medium text-text">
                  {t("gate.kiosk.needSetup", { fallback: "Bấm Cấu hình để chọn tuyến và điểm đặt máy." })}
                </p>
              ) : (
                <p className="m-0 mt-0.5 text-sm font-medium text-text">
                  {isMetro
                    ? t("gate.kiosk.readyMetroHint", {
                        fallback: "Phục vụ hai chiều toàn tuyến · Vé lượt tính cước khi ra ga · Vé ngày / tuần / tháng không trừ ví",
                      })
                    : t("gate.kiosk.readyBusHint", {
                        fallback: "Phục vụ hai chiều · Vé cự ly tạm giữ đến cuối tuyến · Vé ngày / tuần / tháng không trừ ví",
                      })}
                </p>
              )}
            </div>
          </div>
          <span className="hidden shrink-0 rounded-full bg-surface px-3 py-1 text-xs font-semibold text-text-muted sm:inline">
            {t("gate.kiosk.toastTimerHint", {
              seconds: Math.round(toastDurationMs / 1_000),
              fallback: "Hiển thị {{seconds}}s",
            })}
          </span>
        </div>
      ) : null}

      <GateTapPanel
        embedded
        context={
          ready && route && stop && device
            ? {
                routeId: route.routeId,
                stopId: stop.stopId,
                direction,
                deviceId: device.deviceId,
                routeDirection: !isMetro && busRouteDirection !== "AUTO" ? busRouteDirection : undefined,
              }
            : null
        }
        contextLabels={labels}
        onTapFeedback={onFeedback}
        onTapError={onError}
      />

      <Drawer
        open={setupOpen}
        onClose={() => setSetupOpen(false)}
        title={t("gate.kiosk.setupTitle", { fallback: "Cấu hình máy quét" })}
        size={400}
      >
        <div className="flex flex-col gap-4">
          <label className="flex flex-col gap-1 text-sm text-text">
            {t("gate.route", { fallback: "Tuyến" })}
            <Select
              showSearch={{ optionFilterProp: "label" }}
              value={routeId ?? undefined}
              placeholder={t("gate.routePlaceholder", { fallback: "Chọn tuyến" })}
              options={routes.map((item) => ({ value: item.routeId, label: catalogOptionLabel(item.routeCode, item.routeName) }))}
              onChange={changeRoute}
            />
          </label>
          <label className="flex flex-col gap-1 text-sm text-text">
            {t("gate.kiosk.place", { fallback: "Điểm đặt máy (ga / điểm dừng)" })}
            <Select
              showSearch={{ optionFilterProp: "label" }}
              disabled={routeId == null}
              value={stopId ?? undefined}
              placeholder={routeId == null ? t("gate.stopNeedRoute", { fallback: "Chọn tuyến trước" }) : t("gate.stopPlaceholder", { fallback: "Chọn điểm" })}
              options={routeStops.map((item) => ({ value: item.stopId, label: catalogOptionLabel(item.stopCode, item.stopName) }))}
              onChange={changeStop}
            />
          </label>
          <label className="flex flex-col gap-1 text-sm text-text">
            {t("gate.device", { fallback: "Thiết bị AFC" })}
            <Input
              readOnly
              value={device ? `${device.deviceSerial} (${device.deviceType})` : ""}
              placeholder={t("gate.deviceAutoPlaceholder", { fallback: "Chọn điểm dừng để gắn thiết bị" })}
            />
          </label>
          {stopId != null && device === undefined ? (
            <Alert type="warning" showIcon title={t("gate.deviceMissing", { fallback: "Điểm này chưa có thiết bị AFC." })} />
          ) : null}
          <Button icon={<NodeIndexOutlined aria-hidden />} onClick={() => setDiagramOpen(true)}>
            {t("gate.diagramButton", { fallback: "Xem sơ đồ trạm dừng" })}
          </Button>
          <Button type="primary" disabled={!ready} onClick={() => setSetupOpen(false)}>
            {t("gate.kiosk.done", { fallback: "Xong" })}
          </Button>
        </div>
      </Drawer>

      <RouteStopDiagramModal open={diagramOpen} onClose={() => setDiagramOpen(false)} initialRouteId={routeId ?? undefined} />
    </div>
  )
}
