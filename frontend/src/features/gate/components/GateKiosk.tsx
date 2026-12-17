"use client"

import { useCallback, useEffect, useMemo, useState } from "react"
import { Alert, Button, Drawer, Input, Segmented, Select } from "antd"
import {
  EnvironmentOutlined,
  LoginOutlined,
  LogoutOutlined,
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
import type { VehicleShiftDto } from "../../../types/vehicleShift"
import { playBeep } from "../lib/beep"
import { catalogOptionLabel } from "../lib/direction"
import { doorDeviceId, isVehicleRoute, vehiclesOfRoute } from "../lib/busReader"
import { pickDeviceForStop } from "../lib/routeStopFilter"
import { routesForStaffOrg } from "../lib/routesForStaffOrg"
import { describeTapError, describeTapOutcome, resolveAfcToastMs, type TapOutcomeView } from "../lib/tapOutcome"
import { AfcTapToast } from "./AfcTapToast"
import { BusShiftPanel } from "./BusShiftPanel"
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

function pad2(value: number): string {
  return String(value).padStart(2, "0")
}

/** Live AFC clock: dd/MM/yyyy and HH:mm:ss, ticking every second so staff can check tap time and clock drift. */
function Clock() {
  const [now, setNow] = useState(() => new Date())
  useEffect(() => {
    const timer = window.setInterval(() => setNow(new Date()), 1000)
    return () => window.clearInterval(timer)
  }, [])
  const date = `${pad2(now.getDate())}/${pad2(now.getMonth() + 1)}/${now.getFullYear()}`
  const time = `${pad2(now.getHours())}:${pad2(now.getMinutes())}:${pad2(now.getSeconds())}`
  return (
    <time
      dateTime={now.toISOString()}
      aria-label={`${date} ${time}`}
      className="flex flex-col items-end leading-none text-text-inverse"
    >
      <span className="text-xs font-semibold opacity-90">{date}</span>
      <span className="mt-1 tabular-nums text-lg font-bold sm:text-xl">{time}</span>
    </time>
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
  // A city bus carries its readers on the vehicle: the driver's shift gives the route and the trip, the GPS fix gives the stop (UNI-90).
  const [shift, setShift] = useState<VehicleShiftDto | null>(null)
  const [gpsStopId, setGpsStopId] = useState<number | null>(null)

  const routes = useMemo(
    () =>
      routesForStaffOrg(allRoutes, {
        organizationType: staffUser?.organizationType,
        organizationCode: staffUser?.organizationCode,
        email: staffUser?.email,
      }),
    [allRoutes, staffUser?.organizationType, staffUser?.organizationCode, staffUser?.email],
  )

  const route = routes.find((item) => item.routeId === routeId)
  const busMode = route !== undefined && isVehicleRoute(route)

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
    void fetchRouteStopSequence(routeId, busMode ? shift?.directionCode : undefined)
      .then((sequence) => {
        if (!cancelled) setRouteStops(sequence.stops)
      })
      .catch(() => {
        if (!cancelled) setRouteStops([])
      })
    return () => {
      cancelled = true
    }
  }, [routeId, busMode, shift?.directionCode])

  // The bus starts at the first stop of its direction; the driver moves the simulated GPS fix with the list in the setup drawer.
  useEffect(() => {
    if (busMode && shift && gpsStopId == null && routeStops.length > 0) setGpsStopId(routeStops[0].stopId)
  }, [busMode, shift, gpsStopId, routeStops])

  const vehicles = useMemo(() => (route && busMode ? vehiclesOfRoute(devices, route.routeCode) : []), [route, busMode, devices])
  const vehicle = vehicles.find((item) => item.vehicleId === shift?.vehicleId)
  const stop = routeStops.find((item) => item.stopId === (busMode ? gpsStopId : stopId))
  const doorId = doorDeviceId(vehicle, direction)
  const device = busMode
    ? devices.find((item) => item.deviceId === doorId)
    : stopId != null
      ? pickDeviceForStop(devices, stopId)
      : undefined
  const ready = route !== undefined && stop !== undefined && device !== undefined && (!busMode || shift !== null)

  const labels: GateTapContextLabels | null = useMemo(() => {
    if (!route || !stop || !device) return null
    return {
      routeLabel: catalogOptionLabel(route.routeCode, route.routeName),
      stopLabel: catalogOptionLabel(stop.stopCode, stop.stopName),
      deviceLabel: busMode
        ? `${device.vehiclePlate ?? device.deviceSerial} · ${
            device.doorRole === "ALIGHTING"
              ? t("gate.shift.doorAlighting", { fallback: "cửa xuống" })
              : t("gate.shift.doorBoarding", { fallback: "cửa lên" })
          }`
        : `${device.deviceSerial} (${device.deviceType})`,
      mode: route.modeId === 2 ? "METRO" : "BUS",
    }
  }, [route, stop, device, busMode, t])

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

  const changeShift = (next: VehicleShiftDto | null) => {
    setShift(next)
    setGpsStopId(null)
    if (next && routeId != null) save({ routeId, stopId: 0 })
  }
  const changeRoute = (next: number) => {
    setRouteId(next)
    setShift(null)
    setGpsStopId(null)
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

      <header className="overflow-hidden rounded-2xl shadow-popover">
        <div className="flex flex-wrap items-center justify-between gap-3 px-4 py-4 text-text-inverse sm:px-6 sm:py-5" style={{ background: "var(--gradient-hero)" }}>
          <div className="flex min-w-0 items-center gap-3 sm:gap-4">
            <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl bg-surface/15 text-2xl sm:h-14 sm:w-14 sm:text-3xl">
              <EnvironmentOutlined aria-hidden />
            </span>
            <div className="min-w-0">
              <p className="m-0 truncate text-xs font-semibold uppercase tracking-wider opacity-85">
                {labels
                  ? `${isMetro ? t("gate.diagramModeMetro", { fallback: "Metro" }) : t("gate.diagramModeBus", { fallback: "Buýt" })} · ${labels.routeLabel}`
                  : t("gate.kiosk.pickPlace", { fallback: "Chọn tuyến và điểm đặt máy" })}
              </p>
              <p className="m-0 truncate text-xl font-extrabold leading-tight sm:text-3xl">
                {labels ? labels.stopLabel : t("gate.kiosk.notConfigured", { fallback: "Chưa cấu hình máy quét" })}
              </p>
              {shift ? (
                <p className="m-0 mt-0.5 truncate text-sm font-semibold opacity-90">
                  {`${shift.plateNo} · ${t("gate.shift.departTime", { fallback: "Giờ xuất bến" })} ${shift.departTime}`}
                </p>
              ) : null}
            </div>
          </div>
          <div className="flex items-center gap-2 sm:gap-3">
            <Clock />
            <Button
              shape="circle"
              icon={<NodeIndexOutlined aria-hidden />}
              disabled={routeId == null}
              onClick={() => setDiagramOpen(true)}
              aria-label={t("gate.diagramButton", { fallback: "Xem sơ đồ trạm dừng" })}
              title={t("gate.diagramButton", { fallback: "Xem sơ đồ trạm dừng" })}
            />
            <Button
              shape="circle"
              icon={<SettingOutlined aria-hidden />}
              onClick={() => setSetupOpen(true)}
              aria-label={t("gate.kiosk.setup", { fallback: "Cấu hình" })}
              title={t("gate.kiosk.setup", { fallback: "Cấu hình" })}
            />
          </div>
        </div>
        <div className="bg-surface p-2.5 sm:p-3">
          <Segmented<GateDirection>
            block
            size="large"
            value={direction}
            onChange={setDirection}
            aria-label={t("gate.direction", { fallback: "Chiều" })}
            options={[
              {
                value: "BOARD",
                label: (
                  <span className="inline-flex items-center gap-2 py-1 font-bold">
                    <LoginOutlined aria-hidden />
                    {isMetro ? t("gate.kiosk.enterStation", { fallback: "Vào ga" }) : t("gate.kiosk.boardBus", { fallback: "Lên xe" })}
                  </span>
                ),
              },
              {
                value: "ALIGHT",
                label: (
                  <span className="inline-flex items-center gap-2 py-1 font-bold">
                    <LogoutOutlined aria-hidden />
                    {isMetro ? t("gate.kiosk.exitStation", { fallback: "Ra ga" }) : t("gate.kiosk.alightBus", { fallback: "Xuống xe" })}
                  </span>
                ),
              },
            ]}
          />
        </div>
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
        <div className="flex items-center gap-3 rounded-2xl border border-primary-border bg-primary-soft px-4 py-3.5">
          <QrcodeOutlined className="text-3xl text-primary" aria-hidden />
          <p className="m-0 text-base font-bold text-text sm:text-lg">
            {ready
              ? t("gate.kiosk.ready", { fallback: "Sẵn sàng · Đưa mã QR vào" })
              : t("gate.kiosk.needSetup", { fallback: "Bấm biểu tượng bánh răng để chọn tuyến và điểm đặt máy." })}
          </p>
        </div>
      ) : null}

      <GateTapPanel
        embedded
        context={
          ready && route && stop && device
            ? {
                ...(busMode
                  ? { lat: stop.latitude, lng: stop.longitude }
                  : { routeId: route.routeId, stopId: stop.stopId }),
                direction,
                deviceId: device.deviceId,
                routeDirection: !isMetro && !busMode && busRouteDirection !== "AUTO" ? busRouteDirection : undefined,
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
          {route && busMode ? (
            <>
              <BusShiftPanel route={route} devices={devices} shift={shift} onShiftChange={changeShift} />
              {shift ? (
                <label className="flex flex-col gap-1 text-sm text-text">
                  {t("gate.shift.gps", { fallback: "Vị trí xe (mô phỏng GPS)" })}
                  <Select
                    showSearch={{ optionFilterProp: "label" }}
                    value={gpsStopId ?? undefined}
                    options={routeStops.map((item) => ({ value: item.stopId, label: catalogOptionLabel(item.stopCode, item.stopName) }))}
                    onChange={setGpsStopId}
                  />
                </label>
              ) : null}
            </>
          ) : (
            <>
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
            {!isMetro && ready && firstStopName && lastStopName ? (
              <label className="flex flex-col gap-1 text-sm text-text">
                {t("gate.kiosk.travelDirection", { fallback: "Chiều di chuyển" })}
                <Segmented<"AUTO" | "OUT" | "IN">
                  block
                  size="small"
                  value={busRouteDirection}
                  onChange={setBusRouteDirection}
                  options={[
                    { value: "AUTO", label: t("gate.kiosk.busDirAuto", { fallback: "Hai chiều tự động" }) },
                    { value: "OUT", label: t("gate.kiosk.busDirOut", { fallback: "Chiều đi" }) },
                    { value: "IN", label: t("gate.kiosk.busDirIn", { fallback: "Chiều về" }) },
                  ]}
                />
                <span className="text-xs text-text-muted">{`${firstStopName} ⇄ ${lastStopName}`}</span>
              </label>
            ) : null}
            {stopId != null && device === undefined ? (
              <Alert type="warning" showIcon title={t("gate.deviceMissing", { fallback: "Điểm này chưa có thiết bị AFC." })} />
            ) : null}
            </>
          )}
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
