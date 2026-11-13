"use client"

import { useCallback, useEffect, useMemo, useState } from "react"
import { Alert, Button, Drawer, Input, Segmented, Select } from "antd"
import {
  CheckCircleFilled,
  CloseCircleFilled,
  NodeIndexOutlined,
  QrcodeOutlined,
  SettingOutlined,
  WarningFilled,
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
import { describeTapError, describeTapOutcome, type TapOutcomeView } from "../lib/tapOutcome"
import { GateTapPanel, type GateTapContextLabels } from "./GateTapPanel"
import { RouteStopDiagramModal } from "./RouteStopDiagramModal"

const STORAGE_KEY = "unipass.gate.device"
/** How long a result stays on the big screen before the gate says "ready" again. */
const RESULT_MS = 4_000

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

const TONE_SHELL: Record<TapOutcomeView["tone"] | "idle", string> = {
  idle: "border-info bg-info-soft",
  success: "border-success bg-success-soft",
  warning: "border-warning bg-warning-soft",
  denied: "border-danger bg-danger-soft",
}

function Clock() {
  const [now, setNow] = useState(() => new Date())
  useEffect(() => {
    const timer = window.setInterval(() => setNow(new Date()), 1000)
    return () => window.clearInterval(timer)
  }, [])
  return (
    <span className="tabular-nums text-lg font-semibold text-text" aria-label="clock">
      {now.toLocaleTimeString("vi-VN", { hour12: false })}
    </span>
  )
}

/**
 * The simulated AFC gate for staff, as a gate screen (UNI-89 Q18 to Q20): a top bar with the place, the device and a big
 * "entry gate / exit gate" switch the staff sets and nothing changes by itself; a big status block in the middle that says
 * ready, accepted, warning or refused, with the amounts the server sent, and goes back to ready after a few seconds; a beep for
 * each result. The route and the stop are the device setting, kept in this browser. The server decides every fare.
 */
export function GateKiosk() {
  const { t } = useTranslation()
  const staffUser = useAuthStore((s) => s.user)
  const [allRoutes, setAllRoutes] = useState<RouteDto[]>([])
  const [devices, setDevices] = useState<AfcDeviceDto[]>([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null) // set to the server message, or an empty string, when the catalog failed
  const [routeId, setRouteId] = useState<number | null>(null)
  const [stopId, setStopId] = useState<number | null>(null)
  const [routeStops, setRouteStops] = useState<RouteStopOnRouteDto[]>([])
  const [direction, setDirection] = useState<GateDirection>("BOARD")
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

  // The saved device is restored once the routes of this staff member are known; a route they may not use is dropped.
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

  // The result goes back to "ready" after a few seconds, so the next passenger sees a clean screen.
  useEffect(() => {
    if (!shown) return
    const timer = window.setTimeout(() => setShown(null), RESULT_MS)
    return () => window.clearTimeout(timer)
  }, [shown])

  const onFeedback = useCallback(
    (result: TapResponseDto, tapDirection: GateDirection) => show(describeTapOutcome(t, result, tapDirection)),
    [show, t],
  )
  const onError = useCallback(
    (message: string, _direction: GateDirection, _labels: GateTapContextLabels | null, insufficient: Parameters<typeof describeTapError>[2]) =>
      show(describeTapError(t, message, insufficient)),
    [show, t],
  )

  const changeRoute = (next: number) => {
    setRouteId(next)
    setStopId(null)
    setRouteStops([])
    save(null)
  }
  const changeStop = (next: number) => {
    setStopId(next)
    if (routeId != null) save({ routeId, stopId: next })
  }

  const tone = shown?.view.tone ?? "idle"
  const Icon = tone === "success" ? CheckCircleFilled : tone === "denied" ? CloseCircleFilled : tone === "warning" ? WarningFilled : QrcodeOutlined
  const iconColor =
    tone === "success" ? "text-success" : tone === "denied" ? "text-danger" : tone === "warning" ? "text-warning" : "text-info"

  return (
    <div className="mx-auto flex w-full max-w-5xl flex-col gap-4">
      <header className="flex flex-col gap-3 rounded-lg border border-border bg-surface p-3 sm:p-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="min-w-0">
            <p className="m-0 truncate text-lg font-bold text-text">
              {labels ? labels.stopLabel : t("gate.kiosk.notConfigured", { fallback: "Chưa cấu hình máy quét" })}
            </p>
            <p className="m-0 truncate text-sm text-text-muted">
              {labels ? `${labels.routeLabel} · ${labels.deviceLabel}` : t("gate.kiosk.pickPlace", { fallback: "Chọn tuyến và điểm đặt máy" })}
            </p>
          </div>
          <div className="flex items-center gap-2">
            <Clock />
            <Button icon={<SettingOutlined aria-hidden />} onClick={() => setSetupOpen(true)}>
              {t("gate.kiosk.setup", { fallback: "Cấu hình" })}
            </Button>
          </div>
        </div>
        <Segmented<GateDirection>
          block
          size="large"
          value={direction}
          onChange={setDirection}
          aria-label={t("gate.direction", { fallback: "Chiều" })}
          options={[
            { value: "BOARD", label: t("gate.kiosk.gateIn", { fallback: "MÁY VÀO · Quẹt lên" }) },
            { value: "ALIGHT", label: t("gate.kiosk.gateOut", { fallback: "MÁY RA · Quẹt xuống" }) },
          ]}
        />
      </header>

      {loadError !== null ? <Alert type="error" showIcon title={t("gate.loadError", { fallback: "Không tải được danh mục mạng. Kiểm tra kết nối máy chủ." })} /> : null}
      {!loading && !loadError && routes.length === 0 ? (
        <Alert
          type="warning"
          showIcon
          title={t("gate.noRoutesForOrg", { fallback: "Tài khoản của bạn không có tuyến phù hợp trên cổng (bus/BRT hoặc metro)." })}
        />
      ) : null}

      <section
        role="status"
        aria-live="assertive"
        className={`flex min-h-72 flex-col items-center justify-center gap-3 rounded-2xl border-4 p-6 text-center ${TONE_SHELL[tone]}`}
      >
        <Icon className={`text-7xl ${iconColor}`} aria-hidden />
        <p className="m-0 text-4xl font-extrabold text-text sm:text-5xl">
          {shown ? shown.view.title : t("gate.kiosk.ready", { fallback: "Sẵn sàng · Đưa mã QR vào" })}
        </p>
        {shown?.view.detail ? <p className="m-0 max-w-xl text-lg font-medium text-text">{shown.view.detail}</p> : null}
        {shown && shown.view.rows.length > 0 ? (
          <dl className="m-0 mt-2 grid w-full max-w-2xl grid-cols-1 gap-2 sm:grid-cols-3">
            {shown.view.rows.map((row) => (
              <div key={row.label} className="rounded-lg bg-surface px-3 py-2">
                <dt className="text-xs font-medium text-text-muted">{row.label}</dt>
                <dd className={`m-0 mt-0.5 tabular-nums ${row.strong ? "text-3xl font-extrabold text-text" : "text-xl font-semibold text-text"}`}>
                  {row.value}
                </dd>
              </div>
            ))}
          </dl>
        ) : null}
        {!shown && !ready ? (
          <p className="m-0 text-base text-text-muted">{t("gate.kiosk.needSetup", { fallback: "Bấm Cấu hình để chọn tuyến và điểm đặt máy." })}</p>
        ) : null}
      </section>

      <GateTapPanel
        embedded
        context={
          ready && route && stop && device
            ? { routeId: route.routeId, stopId: stop.stopId, direction, deviceId: device.deviceId }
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
