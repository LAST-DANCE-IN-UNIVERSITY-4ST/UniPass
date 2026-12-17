"use client"

import { useCallback, useEffect, useState } from "react"
import { App, Button, Card, Space, Table, Typography } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { labelRandomSample, listRandomSamples } from "../../../services/aiGuardService"
import type { GuardRandomSample } from "../../../types/aiGuard"
import { FEATURE_LABELS } from "../lib/fraudView"

/**
 * Random cards below the alert threshold, shown so staff can label them 0 or 1. They keep the labels from being only the cards the model
 * already flagged (selection bias). UNI-97 SPECS Q35, Q28.
 */
export function RandomSamplesCard() {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [rows, setRows] = useState<GuardRandomSample[]>([])
  const [loading, setLoading] = useState(true)

  const reload = useCallback(async () => {
    try {
      setRows(await listRandomSamples())
    } catch {
      setRows([])
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void reload()
  }, [reload])

  const label = async (labelId: number, value: 0 | 1) => {
    try {
      await labelRandomSample(labelId, value)
      message.success(t("fraud.sample.saved", { fallback: "Đã ghi nhãn." }))
      await reload()
    } catch (err) {
      message.error(err instanceof ApiError && err.message ? err.message : t("fraud.reviewFailed", { fallback: "Không ghi được quyết định." }))
    }
  }

  if (!loading && rows.length === 0) return null

  return (
    <Card className="border-border shadow-card" title={t("fraud.sample.title", { fallback: "Thẻ lấy ngẫu nhiên để gắn nhãn" })}>
      <Typography.Paragraph type="secondary">
        {t("fraud.sample.help", { fallback: "Thẻ điểm thấp, không có cảnh báo. Cho biết bình thường hay gian lận." })}
      </Typography.Paragraph>
      <Table<GuardRandomSample>
        rowKey="labelId"
        loading={loading}
        dataSource={rows}
        pagination={false}
        size="small"
        columns={[
          { title: t("fraud.sample.card", { fallback: "Thẻ" }), dataIndex: "fareMediumId", ellipsis: true },
          {
            title: t("fraud.sample.signals", { fallback: "Tín hiệu" }),
            render: (_: unknown, row: GuardRandomSample) =>
              Object.entries(row.features)
                .filter(([, value]) => value !== 0)
                .map(([name, value]) => `${FEATURE_LABELS[name] ?? name}: ${value}`)
                .join("; ") || "—",
          },
          {
            title: "",
            render: (_: unknown, row: GuardRandomSample) => (
              <Space>
                <Button size="small" onClick={() => void label(row.labelId, 0)}>{t("fraud.sample.normal", { fallback: "Bình thường" })}</Button>
                <Button size="small" danger onClick={() => void label(row.labelId, 1)}>{t("fraud.sample.fraud", { fallback: "Gian lận" })}</Button>
              </Space>
            ),
          },
        ]}
      />
    </Card>
  )
}
