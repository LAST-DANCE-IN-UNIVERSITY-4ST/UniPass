"use client"

import { useCallback, useEffect, useMemo, useState } from "react"
import { NodeIndexOutlined } from "@ant-design/icons"
import { Alert, Button, Card, Form, Segmented, Select, Spin, Steps, Typography } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { listDevices, listRoutes, listStops } from "../../../services/networkCatalogService"
import type { TapResponseDto } from "../../../types/tap"
import type { AfcDeviceDto, GateDirection, RouteDto, StopDto } from "../../../types/network"
import { catalogOptionLabel, directionLabelKey } from "../lib/direction"
import { stopsForRoute } from "../lib/routeStopFilter"
import { GateTapPanel } from "./GateTapPanel"
import { RouteStopDiagramModal } from "./RouteStopDiagramModal"

type GateContextValues = {
  routeId?: number
  stopId?: number
  direction?: GateDirection
  deviceId?: number
}

type GateWorkMode = "trip" | "single"

/**
 * Staff gate: network context + tap. Trip mode walks tap-in then tap-out (demo §4, 07 §4.4).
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

  const [workMode, setWorkMode] = useState<GateWorkMode>("trip")
  const [tripStep, setTripStep] = useState<0 | 1>(0)
  const [boardStopId, setBoardStopId] = useState<number | null>(null)
  const [diagramOpen, setDiagramOpen] = useState(false)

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

  const resetTrip = useCallback(() => {
    setTripStep(0)
    setBoardStopId(null)
    form.setFieldsValue({ stopId: undefined, direction: "BOARD" })
  }, [form])

  const routeId = watched?.routeId
  useEffect(() => {
    form.setFieldsValue({ stopId: undefined })
    setTripStep(0)
    setBoardStopId(null)
  }, [routeId, form])

  useEffect(() => {
    if (workMode === "trip") {
      form.setFieldValue("direction", tripStep === 0 ? "BOARD" : "ALIGHT")
    }
  }, [workMode, tripStep, form])

  const selectedRoute = useMemo(
    () => routes.find((r) => r.routeId === routeId),
    [routes, routeId],
  )
  const stopsForSelectedRoute = useMemo(
    () => (selectedRoute ? stopsForRoute(selectedRoute, stops) : []),
    [selectedRoute, stops],
  )
  const selectedStop = useMemo(
    () => stopsForSelectedRoute.find((s) => s.stopId === watched?.stopId),
    [stopsForSelectedRoute, watched?.stopId],
  )
  const selectedDevice = useMemo(
    () => devices.find((d) => d.deviceId === watched?.deviceId),
    [devices, watched?.deviceId],
  )
  const selectedDirection = watched?.direction

  const boardStop = useMemo(
    () => (boardStopId != null ? stops.find((s) => s.stopId === boardStopId) : undefined),
    [boardStopId, stops],
  )

  const directionLocked = workMode === "trip"
  const directionOptions = useMemo(
    () =>
      (["BOARD", "ALIGHT"] as const).map((d) => ({
        value: d,
        label: t(directionLabelKey(d), {
          fallback: d === "BOARD" ? "Lên" : "Xuống",
        }),
      })),
    [t],
  )

  const complete =
    selectedRoute !== undefined &&
    selectedStop !== undefined &&
    selectedDevice !== undefined &&
    selectedDirection !== undefined

  const onTapResult = useCallback(
    (result: TapResponseDto, direction: GateDirection) => {
      if (workMode !== "trip" || !result.allowed || direction !== "BOARD") return
      const stopId = form.getFieldValue("stopId") as number | undefined
      if (stopId == null) return
      setBoardStopId(stopId)
      setTripStep(1)
      form.setFieldsValue({ stopId: undefined, direction: "ALIGHT" })
    },
    [workMode, form],
  )

  const tripSteps = [
    {
      title: t("gate.tripStepBoard", { fallback: "Quẹt lên" }),
      content: t("gate.tripStepBoardDesc", {
        fallback: "Chọn ga/điểm lên, dán QR, gửi quẹt.",
      }),
    },
    {
      title: t("gate.tripStepAlight", { fallback: "Quẹt xuống" }),
      content: t("gate.tripStepAlightDesc", {
        fallback: "Chọn ga/điểm xuống, dán QR mới, gửi quẹt — hệ thống tính cước theo OD.",
      }),
    },
  ]

  return (
    <div className="mx-auto flex w-full max-w-3xl flex-col gap-4 px-3 py-4 sm:px-0">
      <div>
        <div className="flex flex-wrap items-center justify-between gap-2">
          <Typography.Title level={3} className="!mb-0 !text-text">
            {t("gate.title", { fallback: "Cổng soát vé" })}
          </Typography.Title>
          <Button icon={<NodeIndexOutlined />} onClick={() => setDiagramOpen(true)}>
            {t("gate.diagramButton", { fallback: "Xem sơ đồ trạm dừng" })}
          </Button>
        </div>
        <Typography.Paragraph type="secondary" className="!mb-0 mt-2">
          {t("gate.subtitle", {
            fallback:
              "Mỗi lần quẹt = một chiều tại một điểm. Chế độ chuyến: quẹt lên rồi quẹt xuống để ghép OD và tính cước.",
          })}
        </Typography.Paragraph>
      </div>

      {loadError ? <Alert type="error" showIcon message={loadError} /> : null}

      <Segmented
        block
        value={workMode}
        onChange={(v) => {
          const mode = v as GateWorkMode
          setWorkMode(mode)
          resetTrip()
          if (mode === "single") {
            form.setFieldValue("direction", undefined)
          }
        }}
        options={[
          {
            value: "trip",
            label: t("gate.modeTrip", { fallback: "Chuyến (lên → xuống)" }),
          },
          {
            value: "single",
            label: t("gate.modeSingle", { fallback: "Một lần quẹt" }),
          },
        ]}
        aria-label={t("gate.workMode", { fallback: "Cách quẹt" })}
      />

      {workMode === "trip" ? (
        <Steps current={tripStep} size="small" items={tripSteps} className="!px-0" />
      ) : null}

      {workMode === "trip" && tripStep === 1 && boardStop ? (
        <Alert
          type="info"
          showIcon
          message={t("gate.tripBoardedAt", {
            fallback: "Đã quẹt lên tại {{stop}} — chọn điểm xuống và quẹt lại.",
            stop: catalogOptionLabel(boardStop.stopCode, boardStop.stopName),
          })}
          action={
            <Button size="small" onClick={() => resetTrip()}>
              {t("gate.tripReset", { fallback: "Chuyến mới" })}
            </Button>
          }
        />
      ) : null}

      <Spin spinning={loading} tip={t("gate.loadingCatalog", { fallback: "Đang tải danh mục mạng..." })}>
        <Card className="shadow-card border-border">
          <Form form={form} layout="vertical" requiredMark={false} className="grid gap-0 sm:grid-cols-2 sm:gap-x-4">
            <Form.Item
              name="routeId"
              label={t("gate.route", { fallback: "Tuyến" })}
              className="sm:col-span-2 sm:max-w-md"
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
              label={
                workMode === "trip" && tripStep === 1
                  ? t("gate.stopAlight", { fallback: "Điểm xuống / ga xuống" })
                  : t("gate.stop", { fallback: "Điểm dừng / ga" })
              }
              className="sm:col-span-1"
              rules={[{ required: true }]}
            >
              <Select
                showSearch
                optionFilterProp="label"
                placeholder={
                  selectedRoute
                    ? t("gate.stopPlaceholder", { fallback: "Chọn điểm" })
                    : t("gate.stopNeedRoute", { fallback: "Chọn tuyến trước" })
                }
                options={stopsForSelectedRoute.map((s) => ({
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
                disabled={directionLocked}
                placeholder={t("gate.directionPlaceholder", { fallback: "Chọn chiều" })}
                options={directionOptions}
                aria-label={t("gate.direction", { fallback: "Chiều" })}
              />
            </Form.Item>

            <Form.Item
              name="deviceId"
              label={t("gate.device", { fallback: "Thiết bị AFC" })}
              className="sm:col-span-2 sm:max-w-md"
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

      <Card size="small" className="border-border bg-page" title={t("gate.summary", { fallback: "Ngữ cảnh lần quẹt này" })}>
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

      <GateTapPanel
        context={
          complete && selectedRoute && selectedStop && selectedDevice && selectedDirection
            ? {
                routeId: selectedRoute.routeId,
                stopId: selectedStop.stopId,
                direction: selectedDirection,
                deviceId: selectedDevice.deviceId,
              }
            : null
        }
        onTapResult={onTapResult}
      />

      <RouteStopDiagramModal
        open={diagramOpen}
        onClose={() => setDiagramOpen(false)}
        initialRouteId={routeId}
      />
    </div>
  )
}
