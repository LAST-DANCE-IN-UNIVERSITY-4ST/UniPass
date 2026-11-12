"use client"

import { useCallback, useEffect, useMemo, useState } from "react"
import { NodeIndexOutlined } from "@ant-design/icons"
import { Alert, Button, Card, Form, Input, Select, Spin, Steps, Typography } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { useAuthStore } from "../../../stores/authStore"
import { fetchRouteStopSequence, listDevices, listRoutes } from "../../../services/networkCatalogService"
import type { TapResponseDto } from "../../../types/tap"
import type { AfcDeviceDto, GateDirection, RouteDto } from "../../../types/network"
import type { RouteStopOnRouteDto } from "../../../types/routeDiagram"
import { catalogOptionLabel, directionLabelKey } from "../lib/direction"
import { buildGateTapBannerItems } from "../lib/buildTapBannerItems"
import {
  clearGateTripForRoute,
  loadAnyPendingGateTrip,
  loadGateTripForRoute,
  saveGateTripForRoute,
} from "../lib/gateTripSession"
import { pickDeviceForStop } from "../lib/routeStopFilter"
import { routesForStaffOrg } from "../lib/routesForStaffOrg"
import { GateTapPanel, type GateTapContextLabels } from "./GateTapPanel"
import { RouteStopDiagramModal } from "./RouteStopDiagramModal"
import type { InsufficientBalanceData } from "../lib/insufficientBalance"
import { TapResultBanner } from "./TapResultBanner"

type GateContextValues = {
  routeId?: number
  stopId?: number
  direction?: GateDirection
  deviceId?: number
}

/**
 * Staff gate: route-scoped stops, auto AFC device, trip board→alight only.
 * Source: UNI-104 SPECS Q1 b–Q6 a; demo §4 / module Đo §6.
 */
