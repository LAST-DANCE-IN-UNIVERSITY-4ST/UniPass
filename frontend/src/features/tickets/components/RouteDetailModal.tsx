"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Modal, Spin, Typography } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { shortDashes } from "../../../lib/util/shortDashes"
import { ApiError } from "../../../lib/api/apiClient"
import { fetchRouteStopSequence } from "../../../services/networkCatalogService"
import type { RouteStopSequenceDto } from "../../../types/routeDiagram"
import { RouteStopDiagramView } from "../../gate/components/RouteStopDiagramView"
import { formatDistanceMetres } from "../../gate/lib/formatDistance"
import { PublishedTimesPanel } from "../../timetable/components/PublishedTimesPanel"

type RouteDetailModalProps = {
  open: boolean
  routeId: number | null
  onClose: () => void
}

/** Rough demo ETA from cumulative metres (bus ~18 km/h, metro ~35 km/h). Labelled as estimate. */
function estimateMinutes(totalMetres: number, routeCode: string): number {
  const km = totalMetres / 1000
  const bus = routeCode.toUpperCase().startsWith("BUS")
  const kmh = bus ? 18 : 35
  return Math.max(1, Math.ceil((km / kmh) * 60))
}

export function RouteDetailModal({ open, routeId, onClose }: RouteDetailModalProps) {
  const { t } = useTranslation()
  const [sequence, setSequence] = useState<RouteStopSequenceDto | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!open || routeId == null) {
      setSequence(null)
      setError(null)
      return
    }
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const data = await fetchRouteStopSequence(routeId)
        if (!cancelled) {
          setSequence({
            ...data,
            routeName: shortDashes(data.routeName),
            stops: data.stops.map((stop) => ({ ...stop, stopName: shortDashes(stop.stopName) })),
          })
        }
      } catch (err) {
        if (!cancelled) {
          setSequence(null)
          setError(
            err instanceof ApiError
              ? err.message
              : t("ticket.routeDetailLoadError", { fallback: "Không tải được chi tiết tuyến." }),
          )
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [open, routeId, t])

  const stats = useMemo(() => {
    if (!sequence || sequence.stops.length === 0) return null
    const last = sequence.stops[sequence.stops.length - 1]
    const totalM = last.cumulativeDistanceM
    return {
      stopCount: sequence.stops.length,
      totalM,
      minutes: estimateMinutes(totalM, sequence.routeCode),
    }
  }, [sequence])

  return (
    <Modal
      open={open}
      onCancel={onClose}
      footer={null}
      width={880}
      title={
        sequence
          ? `${sequence.routeCode} - ${sequence.routeName}`
          : t("ticket.routeDetailTitle", { fallback: "Chi tiết tuyến" })
      }
      destroyOnHidden
    >
      {error ? <Alert type="error" showIcon message={error} className="mb-3" /> : null}

      <Spin spinning={loading}>
        {stats ? (
          <div className="mb-4 grid grid-cols-1 gap-3 sm:grid-cols-3">
            <div className="rounded-lg border border-border bg-surface-muted px-3 py-2">
              <Typography.Text type="secondary" className="text-xs">
                {t("ticket.routeTotalDistance", { fallback: "Tổng quãng đường" })}
              </Typography.Text>
              <div className="text-base font-semibold tabular-nums">
                {formatDistanceMetres(stats.totalM)} m
              </div>
            </div>
            <div className="rounded-lg border border-border bg-surface-muted px-3 py-2">
              <Typography.Text type="secondary" className="text-xs">
                {t("ticket.routeStopCount", { fallback: "Số điểm dừng" })}
              </Typography.Text>
              <div className="text-base font-semibold tabular-nums">{stats.stopCount}</div>
            </div>
            <div className="rounded-lg border border-border bg-surface-muted px-3 py-2">
              <Typography.Text type="secondary" className="text-xs">
                {t("ticket.routeEta", { fallback: "Thời gian ước tính" })}
              </Typography.Text>
              <div className="text-base font-semibold tabular-nums">
                ~{stats.minutes} {t("ticket.routeEtaUnit", { fallback: "phút" })}
              </div>
            </div>
          </div>
        ) : null}

        {sequence ? <RouteStopDiagramView sequence={sequence} showVariant={false} /> : null}
        {sequence ? <PublishedTimesPanel routeCode={sequence.routeCode} /> : null}
      </Spin>
    </Modal>
  )
}
