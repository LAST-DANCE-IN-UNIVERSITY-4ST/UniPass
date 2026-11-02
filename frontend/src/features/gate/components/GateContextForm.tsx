"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Card, Form, Select, Spin, Typography } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { listDevices, listRoutes, listStops } from "../../../services/networkCatalogService"
import type { AfcDeviceDto, GateDirection, RouteDto, StopDto } from "../../../types/network"
import { GATE_DIRECTIONS, catalogOptionLabel, directionLabelKey } from "../lib/direction"

type GateContextValues = {
  routeId?: number
  stopId?: number
  direction?: GateDirection
  deviceId?: number
}

/**
 * Demo gate context picker: route, stop, direction, device from UNI-59 GET lists.
 * No tap / no fare math (UNI-71 Q1 a, Q2 c).
 */
export function GateContextForm() {
  const { t } = useTranslation()
  const [form] = Form.useForm<GateContextValues>()
  const watched = Form.useWatch([], form) as GateContextValues | undefined

  const [routes, setRoutes] = useState<RouteDto[]>([])
  const [stops, setStops] = useState<StopDto[]>([])
  const [devices, setDevices] = useState<AfcDeviceDto[]>([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setLoadError(null)
      try {
        const [r, s, d] = await Promise.all([listRoutes(), listStops(), listDevices()])
        if (cancelled) return
        setRoutes(r)
        setStops(s)
        setDevices(d)
      } catch (err) {
        if (cancelled) return
        setLoadError(
          err instanceof ApiError
            ? t("gate.loadError", { fallback: "Không tải được danh mục mạng. Kiểm tra kết nối máy chủ." })
            : t("gate.loadError", { fallback: "Không tải được danh mục mạng. Kiểm tra kết nối máy chủ." }),
        )
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [t])

  const selectedRoute = useMemo(
    () => routes.find((r) => r.routeId === watched?.routeId),
    [routes, watched?.routeId],
  )
  const selectedStop = useMemo(
    () => stops.find((s) => s.stopId === watched?.stopId),
    [stops, watched?.stopId],
  )
  const selectedDevice = useMemo(
    () => devices.find((d) => d.deviceId === watched?.deviceId),
    [devices, watched?.deviceId],
  )
  const selectedDirection = watched?.direction

  const complete =
    selectedRoute !== undefined &&
    selectedStop !== undefined &&
    selectedDevice !== undefined &&
    selectedDirection !== undefined

  return (
    <div className="mx-auto flex w-full max-w-3xl flex-col gap-4 px-3 py-4 sm:px-0">
      <div>
        <Typography.Title level={3} className="!mb-1 !text-text">
          {t("gate.title", { fallback: "Cổng soát vé" })}
        </Typography.Title>
        <Typography.Paragraph type="secondary" className="!mb-0">
          {t("gate.subtitle", {
            fallback: "Chọn tuyến, điểm, chiều và thiết bị trước khi quẹt (quẹt sẽ có ở task sau).",
          })}
        </Typography.Paragraph>
      </div>

      {loadError ? <Alert type="error" showIcon message={loadError} /> : null}

      <Spin spinning={loading} tip={t("gate.loadingCatalog", { fallback: "Đang tải danh mục mạng..." })}>
        <Card className="shadow-card border-border">
          <Form form={form} layout="vertical" requiredMark={false} className="grid gap-0 sm:grid-cols-2 sm:gap-x-4">
            <Form.Item
              name="routeId"
              label={t("gate.route", { fallback: "Tuyến" })}
              className="sm:col-span-1"
              rules={[{ required: true }]}
            >
              <Select
                showSearch
                optionFilterProp="label"
                placeholder={t("gate.routePlaceholder", { fallback: "Chọn tuyến" })}
                options={routes.map((r) => ({
                  value: r.routeId,
                  label: catalogOptionLabel(r.routeCode, r.routeName),
                }))}
                aria-label={t("gate.route", { fallback: "Tuyến" })}
              />
            </Form.Item>

            <Form.Item
              name="stopId"
              label={t("gate.stop", { fallback: "Điểm dừng / ga" })}
              className="sm:col-span-1"
              rules={[{ required: true }]}
            >
              <Select
                showSearch
                optionFilterProp="label"
                placeholder={t("gate.stopPlaceholder", { fallback: "Chọn điểm" })}
                options={stops.map((s) => ({
                  value: s.stopId,
                  label: `${catalogOptionLabel(s.stopCode, s.stopName)} (${s.zoneCode})`,
                }))}
                aria-label={t("gate.stop", { fallback: "Điểm dừng / ga" })}
              />
            </Form.Item>

            <Form.Item
              name="direction"
              label={t("gate.direction", { fallback: "Chiều" })}
              className="sm:col-span-1"
              rules={[{ required: true }]}
            >
              <Select
                placeholder={t("gate.directionPlaceholder", { fallback: "Chọn chiều" })}
                options={GATE_DIRECTIONS.map((d) => ({
                  value: d,
                  label: t(directionLabelKey(d), {
                    fallback: d === "BOARD" ? "Lên" : "Xuống",
                  }),
                }))}
                aria-label={t("gate.direction", { fallback: "Chiều" })}
              />
            </Form.Item>

            <Form.Item
              name="deviceId"
              label={t("gate.device", { fallback: "Thiết bị AFC" })}
              className="sm:col-span-1"
              rules={[{ required: true }]}
            >
              <Select
                showSearch
                optionFilterProp="label"
                placeholder={t("gate.devicePlaceholder", { fallback: "Chọn thiết bị" })}
                options={devices.map((d) => ({
                  value: d.deviceId,
                  label: `${d.deviceSerial} (${d.deviceType})`,
                }))}
                aria-label={t("gate.device", { fallback: "Thiết bị AFC" })}
              />
            </Form.Item>
          </Form>
        </Card>
      </Spin>

      <Card size="small" className="border-border bg-page" title={t("gate.summary", { fallback: "Ngữ cảnh đã chọn" })}>
        {complete && selectedRoute && selectedStop && selectedDevice && selectedDirection ? (
          <ul className="m-0 list-none space-y-1 p-0 text-sm text-text">
            <li>
              {t("gate.route", { fallback: "Tuyến" })}:{" "}
              {catalogOptionLabel(selectedRoute.routeCode, selectedRoute.routeName)}
            </li>
            <li>
              {t("gate.stop", { fallback: "Điểm dừng / ga" })}:{" "}
              {catalogOptionLabel(selectedStop.stopCode, selectedStop.stopName)} —{" "}
              {t("gate.zone", { fallback: "Vùng" })} {selectedStop.zoneCode}
            </li>
            <li>
              {t("gate.direction", { fallback: "Chiều" })}:{" "}
              {t(directionLabelKey(selectedDirection), {
                fallback: selectedDirection === "BOARD" ? "Lên" : "Xuống",
              })}
            </li>
            <li>
              {t("gate.device", { fallback: "Thiết bị AFC" })}: {selectedDevice.deviceSerial}
            </li>
          </ul>
        ) : (
          <Typography.Text type="secondary">
            {t("gate.summaryEmpty", { fallback: "Chưa chọn đủ tuyến, điểm, chiều và thiết bị." })}
          </Typography.Text>
        )}
      </Card>
    </div>
  )
}
