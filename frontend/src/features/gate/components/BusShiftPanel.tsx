"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Button, Segmented, Select, Tag } from "antd"
import { LoginOutlined, LogoutOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { fetchRouteStopSequence } from "../../../services/networkCatalogService"
import { getTimetable } from "../../../services/timetableService"
import { endShift, fetchActiveShift, startShift } from "../../../services/vehicleShiftService"
import type { AfcDeviceDto, RouteDto } from "../../../types/network"
import type { TerminalDeparture } from "../../../types/timetable"
import type { VehicleShiftDto } from "../../../types/vehicleShift"
import { departureOptions, pickDepartureNear, vehiclesOfRoute } from "../lib/busReader"

type BusShiftPanelProps = {
  route: RouteDto
  devices: AfcDeviceDto[]
  shift: VehicleShiftDto | null
  onShiftChange: (shift: VehicleShiftDto | null) => void
}

/**
 * The driver's shift login on a bus reader (UNI-90 U1, U5): pick the vehicle, the direction and one of the published terminal
 * departures. One shift is one trip of that vehicle; a shift still running on the vehicle is closed by the server (AUTO_ENDED).
 * A running shift is read back from the server, so a reload does not lose it.
 */
export function BusShiftPanel({ route, devices, shift, onShiftChange }: BusShiftPanelProps) {
  const { t } = useTranslation()
  const vehicles = useMemo(() => vehiclesOfRoute(devices, route.routeCode), [devices, route.routeCode])
  const [vehicleId, setVehicleId] = useState<number | null>(shift?.vehicleId ?? null)
  const [direction, setDirection] = useState<"OUT" | "IN">(shift?.directionCode ?? "OUT")
  const [departures, setDepartures] = useState<TerminalDeparture[]>([])
  const [depart, setDepart] = useState<string | null>(shift?.departTime ?? null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const times = useMemo(() => departureOptions(departures, direction), [departures, direction])
  const vehicle = vehicles.find((item) => item.vehicleId === vehicleId)

  useEffect(() => {
    let cancelled = false
    void getTimetable(route.routeCode)
      .then((detail) => {
        if (!cancelled) setDepartures(detail.departures)
      })
      .catch(() => {
        if (!cancelled) setDepartures([])
      })
    return () => {
      cancelled = true
    }
  }, [route.routeCode])

  useEffect(() => {
    if (shift == null && times.length > 0 && (depart == null || !times.includes(depart))) {
      setDepart(pickDepartureNear(times, new Date()) ?? null)
    }
  }, [times, depart, shift])

  // Reads back the shift the chosen vehicle already runs (the server answers 422 when none runs).
  useEffect(() => {
    if (!vehicle || vehicle.boardingDeviceId == null || shift != null) return
    let cancelled = false
    void fetchActiveShift(vehicle.boardingDeviceId)
      .then((running) => {
        if (!cancelled && running.routeId === route.routeId) onShiftChange(running)
      })
      .catch(() => undefined)
    return () => {
      cancelled = true
    }
  }, [vehicle, shift, route.routeId, onShiftChange])

  const messageOf = (err: unknown): string =>
    err instanceof ApiError && err.message ? err.message : t("gate.shift.failed", { fallback: "Không thực hiện được. Thử lại." })

  const login = async () => {
    if (vehicleId == null || depart == null) return
    setBusy(true)
    setError(null)
    try {
      const sequence = await fetchRouteStopSequence(route.routeId, direction)
      onShiftChange(await startShift({ vehicleId, routeVariantId: sequence.routeVariantId, departTime: depart }))
    } catch (err) {
      setError(messageOf(err))
    } finally {
      setBusy(false)
    }
  }

  const logout = async () => {
    if (!shift) return
    setBusy(true)
    setError(null)
    try {
      await endShift(shift.shiftId)
      onShiftChange(null)
    } catch (err) {
      setError(messageOf(err))
    } finally {
      setBusy(false)
    }
  }

  if (shift) {
    return (
      <div className="flex flex-col gap-3 rounded-lg border border-success bg-success-soft p-3">
        <div className="flex flex-wrap items-center gap-2">
          <Tag color="success" className="m-0 font-semibold">
            {t("gate.shift.running", { fallback: "Đang chạy ca" })}
          </Tag>
          <span className="text-sm font-bold text-text">{shift.plateNo}</span>
        </div>
        <dl className="m-0 grid grid-cols-[auto_1fr] gap-x-3 gap-y-1 text-sm text-text">
          <dt className="text-text-muted">{t("gate.route", { fallback: "Tuyến" })}</dt>
          <dd className="m-0 font-medium">{shift.routeName}</dd>
          <dt className="text-text-muted">{t("gate.kiosk.travelDirection", { fallback: "Chiều di chuyển" })}</dt>
          <dd className="m-0 font-medium">{shift.variantName ?? shift.directionCode}</dd>
          <dt className="text-text-muted">{t("gate.shift.departTime", { fallback: "Giờ xuất bến" })}</dt>
          <dd className="m-0 font-medium tabular-nums">{shift.departTime}</dd>
        </dl>
        <Button icon={<LogoutOutlined aria-hidden />} loading={busy} onClick={() => void logout()}>
          {t("gate.shift.logout", { fallback: "Đăng xuất ca" })}
        </Button>
        {error ? <Alert type="error" showIcon title={error} /> : null}
      </div>
    )
  }

  return (
    <div className="flex flex-col gap-3">
      <Alert
        type="info"
        showIcon
        title={t("gate.shift.needShift", {
          fallback: "Xe chưa mở ca. Tài xế đăng nhập ca (xe, chiều, lượt xuất bến) trước khi hành khách quẹt.",
        })}
      />
      <label className="flex flex-col gap-1 text-sm text-text">
        {t("gate.shift.vehicle", { fallback: "Xe" })}
        <Select
          value={vehicleId ?? undefined}
          placeholder={t("gate.shift.vehiclePlaceholder", { fallback: "Chọn xe" })}
          options={vehicles.map((item) => ({ value: item.vehicleId, label: item.plate }))}
          onChange={setVehicleId}
        />
      </label>
      <Segmented<"OUT" | "IN">
        block
        value={direction}
        onChange={setDirection}
        options={[
          { value: "OUT", label: t("gate.kiosk.busDirOut", { fallback: "Chiều đi" }) },
          { value: "IN", label: t("gate.kiosk.busDirIn", { fallback: "Chiều về" }) },
        ]}
      />
      <label className="flex flex-col gap-1 text-sm text-text">
        {t("gate.shift.departTime", { fallback: "Giờ xuất bến" })}
        <Select
          showSearch
          value={depart ?? undefined}
          placeholder={t("gate.shift.departPlaceholder", { fallback: "Chọn lượt xuất bến" })}
          options={times.map((time) => ({ value: time, label: time }))}
          onChange={setDepart}
        />
      </label>
      <Button type="primary" icon={<LoginOutlined aria-hidden />} loading={busy} disabled={vehicleId == null || depart == null} onClick={() => void login()}>
        {t("gate.shift.login", { fallback: "Đăng nhập ca" })}
      </Button>
      {error ? <Alert type="error" showIcon title={error} /> : null}
    </div>
  )
}
