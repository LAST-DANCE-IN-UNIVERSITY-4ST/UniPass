"use client"

import React, { useEffect, useState, useCallback } from "react"
import Link from "next/link"
import { useParams } from "next/navigation"
import { Spin, Alert, Button } from "antd"
import { ArrowLeftOutlined, ReloadOutlined } from "@ant-design/icons"
import { RunDetailView } from "./RunDetailView"
import { getSettlementRun, getSettlementApprovals, getRoutes } from "../../../services/clearingService"
import { extractErrorMessage } from "../lib/clearingErrorMessage"
import { resolveRouteDisplayName } from "../lib/clearingFormat"
import type { SettlementRunDetail } from "../../../types/clearing"

export function RunDetailScreen() {
  const params = useParams()
  const runId = Array.isArray(params?.runId) ? params.runId[0] : (params?.runId as string)

  const [run, setRun] = useState<SettlementRunDetail | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const loadRunDetail = useCallback(() => {
    if (!runId) return
    setLoading(true)
    setError(null)
    Promise.all([
      getSettlementRun(runId),
      getSettlementApprovals(runId).catch(() => []),
      getRoutes().catch(() => []),
    ])
      .then(([runData, approvalsData, routesData]) => {
        const routeMap = new Map((routesData ?? []).map((r) => [r.routeId, r]))
        const orgMap = new Map((runData.statements ?? []).map((s) => [s.organizationId, s]))

        const enrichedLines = (runData.lines ?? []).map((line) => {
          const route = line.routeId ? routeMap.get(line.routeId) : undefined
          const org = line.organizationId ? orgMap.get(line.organizationId) : undefined

          const routeResolved = resolveRouteDisplayName({
            routeName: line.routeName || route?.routeName,
            routeCode: line.routeCode || route?.routeCode,
            routeId: line.routeId,
            orgCode: line.organizationCode || org?.organizationCode,
            orgName: line.organizationName || org?.organizationName,
          })

          return {
            ...line,
            routeName: routeResolved.displayName,
            routeCode: routeResolved.routeCode,
            organizationCode: line.organizationCode || org?.organizationCode,
            organizationName: line.organizationName || org?.organizationName,
          }
        })

        setRun({
          ...runData,
          lines: enrichedLines,
          approvals: approvalsData,
        })
      })
      .catch((err) => {
        setError(extractErrorMessage(err, "Không thể tải thông tin chi tiết kỳ đối soát"))
      })
      .finally(() => {
        setLoading(false)
      })
  }, [runId])

  useEffect(() => {
    if (!runId) return
    let cancelled = false

    Promise.all([
      getSettlementRun(runId),
      getSettlementApprovals(runId).catch(() => []),
      getRoutes().catch(() => []),
    ])
      .then(([runData, approvalsData, routesData]) => {
        if (!cancelled) {
          const routeMap = new Map((routesData ?? []).map((r) => [r.routeId, r]))
          const orgMap = new Map((runData.statements ?? []).map((s) => [s.organizationId, s]))

          const enrichedLines = (runData.lines ?? []).map((line) => {
            const route = line.routeId ? routeMap.get(line.routeId) : undefined
            const org = line.organizationId ? orgMap.get(line.organizationId) : undefined

            const routeResolved = resolveRouteDisplayName({
              routeName: line.routeName || route?.routeName,
              routeCode: line.routeCode || route?.routeCode,
              routeId: line.routeId,
              orgCode: line.organizationCode || org?.organizationCode,
              orgName: line.organizationName || org?.organizationName,
            })

            return {
              ...line,
              routeName: routeResolved.displayName,
              routeCode: routeResolved.routeCode,
              organizationCode: line.organizationCode || org?.organizationCode,
              organizationName: line.organizationName || org?.organizationName,
            }
          })

          setRun({
            ...runData,
            lines: enrichedLines,
            approvals: approvalsData,
          })
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setError(extractErrorMessage(err, "Không thể tải thông tin chi tiết kỳ đối soát"))
        }
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false)
        }
      })

    return () => {
      cancelled = true
    }
  }, [runId])

  if (loading) {
    return (
      <div className="flex flex-col items-center justify-center min-h-[60vh]">
        <Spin size="large" />
        <span className="text-xs text-text-muted mt-3">Đang tải dữ liệu kỳ đối soát...</span>
      </div>
    )
  }

  if (error || !run) {
    return (
      <div className="w-full max-w-4xl mx-auto py-8 space-y-4">
        <Alert
          title="Không thể hiển thị kỳ đối soát"
          description={error || "Dữ liệu kỳ đối soát không tồn tại hoặc bạn không có quyền truy cập."}
          type="error"
          showIcon
          action={
            <Button size="small" icon={<ReloadOutlined />} onClick={loadRunDetail}>
              Thử lại
            </Button>
          }
        />
        <div>
          <Link href="/settlement">
            <Button icon={<ArrowLeftOutlined />}>Quay lại danh sách kỳ</Button>
          </Link>
        </div>
      </div>
    )
  }

  return <RunDetailView run={run} onReload={loadRunDetail} />
}
