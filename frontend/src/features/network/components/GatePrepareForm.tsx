"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Breadcrumb, Card, Descriptions, Select, Tag } from "antd"
import { HomeOutlined, ScanOutlined } from "@ant-design/icons"
import Link from "next/link"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { destinationFor } from "../../auth/lib/destination"
import { useAuthStore } from "../../../stores/authStore"
import { listAfcDevices, listRoutes, listStops } from "../../../services/networkService"
import { networkErrorMessage } from "../lib/networkErrorMessage"
import type { NetworkAfcDevice, NetworkRoute, NetworkStop } from "../../../types/network"

const SELECT_PAGE_SIZE = 50

/**
 * STAFF gate prep: pick seeded route, stop and device — no tap API (UNI-50 Q1 b; UNI-51 loads page size 50).
 */
export function GatePrepareForm() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const homeHref = user ? destinationFor(user) : "/"

  const [routes, setRoutes] = useState<NetworkRoute[]>([])
  const [stops, setStops] = useState<NetworkStop[]>([])
  const [devices, setDevices] = useState<NetworkAfcDevice[]>([])
  const [routeCode, setRouteCode] = useState<string | undefined>()
  const [stopCode, setStopCode] = useState<string | undefined>()
  const [deviceSerial, setDeviceSerial] = useState<string | undefined>()
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      setLoading(true)
      setError(null)
      try {
        const [routePage, stopPage, devicePage] = await Promise.all([
          listRoutes({ page: 1, size: SELECT_PAGE_SIZE }),
          listStops({ page: 1, size: SELECT_PAGE_SIZE }),
          listAfcDevices({ page: 1, size: SELECT_PAGE_SIZE }),
        ])
        if (cancelled) return
        setRoutes(routePage.items)
        setStops(stopPage.items)
        setDevices(devicePage.items)
      } catch (err) {
        if (!cancelled) setError(networkErrorMessage(err, t))
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [t])

  const selectedRoute = useMemo(
    () => routes.find((row) => row.routeCode === routeCode),
    [routes, routeCode],
  )
  const selectedStop = useMemo(
    () => stops.find((row) => row.stopCode === stopCode),
    [stops, stopCode],
  )
  const selectedDevice = useMemo(
    () => devices.find((row) => row.deviceSerial === deviceSerial),
    [devices, deviceSerial],
  )

  return (
    <div className="flex flex-col gap-6 w-full">
      <Breadcrumb
        items={[
          {
            title: (
              <Link href={homeHref} className="flex items-center gap-1.5 text-text-muted hover:text-primary">
                <HomeOutlined aria-hidden />
                <span>{t("layout.breadcrumbHome", { fallback: "Trang chủ" })}</span>
              </Link>
            ),
          },
          {
            title: (
              <span className="font-medium text-text">
                {t("nav.gate", { fallback: "Cổng soát vé" })}
              </span>
            ),
          },
        ]}
      />

      <div className="flex items-center gap-3">
        <div className="w-10 h-10 rounded-xl bg-primary-soft flex items-center justify-center text-primary">
          <ScanOutlined aria-hidden />
        </div>
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-text m-0">
            {t("network.gateTitle", { fallback: "Chuẩn bị cổng soát vé" })}
          </h1>
          <p className="text-sm text-text-muted m-0">
            {t("network.gateHint", {
              fallback: "Chọn tuyến, điểm và thiết bị seed. Quẹt thẻ sẽ làm ở task sau.",
            })}
          </p>
        </div>
      </div>

      {error ? <Alert type="error" showIcon message={error} /> : null}

      <Card className="border-border shadow-card max-w-2xl" loading={loading}>
        <div className="flex flex-col gap-4">
          <div>
            <label className="block text-sm font-medium text-text mb-1" htmlFor="gate-route">
              {t("network.selectRoute", { fallback: "Chọn tuyến" })}
            </label>
            <Select
              id="gate-route"
              className="w-full"
              allowClear
              value={routeCode}
              onChange={(value: string | undefined) => setRouteCode(value)}
              options={routes.map((route) => ({
                value: route.routeCode,
                label: `${route.routeCode} — ${route.routeName}`,
              }))}
              aria-label={t("network.selectRoute", { fallback: "Chọn tuyến" })}
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-text mb-1" htmlFor="gate-stop">
              {t("network.selectStop", { fallback: "Chọn điểm dừng" })}
            </label>
            <Select
              id="gate-stop"
              className="w-full"
              allowClear
              value={stopCode}
              onChange={(value: string | undefined) => setStopCode(value)}
              options={stops.map((stop) => ({
                value: stop.stopCode,
                label: `${stop.stopCode} — ${stop.stopName} (${stop.zoneCode})`,
              }))}
              aria-label={t("network.selectStop", { fallback: "Chọn điểm dừng" })}
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-text mb-1" htmlFor="gate-device">
              {t("network.selectDevice", { fallback: "Chọn thiết bị AFC" })}
            </label>
            <Select
              id="gate-device"
              className="w-full"
              allowClear
              value={deviceSerial}
              onChange={(value: string | undefined) => setDeviceSerial(value)}
              options={devices.map((device) => ({
                value: device.deviceSerial,
                label: `${device.deviceSerial} — ${device.deviceType}`,
              }))}
              aria-label={t("network.selectDevice", { fallback: "Chọn thiết bị AFC" })}
            />
          </div>
        </div>
      </Card>

      <Card
        className="border-border shadow-card max-w-2xl"
        title={t("network.gateSelectionTitle", { fallback: "Lựa chọn hiện tại" })}
      >
        <Descriptions column={1} size="small">
          <Descriptions.Item label={t("network.colRouteCode", { fallback: "Mã tuyến" })}>
            {selectedRoute ? selectedRoute.routeCode : "—"}
          </Descriptions.Item>
          <Descriptions.Item label={t("network.colStopCode", { fallback: "Mã điểm" })}>
            {selectedStop ? (
              <span className="inline-flex items-center gap-2">
                {selectedStop.stopCode}
                <Tag color={selectedStop.zoneCode === "RING1" ? "success" : "default"}>
                  {selectedStop.zoneCode}
                </Tag>
              </span>
            ) : (
              "—"
            )}
          </Descriptions.Item>
          <Descriptions.Item label={t("network.colDeviceSerial", { fallback: "Serial" })}>
            {selectedDevice ? selectedDevice.deviceSerial : "—"}
          </Descriptions.Item>
        </Descriptions>
        <Alert
          className="mt-4"
          type="info"
          showIcon
          message={t("network.gateNoTapYet", {
            fallback: "Chưa gọi API quẹt — chỉ chuẩn bị ngữ cảnh demo từ seed UNI-15.",
          })}
        />
      </Card>
    </div>
  )
}
