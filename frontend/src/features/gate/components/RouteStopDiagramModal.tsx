"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Modal, Select, Spin } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { useAuthStore } from "../../../stores/authStore"
import { fetchRouteStopSequence, listRoutes } from "../../../services/networkCatalogService"
import type { RouteDto } from "../../../types/network"
import type { RouteStopSequenceDto } from "../../../types/routeDiagram"
import { catalogOptionLabel } from "../lib/direction"
import { routesForStaffOrg } from "../lib/routesForStaffOrg"
import { RouteStopDiagramView } from "./RouteStopDiagramView"

type RouteStopDiagramModalProps = {
  open: boolean
  onClose: () => void
  initialRouteId?: number
}

export function RouteStopDiagramModal({ open, onClose, initialRouteId }: RouteStopDiagramModalProps) {
  const { t } = useTranslation()
  const staffUser = useAuthStore((s) => s.user)
  const [allRoutes, setAllRoutes] = useState<RouteDto[]>([])
  const routes = useMemo(
    () =>
      routesForStaffOrg(allRoutes, {
        organizationType: staffUser?.organizationType,
        organizationCode: staffUser?.organizationCode,
        email: staffUser?.email,
      }),
    [allRoutes, staffUser?.organizationType, staffUser?.organizationCode, staffUser?.email],
  )
  const [routeId, setRouteId] = useState<number | undefined>(initialRouteId)
  const [sequence, setSequence] = useState<RouteStopSequenceDto | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!open) return
    setRouteId(initialRouteId)
    void listRoutes().then(setAllRoutes).catch(() => setAllRoutes([]))
  }, [open, initialRouteId])

  useEffect(() => {
    if (!open || routeId == null) {
      setSequence(null)
      return
    }
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const data = await fetchRouteStopSequence(routeId)
        if (!cancelled) setSequence(data)
      } catch (err) {
        if (!cancelled) {
          setSequence(null)
          setError(
            err instanceof ApiError
              ? err.message
              : t("gate.diagramLoadError", { fallback: "Không tải được sơ đồ trạm dừng." }),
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

  return (
    <Modal
      open={open}
      onCancel={onClose}
      footer={null}
      width={840}
      title={t("gate.diagramTitle", { fallback: "Sơ đồ trạm dừng trên tuyến" })}
      destroyOnHidden
    >
      <div className="mb-4">
        <Select
          className="w-full max-w-md"
          showSearch
          optionFilterProp="label"
          placeholder={t("gate.routePlaceholder", { fallback: "Chọn tuyến" })}
          value={routeId}
          onChange={setRouteId}
          options={routes.map((r) => ({
            value: r.routeId,
            label: catalogOptionLabel(r.routeCode, r.routeName),
          }))}
          aria-label={t("gate.route", { fallback: "Tuyến" })}
        />
      </div>

      {error ? <Alert type="error" showIcon message={error} className="mb-3" /> : null}

      <Spin spinning={loading}>
        {sequence ? <RouteStopDiagramView sequence={sequence} /> : null}
        {!loading && routeId == null ? (
          <Alert
            type="info"
            showIcon
            message={t("gate.diagramPickRoute", { fallback: "Chọn tuyến để xem thứ tự trạm và cự ly." })}
          />
        ) : null}
      </Spin>
    </Modal>
  )
}
