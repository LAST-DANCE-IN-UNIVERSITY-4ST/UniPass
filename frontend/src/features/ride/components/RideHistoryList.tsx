"use client"

import { useEffect, useState } from "react"
import { Alert, Empty, Pagination, Skeleton, Tag } from "antd"
import { ArrowRightOutlined, CarOutlined } from "@ant-design/icons"
import { FormPanel } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { listMyRides } from "../../../services/rideService"
import type { RideHistory } from "../../../types/ride"

const PAGE_SIZE = 10

const STATUS_COLOR: Record<RideHistory["status"], string> = {
  OPEN: "processing",
  COMPLETED: "success",
  EXIT_INFERRED: "warning",
  CANCELLED: "error",
  DISPUTED: "error",
  FARE_FAILED: "error",
}

/** The rider's own ride history, newest boarding first, read from GET /rides/mine (UNI-75 Q7). */
export function RideHistoryList() {
  const { t } = useTranslation()
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [items, setItems] = useState<RideHistory[]>([])
  const [total, setTotal] = useState(0)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const result = await listMyRides(page, PAGE_SIZE)
        if (cancelled) return
        setItems(result.items)
        setTotal(result.totalElements)
      } catch (err) {
        if (cancelled) return
        setError(err instanceof ApiError && err.message ? err.message : t("ride.loadError", { fallback: "Không tải được lịch sử chuyến đi" }))
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [page, t])

  return (
    <FormPanel>
      <div className="p-4 sm:p-5">
        {loading ? (
          <Skeleton active paragraph={{ rows: 4 }} />
        ) : error ? (
          <Alert type="error" showIcon title={error} />
        ) : items.length === 0 ? (
          <Empty description={t("ride.empty", { fallback: "Bạn chưa có chuyến đi nào" })} />
        ) : (
          <>
            <ul className="m-0 flex list-none flex-col p-0">
              {items.map((ride, index) => (
                <li
                  key={ride.rideId}
                  className="flex items-center justify-between gap-3 py-3"
                  style={index === items.length - 1 ? undefined : { borderBottom: "1px solid var(--color-border)" }}
                >
                  <div className="flex min-w-0 items-start gap-3">
                    <span
                      className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full"
                      style={{ backgroundColor: "var(--color-primary-soft)", color: "var(--color-primary)" }}
                    >
                      <CarOutlined aria-hidden />
                    </span>
                    <div className="min-w-0">
                      <div className="font-semibold" style={{ color: "var(--color-text)" }}>
                        {ride.mode === "METRO"
                          ? t("ride.metroLine", { code: ride.routeCode ?? "—", fallback: "Tuyến metro {{code}}" })
                          : t("ride.busRoute", { code: ride.routeCode ?? "—", fallback: "Tuyến xe buýt {{code}}" })}
                        {ride.routeName ? <span style={{ color: "var(--color-text-muted)" }}> · {ride.routeName}</span> : null}
                      </div>
                      {ride.originStopName || ride.destinationStopName ? (
                        <div className="flex items-center gap-1.5 text-xs" style={{ color: "var(--color-text-muted)" }}>
                          <span>{ride.originStopName ?? t("ride.unknownStop", { fallback: "Không rõ" })}</span>
                          <ArrowRightOutlined aria-hidden style={{ fontSize: 10 }} />
                          <span>{ride.destinationStopName ?? t("ride.notYetAlighted", { fallback: "Chưa quẹt xuống" })}</span>
                        </div>
                      ) : null}
                      <div className="text-xs" style={{ color: "var(--color-text-muted)" }}>
                        {new Date(ride.boardedAt).toLocaleString("vi-VN")}
                        {ride.distanceM != null ? ` · ${(ride.distanceM / 1000).toFixed(1)} km` : ""}
                      </div>
                    </div>
                  </div>
                  <div className="shrink-0 text-right">
                    <Tag color={STATUS_COLOR[ride.status]} className="m-0">
                      {ride.status}
                    </Tag>
                    <div className="mt-1 font-semibold" style={{ color: "var(--color-primary)" }}>
                      {ride.fareAmountVnd != null ? `${ride.fareAmountVnd.toLocaleString("vi-VN")}đ` : "—"}
                    </div>
                  </div>
                </li>
              ))}
            </ul>
            <div className="mt-3 flex justify-end">
              <Pagination
                current={page + 1}
                pageSize={PAGE_SIZE}
                total={total}
                showSizeChanger={false}
                onChange={(nextPage) => setPage(nextPage - 1)}
              />
            </div>
          </>
        )}
      </div>
    </FormPanel>
  )
}
