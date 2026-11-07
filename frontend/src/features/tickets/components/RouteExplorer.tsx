"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Card, Empty, Input, List, Typography } from "antd"
import { SearchOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { listRoutes } from "../../../services/networkCatalogService"
import type { RouteDto } from "../../../types/network"
import { RouteDetailModal } from "./RouteDetailModal"

function routeLabel(route: RouteDto): string {
  return `${route.routeCode} — ${route.routeName}`
}

/** Passenger search of routes on /tickets; opens stop+map modal like gate staff. */
export function RouteExplorer() {
  const { t } = useTranslation()
  const [routes, setRoutes] = useState<RouteDto[]>([])
  const [query, setQuery] = useState("")
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [selectedRouteId, setSelectedRouteId] = useState<number | null>(null)

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const data = await listRoutes()
        if (!cancelled) setRoutes(data.filter((r) => r.status === "ACTIVE" || !r.status))
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof ApiError
              ? err.message
              : t("ticket.routeLoadError", { fallback: "Không tải được danh sách tuyến." }),
          )
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [t])

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase()
    if (!q) {
      // Empty search: only 5 suggested routes; type to find the rest.
      return routes.slice(0, 5)
    }
    return routes.filter(
      (r) =>
        r.routeCode.toLowerCase().includes(q) ||
        r.routeName.toLowerCase().includes(q) ||
        r.routeKind.toLowerCase().includes(q),
    )
  }, [routes, query])

  const showingSuggestions = query.trim().length === 0

  return (
    <Card
      className="border-border shadow-card"
      title={t("ticket.routeExplorerTitle", { fallback: "Tra cứu tuyến & điểm dừng" })}
    >
      <Typography.Paragraph className="!mb-3 text-sm text-text-muted">
        {t("ticket.routeExplorerHint", {
          fallback:
            "Gợi ý 5 tuyến phổ biến. Gõ mã hoặc tên để tìm các tuyến khác, rồi mở sơ đồ điểm dừng và bản đồ.",
        })}
      </Typography.Paragraph>

      <Input
        allowClear
        size="large"
        prefix={<SearchOutlined className="text-text-muted" />}
        value={query}
        onChange={(e) => setQuery(e.target.value)}
        placeholder={t("ticket.routeSearchPlaceholder", {
          fallback: "Tìm theo mã hoặc tên tuyến…",
        })}
        aria-label={t("ticket.routeSearchPlaceholder", { fallback: "Tìm theo mã hoặc tên tuyến…" })}
        className="mb-3 max-w-xl"
      />

      {error ? <Alert type="error" showIcon message={error} className="mb-3" /> : null}

      {showingSuggestions && !loading && filtered.length > 0 ? (
        <Typography.Text type="secondary" className="mb-2 block text-xs">
          {t("ticket.routeSuggestionsLabel", {
            fallback: "Gợi ý ({{count}} tuyến) — gõ để tìm thêm",
            count: filtered.length,
          })}
        </Typography.Text>
      ) : null}

      <List
        loading={loading}
        locale={{
          emptyText: (
            <Empty
              description={t("ticket.routeSearchEmpty", {
                fallback: "Không có tuyến khớp từ khóa.",
              })}
            />
          ),
        }}
        dataSource={filtered}
        renderItem={(route) => (
          <List.Item
            className="cursor-pointer rounded-md px-2 hover:bg-surface-muted"
            onClick={() => setSelectedRouteId(route.routeId)}
          >
            <List.Item.Meta
              title={routeLabel(route)}
              description={
                route.modeId === 2
                  ? t("ticket.routeModeMetro", { fallback: "Metro" })
                  : t("ticket.routeModeBus", { fallback: "Xe buýt" })
              }
            />
          </List.Item>
        )}
      />

      <RouteDetailModal
        open={selectedRouteId != null}
        routeId={selectedRouteId}
        onClose={() => setSelectedRouteId(null)}
      />
    </Card>
  )
}
