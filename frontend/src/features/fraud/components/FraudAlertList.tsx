"use client"

import { useEffect, useState } from "react"
import { AlertOutlined } from "@ant-design/icons"
import { Alert, Button, Card, Popconfirm, Segmented, Space, Spin, Table, Tag, Typography, App } from "antd"
import type { TablePaginationConfig } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { dismissFraudAlerts, listFraudAlerts } from "../../../services/fraudAlertService"
import { useAuthStore } from "../../../stores/authStore"
import type { FraudAlertDto, FraudAlertStatus } from "../../../types/fraud"
import { FraudAlertDrawer } from "./FraudAlertDrawer"
import { listReasonPhrases, renderPhrase } from "../lib/fraudExplain"
import { alertTypeLabel, modeLabel, parseExplanation, severityLabel, statusLabel } from "../lib/fraudView"
import { RandomSamplesCard } from "./RandomSamplesCard"

export function FraudAlertList() {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const user = useAuthStore((s) => s.user)
  const canReview = Boolean(user?.permissions?.includes("AI:FRAUD_REVIEW"))
  const [statusFilter, setStatusFilter] = useState<FraudAlertStatus | "ALL">("NEW")
  const [selectedIds, setSelectedIds] = useState<string[]>([])
  const [openId, setOpenId] = useState<string | null>(null)
  const [reloadKey, setReloadKey] = useState(0)
  const [rows, setRows] = useState<FraudAlertDto[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)
  const [total, setTotal] = useState(0)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const data = await listFraudAlerts(page, pageSize, statusFilter === "ALL" ? undefined : statusFilter)
        if (!cancelled) {
          setRows(data.items)
          setTotal(data.totalElements)
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof ApiError
              ? err.message
              : t("fraud.loadError", { fallback: "Không tải được cảnh báo." }),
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
  }, [t, page, pageSize, statusFilter, reloadKey])

  const onTableChange = (pagination: TablePaginationConfig) => {
    const nextSize = pagination.pageSize ?? pageSize
    const nextPage = Math.max((pagination.current ?? 1) - 1, 0)
    setPageSize(nextSize)
    setPage(nextPage)
  }

  const dismissSelected = async () => {
    try {
      await dismissFraudAlerts(selectedIds)
      message.success(t("fraud.dismissed", { fallback: "Đã bỏ qua các cảnh báo đã chọn." }))
      setSelectedIds([])
      setReloadKey((key) => key + 1)
    } catch (err) {
      message.error(err instanceof ApiError && err.message ? err.message : t("fraud.reviewFailed", { fallback: "Không ghi được quyết định." }))
    }
  }

  return (
    <div className="flex w-full flex-col gap-4">
      <PageHero
        icon={AlertOutlined}
        title={t("fraud.title", { fallback: "Cảnh báo gian lận" })}
        subtitle={t("fraud.subtitle", { fallback: "Danh sách thẻ cần xem do AI Guard xếp hạng. Chưa xác minh gian lận: nhân viên quyết định." })}
      />

      {error ? <Alert type="error" showIcon message={error} /> : null}

      <Card className="border-border shadow-card">
        <Space className="mb-3 w-full justify-between" wrap>
          <Segmented<FraudAlertStatus | "ALL">
            value={statusFilter}
            onChange={(value) => {
              setStatusFilter(value)
              setPage(0)
              setSelectedIds([])
            }}
            options={[
              { value: "NEW", label: t("fraud.filter.new", { fallback: "Mới" }) },
              { value: "UNDER_REVIEW", label: t("fraud.filter.underReview", { fallback: "Đang xem" }) },
              { value: "CONFIRMED", label: t("fraud.filter.confirmed", { fallback: "Đã xác nhận" }) },
              { value: "FALSE_POSITIVE", label: t("fraud.filter.falsePositive", { fallback: "Báo nhầm" }) },
              { value: "DISMISSED", label: t("fraud.filter.dismissed", { fallback: "Đã bỏ qua" }) },
              { value: "ALL", label: t("fraud.filter.all", { fallback: "Tất cả" }) },
            ]}
          />
          {canReview && selectedIds.length > 0 ? (
            <Popconfirm
              title={t("fraud.dismissConfirm", { fallback: "Bỏ qua các cảnh báo đã chọn?" })}
              onConfirm={() => void dismissSelected()}
            >
              <Button>{t("fraud.dismissSelected", { fallback: "Bỏ qua đã chọn" })} ({selectedIds.length})</Button>
            </Popconfirm>
          ) : null}
        </Space>
        <Spin spinning={loading}>
          <Table<FraudAlertDto>
            rowKey="fraudAlertId"
            dataSource={rows}
            onChange={onTableChange}
            rowSelection={
              canReview
                ? {
                    selectedRowKeys: selectedIds,
                    onChange: (keys) => setSelectedIds(keys.map(String)),
                    getCheckboxProps: (row) => ({ disabled: row.status !== "NEW" && row.status !== "UNDER_REVIEW" }),
                  }
                : undefined
            }
            onRow={(row) => ({ onClick: () => setOpenId(row.fraudAlertId), style: { cursor: "pointer" } })}
            pagination={{
              current: page + 1,
              pageSize,
              total,
              showSizeChanger: true,
            }}
            locale={{ emptyText: t("fraud.empty", { fallback: "Chưa có cảnh báo." }) }}
            columns={[
              {
                title: t("fraud.type", { fallback: "Loại" }),
                dataIndex: "alertType",
                render: (value: string) => <Tag>{alertTypeLabel(value)}</Tag>,
              },
              {
                title: t("fraud.mode", { fallback: "Phương tiện" }),
                dataIndex: "modeId",
                render: (value: number | null) => modeLabel(value),
              },
              {
                title: t("fraud.reasonShort", { fallback: "Vì sao có trong danh sách" }),
                key: "reason",
                render: (_value: unknown, row: FraudAlertDto) => (
                  <Typography.Paragraph className="!mb-0 max-w-md" ellipsis={{ rows: 3 }}>
                    {listReasonPhrases(parseExplanation(row.explanation), row.alertType)
                      .map((line) => renderPhrase(t, line))
                      .join(" ")}
                  </Typography.Paragraph>
                ),
              },
              {
                title: t("fraud.severity", { fallback: "Mức" }),
                dataIndex: "severity",
                render: (value: string) => severityLabel(value),
              },
              {
                title: t("fraud.status", { fallback: "Trạng thái" }),
                dataIndex: "status",
                render: (value: string) => statusLabel(value),
              },
              {
                title: t("fraud.createdAt", { fallback: "Thời điểm" }),
                dataIndex: "createdAt",
                render: (value: string) => new Date(value).toLocaleString("vi-VN"),
              },
              {
                title: t("fraud.score", { fallback: "Điểm rủi ro" }),
                dataIndex: "riskScore",
                render: (value: number) => Number(value).toFixed(4),
              },
            ]}
          />
        </Spin>
      </Card>
      {canReview ? <RandomSamplesCard /> : null}

      <FraudAlertDrawer
        alertId={openId}
        canReview={canReview}
        onClose={() => setOpenId(null)}
        onChanged={() => setReloadKey((key) => key + 1)}
      />
    </div>
  )
}
