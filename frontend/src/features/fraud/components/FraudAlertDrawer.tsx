"use client"

import { useEffect, useState } from "react"
import { Alert, Button, Descriptions, Drawer, List, Space, Spin, Tag, Typography, App } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { getFraudAlert, reviewFraudAlert } from "../../../services/fraudAlertService"
import type { FraudAlertDetailDto } from "../../../types/fraud"
import { alertTypeLabel, describeReason, modeLabel, nextStatuses, parseExplanation, rideRoleLabel, severityLabel, statusLabel } from "../lib/fraudView"

type Props = {
  alertId: string | null
  canReview: boolean
  onClose: () => void
  onChanged: () => void
}

/**
 * Why an alert exists: the reasons (not only a score), the evidence rides and the staff decision. The model only lists cards to look at;
 * it never concludes fraud (UNI-97 SPECS Q19, Q21, Q26, Q41; srs-10b UP-AI-04).
 */
export function FraudAlertDrawer({ alertId, canReview, onClose, onChanged }: Props) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [detail, setDetail] = useState<FraudAlertDetailDto | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    if (!alertId) return
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const data = await getFraudAlert(alertId)
        if (!cancelled) setDetail(data)
      } catch (err) {
        if (!cancelled) setError(err instanceof ApiError && err.message ? err.message : t("fraud.loadError", { fallback: "Không tải được cảnh báo." }))
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [alertId, t])

  const decide = async (status: "UNDER_REVIEW" | "CONFIRMED" | "FALSE_POSITIVE" | "DISMISSED") => {
    if (!alertId) return
    setSaving(true)
    try {
      await reviewFraudAlert(alertId, status)
      message.success(t("fraud.reviewSaved", { fallback: "Đã ghi quyết định." }))
      onChanged()
      onClose()
    } catch (err) {
      message.error(err instanceof ApiError && err.message ? err.message : t("fraud.reviewFailed", { fallback: "Không ghi được quyết định." }))
    } finally {
      setSaving(false)
    }
  }

  const explanation = detail ? parseExplanation(detail.explanation) : {}
  const reasons = explanation.reasons ?? []
  const choices = detail ? nextStatuses(detail.status) : []
  const labels: Record<string, string> = {
    UNDER_REVIEW: t("fraud.action.underReview", { fallback: "Đang xem xét" }),
    CONFIRMED: t("fraud.action.confirm", { fallback: "Xác nhận gian lận" }),
    FALSE_POSITIVE: t("fraud.action.falsePositive", { fallback: "Báo nhầm" }),
    DISMISSED: t("fraud.action.dismiss", { fallback: "Bỏ qua" }),
  }

  return (
    <Drawer open={alertId !== null} onClose={onClose} size="large" title={t("fraud.drawer.title", { fallback: "Chi tiết cảnh báo" })}>
      <Spin spinning={loading}>
        {error ? <Alert type="error" showIcon title={error} /> : null}
        {detail ? (
          <Space orientation="vertical" size="middle" className="w-full">
            <Alert
              type="info"
              showIcon
              title={t("fraud.notVerified", { fallback: "Chưa xác minh gian lận. Hệ thống không khóa thẻ, không tính tiền." })}
            />
            <Descriptions column={1} size="small" bordered>
              <Descriptions.Item label={t("fraud.type", { fallback: "Loại" })}><Tag>{alertTypeLabel(detail.alertType)}</Tag></Descriptions.Item>
              <Descriptions.Item label={t("fraud.mode", { fallback: "Phương tiện" })}>{modeLabel(detail.modeId)}</Descriptions.Item>
              <Descriptions.Item label={t("fraud.severity", { fallback: "Mức" })}>{severityLabel(detail.severity)}</Descriptions.Item>
              <Descriptions.Item label={t("fraud.status", { fallback: "Trạng thái" })}>{statusLabel(detail.status)}</Descriptions.Item>
              <Descriptions.Item label={t("fraud.score", { fallback: "Điểm rủi ro" })}>
                {detail.riskScore}
                <Typography.Text type="secondary"> {t("fraud.scoreNote", { fallback: "(không phải xác suất gian lận)" })}</Typography.Text>
              </Descriptions.Item>
              <Descriptions.Item label={t("fraud.createdAt", { fallback: "Thời điểm" })}>{new Date(detail.createdAt).toLocaleString("vi-VN")}</Descriptions.Item>
              {explanation.modelVersion ? <Descriptions.Item label={t("fraud.modelVersion", { fallback: "Phiên bản model" })}>{explanation.modelVersion}</Descriptions.Item> : null}
            </Descriptions>

            <div>
              <Typography.Title level={5}>{t("fraud.reasons", { fallback: "Vì sao thẻ này được đưa vào danh sách" })}</Typography.Title>
              {reasons.length > 0 ? (
                <List size="small" bordered dataSource={reasons} renderItem={(reason) => <List.Item>{describeReason(reason)}</List.Item>} />
              ) : (
                <Typography.Text type="secondary">{t("fraud.noReasons", { fallback: "Không có lý do chi tiết cho cảnh báo này." })}</Typography.Text>
              )}
            </div>

            <div>
              <Typography.Title level={5}>{t("fraud.evidenceRides", { fallback: "Các chuyến bằng chứng" })}</Typography.Title>
              <List
                size="small"
                bordered
                locale={{ emptyText: t("fraud.noRides", { fallback: "Cảnh báo này không gắn chuyến nào." }) }}
                dataSource={detail.rides}
                renderItem={(ride) => (
                  <List.Item>
                    {t("fraud.ride", { fallback: "Chuyến" })} #{ride.rideId} · {ride.rideBusinessDate} · <Tag>{rideRoleLabel(ride.roleInAlert)}</Tag>
                  </List.Item>
                )}
              />
            </div>

            {canReview && choices.length > 0 ? (
              <Space wrap>
                {choices.map((status) => (
                  <Button key={status} type={status === "CONFIRMED" ? "primary" : "default"} danger={status === "CONFIRMED"} loading={saving} onClick={() => void decide(status)}>
                    {labels[status]}
                  </Button>
                ))}
              </Space>
            ) : null}
          </Space>
        ) : null}
      </Spin>
    </Drawer>
  )
}
