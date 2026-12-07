"use client"

import { useEffect, useState } from "react"
import { Alert, Button, Descriptions, Drawer, List, Space, Spin, Table, Tag, Timeline, Typography, App } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { getFraudAlert, reviewFraudAlert } from "../../../services/fraudAlertService"
import type { FraudAlertDetailDto } from "../../../types/fraud"
import { RouteMap } from "../../gate/components/RouteMap"
import {
  FEATURE_HINT_FALLBACK,
  renderPhrase,
  ridePhrase,
  rulePhrase,
  tapPhrase,
  whyPhrases,
} from "../lib/fraudExplain"
import {
  alertTypeLabel,
  featureRows,
  fraudMapStops,
  mediumTypeLabel,
  modeLabel,
  nextStatuses,
  parseExplanation,
  scoreTypeLabel,
  severityLabel,
  statusLabel,
} from "../lib/fraudView"

type Props = {
  alertId: string | null
  canReview: boolean
  onClose: () => void
  onChanged: () => void
}

function when(value: string | null | undefined): string {
  if (!value) return "—"
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString("vi-VN")
}

/**
 * Why an alert exists: reasons, the seven features, the tap timeline and the two stops on a map.
 * The model only lists cards to look at; it never concludes fraud (UNI-97 Q19, Q21, Q22, Q26; de-xuat §8).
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
  const why = detail ? whyPhrases(explanation, detail.alertType) : []
  const rule = rulePhrase(explanation.rule)
  const features = featureRows(explanation.features)
  const choices = detail ? nextStatuses(detail.status) : []
  const labels: Record<string, string> = {
    UNDER_REVIEW: t("fraud.action.underReview", { fallback: "Đang xem xét" }),
    CONFIRMED: t("fraud.action.confirm", { fallback: "Xác nhận gian lận" }),
    FALSE_POSITIVE: t("fraud.action.falsePositive", { fallback: "Báo nhầm" }),
    DISMISSED: t("fraud.action.dismiss", { fallback: "Bỏ qua" }),
  }
  const mapStops = detail ? fraudMapStops(detail.taps ?? [], detail.rides ?? []) : []
  const mapMode = detail?.modeId === 2 ? "metro" : "bus"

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
              <Descriptions.Item label={t("fraud.operator", { fallback: "Đơn vị xử lý" })}>{detail.organizationName ?? "—"}</Descriptions.Item>
              <Descriptions.Item label={t("fraud.medium", { fallback: "Thẻ" })}>
                {mediumTypeLabel(detail.mediumType)}
                {detail.fareMediumId ? <Typography.Text type="secondary"> · {detail.fareMediumId}</Typography.Text> : null}
              </Descriptions.Item>
              <Descriptions.Item label={t("fraud.severity", { fallback: "Mức" })}>{severityLabel(detail.severity)}</Descriptions.Item>
              <Descriptions.Item label={t("fraud.status", { fallback: "Trạng thái" })}>{statusLabel(detail.status)}</Descriptions.Item>
              <Descriptions.Item label={t("fraud.score", { fallback: "Điểm rủi ro" })}>
                {detail.riskScore}
                <Typography.Text type="secondary"> {t("fraud.scoreNote", { fallback: "(không phải xác suất gian lận)" })}</Typography.Text>
              </Descriptions.Item>
              <Descriptions.Item label={t("fraud.scoreType", { fallback: "Cách tính điểm" })}>{scoreTypeLabel(explanation.scoreType)}</Descriptions.Item>
              {explanation.threshold != null ? (
                <Descriptions.Item label={t("fraud.threshold", { fallback: "Ngưỡng cảnh báo" })}>{explanation.threshold}</Descriptions.Item>
              ) : null}
              {explanation.modelVersion ? <Descriptions.Item label={t("fraud.modelVersion", { fallback: "Phiên bản model" })}>{explanation.modelVersion}</Descriptions.Item> : null}
              {rule ? (
                <Descriptions.Item label={t("fraud.rule", { fallback: "Quy tắc" })}>
                  {renderPhrase(t, rule)}
                  {explanation.ruleVersion ? ` · ${explanation.ruleVersion}` : ""}
                </Descriptions.Item>
              ) : null}
              <Descriptions.Item label={t("fraud.scoredAt", { fallback: "Thời điểm chấm" })}>{when(explanation.asOf ?? detail.createdAt)}</Descriptions.Item>
              <Descriptions.Item label={t("fraud.createdAt", { fallback: "Thời điểm ghi" })}>{when(detail.createdAt)}</Descriptions.Item>
              {detail.reviewedAt ? (
                <Descriptions.Item label={t("fraud.reviewedAt", { fallback: "Đã duyệt lúc" })}>{when(detail.reviewedAt)}</Descriptions.Item>
              ) : null}
            </Descriptions>

            <div>
              <Typography.Title level={5}>{t("fraud.reasons", { fallback: "Vì sao thẻ này được đưa vào danh sách" })}</Typography.Title>
              <List
                size="small"
                bordered
                dataSource={why}
                renderItem={(line, index) => <List.Item key={`${line.key}-${index}`}>{renderPhrase(t, line)}</List.Item>}
              />
            </div>

            {features.length > 0 ? (
              <div>
                <Typography.Title level={5}>{t("fraud.features", { fallback: "Bảy số đo trong 24 giờ" })}</Typography.Title>
                <Typography.Paragraph type="secondary" className="!mb-2">
                  {t("fraud.featuresHint", { fallback: "Các số đo của chính thẻ này trong 24 giờ trước lúc chấm. Cột bên phải nói số đó nghĩa là gì." })}
                </Typography.Paragraph>
                <Table
                  size="small"
                  pagination={false}
                  rowKey="key"
                  dataSource={features}
                  columns={[
                    { title: t("fraud.feature", { fallback: "Số đo" }), dataIndex: "label" },
                    {
                      title: t("fraud.featureValue", { fallback: "Giá trị" }),
                      dataIndex: "text",
                      render: (text: string, row: { missingPair: boolean }) =>
                        row.missingPair ? `${text} · ${t("fraud.noTapPair", { fallback: "không có hai lần quẹt để đo" })}` : text,
                    },
                    {
                      title: t("fraud.featureMeaning", { fallback: "Số này nói gì" }),
                      dataIndex: "key",
                      render: (key: string) => t(`fraud.featureHint.${key}`, { fallback: FEATURE_HINT_FALLBACK[key] ?? key }),
                    },
                  ]}
                />
              </div>
            ) : null}

            <div>
              <Typography.Title level={5}>{t("fraud.timeline", { fallback: "Dòng thời gian các lần quẹt" })}</Typography.Title>
              <Typography.Paragraph type="secondary" className="!mb-2">
                {t("fraud.timelineHint", {
                  fallback: "Mỗi dòng là một lần quẹt của thẻ trong 24 giờ trước lúc ghi cảnh báo: lúc nào, lên hay xuống, ở đâu, tuyến nào, thiết bị nào, và cổng cho qua hay từ chối.",
                })}
              </Typography.Paragraph>
              {(detail.taps ?? []).length > 0 ? (
                <Timeline items={(detail.taps ?? []).map((tap) => ({ content: renderPhrase(t, tapPhrase(tap)) }))} />
              ) : (
                <Typography.Text type="secondary">{t("fraud.noTaps", { fallback: "Không có lần quẹt nào trong 24 giờ trước lúc ghi cảnh báo." })}</Typography.Text>
              )}
            </div>

            <div>
              <Typography.Title level={5}>{t("fraud.map", { fallback: "Bản đồ các điểm quẹt" })}</Typography.Title>
              <Typography.Paragraph type="secondary" className="!mb-2">
                {t("fraud.mapHint", {
                  fallback: "Điểm đầu là lần quẹt sớm nhất có tọa độ, điểm cuối là lần quẹt muộn nhất. Đường nối chỉ để nhìn thứ tự, không phải đường đi thật.",
                })}
              </Typography.Paragraph>
              {mapStops.length > 0 ? (
                <RouteMap
                  stops={mapStops}
                  mode={mapMode}
                  drawLine={mapStops.length > 1}
                  frameClassName="h-72"
                  wheelZoom
                  ariaLabel={t("fraud.map", { fallback: "Bản đồ các điểm quẹt" })}
                />
              ) : (
                <Typography.Text type="secondary">
                  {t("fraud.noMap", { fallback: "Không có tọa độ điểm dừng nên không vẽ được bản đồ. Tên điểm dừng vẫn nằm trong dòng thời gian và các chuyến đi." })}
                </Typography.Text>
              )}
            </div>

            <div>
              <Typography.Title level={5}>{t("fraud.evidenceRides", { fallback: "Các chuyến đi gắn với cảnh báo" })}</Typography.Title>
              <Typography.Paragraph type="secondary" className="!mb-2">
                {t("fraud.ridesHint", { fallback: "Mỗi dòng nói chuyến này gắn với cảnh báo để làm gì, đi tuyến nào, lên xuống ở đâu và dài bao nhiêu mét." })}
              </Typography.Paragraph>
              <List
                size="small"
                bordered
                locale={{ emptyText: t("fraud.noRides", { fallback: "Không gắn chuyến đi nào. Hãy đọc lý do ở trên và dòng thời gian các lần quẹt." }) }}
                dataSource={detail.rides ?? []}
                renderItem={(ride) => <List.Item>{renderPhrase(t, ridePhrase(ride))}</List.Item>}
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