export function GateContextForm() {
  const { t } = useTranslation()
  const staffUser = useAuthStore((s) => s.user)
  const [form] = Form.useForm<GateContextValues>()
  const watched = Form.useWatch([], form) as GateContextValues | undefined

  const [allRoutes, setAllRoutes] = useState<RouteDto[]>([])
  const [devices, setDevices] = useState<AfcDeviceDto[]>([])
  const [routeStops, setRouteStops] = useState<RouteStopOnRouteDto[]>([])
  const [loading, setLoading] = useState(true)
  const [sequenceLoading, setSequenceLoading] = useState(false)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [sequenceError, setSequenceError] = useState<string | null>(null)

  const routes = useMemo(
    () =>
      routesForStaffOrg(allRoutes, {
        organizationType: staffUser?.organizationType,
        organizationCode: staffUser?.organizationCode,
        email: staffUser?.email,
      }),
    [allRoutes, staffUser?.organizationType, staffUser?.organizationCode, staffUser?.email],
  )

  const [tripStep, setTripStep] = useState<0 | 1>(0)
  const [boardStopId, setBoardStopId] = useState<number | null>(null)
  const [diagramOpen, setDiagramOpen] = useState(false)
  const [sessionRestored, setSessionRestored] = useState(false)
  type TapBannerState =
    | {
        kind: "result"
        result: TapResponseDto
        direction: GateDirection
        labels: GateTapContextLabels | null
      }
    | {
        kind: "error"
        message: string
        direction: GateDirection
        labels: GateTapContextLabels | null
        insufficient: InsufficientBalanceData | null
      }

  const [tapBanner, setTapBanner] = useState<TapBannerState | null>(null)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setLoadError(null)
      try {
        const [r, d] = await Promise.all([listRoutes(), listDevices()])
        if (cancelled) return
        setAllRoutes(r)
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

  const applyPendingOrBoard = useCallback(
    (forRouteId: number) => {
      const pending = loadGateTripForRoute(forRouteId)
      if (pending) {
        setTripStep(1)
        setBoardStopId(pending.boardStopId)
        form.setFieldsValue({ stopId: undefined, deviceId: undefined, direction: "ALIGHT" })
        return
      }
      setTripStep(0)
      setBoardStopId(null)
      form.setFieldsValue({ stopId: undefined, deviceId: undefined, direction: "BOARD" })
    },
    [form],
  )

  /** "Chuyến mới" = BOARD on this route; keep pending ALIGHT for the route so re-selecting restores tap-out. */
  const resetTrip = useCallback(() => {
    const currentRouteId = form.getFieldValue("routeId") as number | undefined
    if (currentRouteId != null && tripStep === 1 && boardStopId != null) {
      saveGateTripForRoute({
        tripStep: 1,
        boardStopId,
        routeId: currentRouteId,
        stopId: null,
        direction: "ALIGHT",
      })
    }
    setTripStep(0)
    setBoardStopId(null)
    form.setFieldsValue({ stopId: undefined, deviceId: undefined, direction: "BOARD" })
  }, [form, tripStep, boardStopId])

  /** After logout/login: restore a route that still waits for tap-out. */
  useEffect(() => {
    if (loading || sessionRestored || routes.length === 0) return
    const saved = loadAnyPendingGateTrip()
    if (!saved) {
      setSessionRestored(true)
      return
    }
    const routeOk = routes.some((r) => r.routeId === saved.routeId)
    if (!routeOk) {
      clearGateTripForRoute(saved.routeId)
      setSessionRestored(true)
      return
    }
    setTripStep(1)
    setBoardStopId(saved.boardStopId)
    form.setFieldsValue({
      routeId: saved.routeId,
      stopId: undefined,
      deviceId: undefined,
      direction: "ALIGHT",
    })
    setSequenceLoading(true)
    setSessionRestored(true)
  }, [loading, sessionRestored, routes, form])

  const routeId = watched?.routeId
  const stopId = watched?.stopId
  const selectedDirection: GateDirection = tripStep === 0 ? "BOARD" : "ALIGHT"

  /**
   * Switching route: stash ALIGHT pending for the previous route; restore pending for the next route
   * (so trip 1 tap-in → trip 2 → back to trip 1 lands on tap-out).
   */
  const handleRouteChange = (nextRouteId: number) => {
    const prevRouteId = routeId
    if (prevRouteId != null && prevRouteId !== nextRouteId && tripStep === 1 && boardStopId != null) {
      saveGateTripForRoute({
        tripStep: 1,
        boardStopId,
        routeId: prevRouteId,
        stopId: null,
        direction: "ALIGHT",
      })
    }
    setSequenceError(null)
    setRouteStops([])
    setSequenceLoading(true)
    applyPendingOrBoard(nextRouteId)
  }

  /** Fills hidden deviceId when a stop is chosen (UNI-104 Q3 a / Q4 a). */
  const handleStopChange = (nextStopId: number) => {
    const device = pickDeviceForStop(devices, nextStopId)
    form.setFieldsValue({ deviceId: device?.deviceId })
  }

  useEffect(() => {
    if (routeId == null) return
    let cancelled = false
    void fetchRouteStopSequence(routeId)
      .then((seq) => {
        if (cancelled) return
        setRouteStops(seq.stops)
      })
      .catch(() => {
        if (cancelled) return
        setRouteStops([])
        setSequenceError(
          t("gate.sequenceLoadError", {
            fallback: "Không tải được danh sách điểm của tuyến.",
          }),
        )
      })
      .finally(() => {
        if (!cancelled) setSequenceLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [routeId, t])

  const selectedRoute = useMemo(
    () => routes.find((r) => r.routeId === routeId),
    [routes, routeId],
  )
  const selectedStop = useMemo(
    () => routeStops.find((s) => s.stopId === stopId),
    [routeStops, stopId],
  )
  const selectedDevice = useMemo(() => {
    if (stopId == null) return undefined
    return pickDeviceForStop(devices, stopId)
  }, [devices, stopId])

  const deviceMissing = stopId != null && selectedDevice === undefined

  const boardStop = useMemo(
    () => (boardStopId != null ? routeStops.find((s) => s.stopId === boardStopId) : undefined),
    [boardStopId, routeStops],
  )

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

  const onTapFeedback = useCallback(
    (result: TapResponseDto, direction: GateDirection, labels: GateTapContextLabels | null) => {
      setTapBanner({ kind: "result", result, direction, labels })
      if (!result.allowed) return
      if (direction === "BOARD") {
        const boardedStopId = form.getFieldValue("stopId") as number | undefined
        const boardedRouteId = form.getFieldValue("routeId") as number | undefined
        if (boardedStopId == null || boardedRouteId == null) return
        // Same QR boarded again elsewhere → previous route was charged to terminal; drop its "quét xuống".
        if (result.closedMissedRouteId != null && result.closedMissedRouteId !== boardedRouteId) {
          clearGateTripForRoute(result.closedMissedRouteId)
        }
        setBoardStopId(boardedStopId)
        setTripStep(1)
        form.setFieldsValue({ stopId: undefined, deviceId: undefined, direction: "ALIGHT" })
        saveGateTripForRoute({
          tripStep: 1,
          boardStopId: boardedStopId,
          routeId: boardedRouteId,
          stopId: null,
          direction: "ALIGHT",
        })
        return
      }
      // ALIGHT done: clear pending and return to BOARD so the next stop+QR starts a new ride
      // (staying on ALIGHT made the next scan an idempotent tap-out replay with no new ride).
      const alightRouteId = form.getFieldValue("routeId") as number | undefined
      if (alightRouteId != null) clearGateTripForRoute(alightRouteId)
      setBoardStopId(null)
      setTripStep(0)
      form.setFieldsValue({ stopId: undefined, deviceId: undefined, direction: "BOARD" })
    },
    [form],
  )

  /** Clears prior success (e.g. tap-out) and shows an error card in the same result column. */
  const onTapError = useCallback(
    (
      message: string,
      direction: GateDirection,
      labels: GateTapContextLabels | null,
      insufficient: InsufficientBalanceData | null,
    ) => {
      setTapBanner({ kind: "error", message, direction, labels, insufficient })
    },
    [],
  )

  const tapContextLabels: GateTapContextLabels | null = useMemo(() => {
    if (!selectedRoute || !selectedStop || !selectedDevice) return null
    return {
      routeLabel: catalogOptionLabel(selectedRoute.routeCode, selectedRoute.routeName),
      stopLabel: catalogOptionLabel(selectedStop.stopCode, selectedStop.stopName),
      deviceLabel: `${selectedDevice.deviceSerial} (${selectedDevice.deviceType})`,
      mode: selectedRoute.modeId === 2 ? "METRO" : "BUS",
    }
  }, [selectedRoute, selectedStop, selectedDevice])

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

  const deviceDisplay =
    selectedDevice !== undefined
      ? `${selectedDevice.deviceSerial} (${selectedDevice.deviceType})`
      : ""

  return (
    <div className="mx-auto flex w-full max-w-6xl flex-col gap-4">
      <PageHero
        icon={NodeIndexOutlined}
        title={t("gate.title", { fallback: "Cổng soát vé" })}
        subtitle={t("gate.subtitle", {
          fallback:
            "Quẹt lên rồi quẹt xuống trên cùng tuyến để ghép OD và tính cước. Điểm dừng theo tuyến; thiết bị AFC gắn theo điểm.",
        })}
        actions={
          <Button icon={<NodeIndexOutlined />} onClick={() => setDiagramOpen(true)}>
            {t("gate.diagramButton", { fallback: "Xem sơ đồ trạm dừng" })}
          </Button>
        }
      />

      {loadError ? <Alert type="error" showIcon message={loadError} /> : null}
      {sequenceError ? <Alert type="error" showIcon message={sequenceError} /> : null}
      {!loading && !loadError && routes.length === 0 ? (
        <Alert
          type="warning"
          showIcon
          message={t("gate.noRoutesForOrg", {
            fallback: "Tài khoản của bạn không có tuyến phù hợp trên cổng (bus/BRT hoặc metro).",
          })}
        />
      ) : null}

      <Steps current={tripStep} size="small" items={tripSteps} className="!px-0" />

      {tripStep === 1 && boardStop ? (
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

      {tripStep === 0 && routeId != null && loadGateTripForRoute(routeId) ? (
        <Alert
          type="warning"
          showIcon
          message={t("gate.tripPendingAlight", {
            fallback: "Tuyến này còn chuyến đã tap-in chưa tap-out.",
          })}
          action={
            <Button size="small" type="primary" onClick={() => applyPendingOrBoard(routeId)}>
              {t("gate.tripBackToAlight", { fallback: "Quay lại quẹt xuống" })}
            </Button>
          }
        />
      ) : null}

      <Spin
        spinning={loading || sequenceLoading}
        tip={t("gate.loadingCatalog", { fallback: "Đang tải danh mục mạng..." })}
      >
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
                onChange={(nextRouteId: number) => handleRouteChange(nextRouteId)}
                aria-label={t("gate.route", { fallback: "Tuyến" })}
              />
            </Form.Item>

            <Form.Item
              name="stopId"
              label={
                tripStep === 1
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
                disabled={selectedRoute === undefined}
                options={routeStops.map((s) => ({
                  value: s.stopId,
                  label: `${catalogOptionLabel(s.stopCode, s.stopName)} (${s.zoneCode})`,
                }))}
                onChange={handleStopChange}
                aria-label={t("gate.stop", { fallback: "Điểm dừng / ga" })}
              />
            </Form.Item>

            <Form.Item label={t("gate.direction", { fallback: "Chiều" })} className="sm:col-span-1">
              <Select
                disabled
                value={selectedDirection}
                placeholder={t("gate.directionPlaceholder", { fallback: "Chọn chiều" })}
                options={directionOptions}
                aria-label={t("gate.direction", { fallback: "Chiều" })}
              />
            </Form.Item>

            <Form.Item name="deviceId" hidden>
              <Input type="hidden" />
            </Form.Item>

            <Form.Item
              label={t("gate.device", { fallback: "Thiết bị AFC" })}
              className="sm:col-span-2 sm:max-w-md"
              extra={t("gate.deviceAutoHint", {
                fallback: "Tự gắn theo điểm dừng đã chọn — không chọn tay.",
              })}
            >
              <Input
                readOnly
                value={deviceDisplay}
                placeholder={t("gate.deviceAutoPlaceholder", {
                  fallback: "Chọn điểm dừng để gắn thiết bị",
                })}
                aria-label={t("gate.device", { fallback: "Thiết bị AFC" })}
              />
            </Form.Item>
          </Form>
        </Card>
      </Spin>

      {deviceMissing ? (
        <Alert
          type="warning"
          showIcon
          message={t("gate.deviceMissing", {
            fallback: "Điểm này chưa có thiết bị AFC.",
          })}
        />
      ) : null}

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

      <div className="grid gap-4 lg:grid-cols-2 lg:items-start">
        <GateTapPanel
          embedded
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
          contextLabels={tapContextLabels}
          onTapFeedback={onTapFeedback}
          onTapError={onTapError}
        />

        <Card
          size="small"
          className="border-border shadow-card h-full lg:sticky lg:top-4"
          title={
            tapBanner?.direction === "ALIGHT"
              ? t("gate.resultAlightTitle", { fallback: "Kết quả tap-out" })
              : tapBanner?.direction === "BOARD"
                ? t("gate.resultBoardTitle", { fallback: "Kết quả tap-in" })
                : t("gate.resultTitle", { fallback: "Kết quả quẹt" })
          }
        >
          {tapBanner?.kind === "error" ? (
            <TapResultBanner
              tone="error"
              title={
                tapBanner.direction === "BOARD"
                  ? t("gate.tapInFailed", { fallback: "Tap-in thất bại" })
                  : t("gate.tapOutFailed", { fallback: "Tap-out thất bại" })
              }
              subtitle={tapBanner.message}
              items={[]}
              insufficient={tapBanner.insufficient}
              onDismiss={() => setTapBanner(null)}
            />
          ) : tapBanner?.kind === "result" ? (
            <TapResultBanner
              tone={tapBanner.result.allowed ? "success" : "warning"}
              title={
                tapBanner.result.allowed
                  ? tapBanner.direction === "ALIGHT"
                    ? t("gate.tapOutSuccess", { fallback: "Tap-out thành công" })
                    : t("gate.tapInSuccess", { fallback: "Tap-in thành công" })
                  : t("gate.tapDenied", { fallback: "Quẹt bị từ chối" })
              }
              subtitle={
                tapBanner.result.denyReason?.trim()
                  ? tapBanner.result.denyReason
                  : tapBanner.direction === "BOARD"
                    ? t("gate.tapSuccessBoardHint", {
                        fallback: "Tap-in đã ghi nhận — chuyển sang bước quẹt xuống khi sẵn sàng.",
                      })
                    : t("gate.tapSuccessAlightHint", {
                        fallback: "Tap-out đã ghi nhận — cước đã được chốt theo OD.",
                      })
              }
              items={buildGateTapBannerItems(t, tapBanner.result, tapBanner.direction, tapBanner.labels)}
              onDismiss={() => setTapBanner(null)}
            />
          ) : (
            <Typography.Text type="secondary">
              {t("gate.resultEmpty", {
                fallback: "Kết quả quẹt sẽ hiện bên này — không cần lướt lên xem.",
              })}
            </Typography.Text>
          )}
        </Card>
      </div>

      <RouteStopDiagramModal
        open={diagramOpen}
        onClose={() => setDiagramOpen(false)}
        initialRouteId={routeId}
      />
    </div>
  )
}
