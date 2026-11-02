"use client"

import { useEffect, useState } from "react"
import { Alert, Card, Spin, Table, Tag, Typography } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { listFraudAlerts } from "../../../services/fraudAlertService"
import type { FraudAlertDto } from "../../../types/fraud"

export function FraudAlertList() {
  const { t } = useTranslation()
  const [rows, setRows] = useState<FraudAlertDto[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const data = await listFraudAlerts()
        if (!cancelled) setRows(data)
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
  }, [t])

  return (
    <div className="mx-auto flex w-full max-w-5xl flex-col gap-4 px-3 py-4 sm:px-0">
      <div>
        <Typography.Title level={3} className="!mb-1 !text-text">
          {t("fraud.title", { fallback: "Cảnh báo gian lận" })}
        </Typography.Title>
        <Typography.Paragraph type="secondary" className="!mb-0">
          {t("fraud.subtitle", { fallback: "Danh sách tín hiệu từ quy tắc thời gian di chuyển bất khả thi." })}
        </Typography.Paragraph>
      </div>

      {error ? <Alert type="error" showIcon message={error} /> : null}

      <Card className="border-border shadow-card">
        <Spin spinning={loading}>
          <Table<FraudAlertDto>
            rowKey="fraudAlertId"
            dataSource={rows}
            pagination={{ pageSize: 10 }}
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
