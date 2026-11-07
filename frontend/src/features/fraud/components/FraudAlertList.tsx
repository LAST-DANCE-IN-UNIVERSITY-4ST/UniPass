"use client"

import { useEffect, useState } from "react"
import { AlertOutlined } from "@ant-design/icons"
import { Alert, Card, Spin, Table, Tag } from "antd"
import type { TablePaginationConfig } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { listFraudAlerts } from "../../../services/fraudAlertService"
import type { FraudAlertDto } from "../../../types/fraud"

export function FraudAlertList() {
  const { t } = useTranslation()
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
        const data = await listFraudAlerts(page, pageSize)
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
  }, [t, page, pageSize])

  const onTableChange = (pagination: TablePaginationConfig) => {
    const nextSize = pagination.pageSize ?? pageSize
    const nextPage = Math.max((pagination.current ?? 1) - 1, 0)
    setPageSize(nextSize)
    setPage(nextPage)
  }

  return (
    <div className="flex w-full flex-col gap-4">
      <PageHero
        icon={AlertOutlined}
        title={t("fraud.title", { fallback: "Cảnh báo gian lận" })}
        subtitle={t("fraud.subtitle", { fallback: "Danh sách tín hiệu từ quy tắc thời gian di chuyển bất khả thi." })}
      />

      {error ? <Alert type="error" showIcon message={error} /> : null}

      <Card className="border-border shadow-card">
        <Spin spinning={loading}>
          <Table<FraudAlertDto>
            rowKey="fraudAlertId"
            dataSource={rows}
            onChange={onTableChange}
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
                render: (value: string) => <Tag>{value}</Tag>,
              },
              {
                title: t("fraud.severity", { fallback: "Mức" }),
                dataIndex: "severity",
              },
              {
                title: t("fraud.status", { fallback: "Trạng thái" }),
                dataIndex: "status",
              },
              {
                title: t("fraud.createdAt", { fallback: "Thời điểm" }),
                dataIndex: "createdAt",
                render: (value: string) => new Date(value).toLocaleString("vi-VN"),
              },
              {
                title: t("fraud.explanation", { fallback: "Giải thích" }),
                dataIndex: "explanation",
                ellipsis: true,
              },
            ]}
          />
        </Spin>
      </Card>
    </div>
  )
}
