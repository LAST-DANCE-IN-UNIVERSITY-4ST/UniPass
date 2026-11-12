"use client"

import { useCallback, useEffect, useMemo, useRef, useState } from "react"
import { Alert, App, Button, Card, Descriptions, Form, Input, Modal, Select, Space, Table, Typography } from "antd"
import type { ColumnsType } from "antd/es/table"
import { CheckOutlined, CloseOutlined, EyeOutlined } from "@ant-design/icons"
import { AuthenticatedEvidenceImages } from "../../../components/review/AuthenticatedEvidenceImages"
import type { EvidenceImageItem } from "../../../components/review/useEvidenceImageSources"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError, apiBasePath, ensureCsrfToken } from "../../../lib/api/apiClient"
import { useNotificationStore } from "../../../stores/notificationStore"
import {
  approveEntitlement,
  listReviewEntitlements,
  rejectEntitlement,
} from "../../../services/entitlementService"
import type { EntitlementApplicationDto } from "../../../types/entitlement"

export function EntitlementReviewPanel() {
  const { t } = useTranslation()
  const { message: toast } = App.useApp()
  const [statusFilter, setStatusFilter] = useState<string>("PENDING")
  const [rows, setRows] = useState<EntitlementApplicationDto[]>([])
  const [loading, setLoading] = useState(true)
  const [actingId, setActingId] = useState<string | null>(null)
  const [message, setMessage] = useState<{ type: "success" | "error"; text: string } | null>(null)
  const [detailRow, setDetailRow] = useState<EntitlementApplicationDto | null>(null)
  const [rejectRow, setRejectRow] = useState<EntitlementApplicationDto | null>(null)
  const [rejectForm] = Form.useForm<{ reason: string }>()
  const liveTick = useNotificationStore((s) => s.liveTick)
  const prevRowCountRef = useRef<number | null>(null)

  const reload = useCallback(async (opts?: { soft?: boolean }) => {
    if (!opts?.soft) setMessage(null)
    try {
      const data = await listReviewEntitlements(statusFilter || undefined)
      setRows(data)
      prevRowCountRef.current = data.length
      return data
    } catch (err) {
      if (!opts?.soft) {
        setMessage({
          type: "error",
          text:
            err instanceof ApiError
              ? err.message
              : t("entitlement.reviewLoadError", { fallback: "Không tải được danh sách hồ sơ." }),
        })
      }
      return null
    }
  }, [statusFilter, t])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const data = await listReviewEntitlements(statusFilter || undefined)
        if (!cancelled) {
          setRows(data)
          prevRowCountRef.current = data.length
        }
      } catch (err) {
        if (!cancelled) {
          setMessage({
            type: "error",
            text:
              err instanceof ApiError
                ? err.message
                : t("entitlement.reviewLoadError", { fallback: "Không tải được danh sách hồ sơ." }),
          })
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [statusFilter, t])

  // Passenger submit → ENTITLEMENT:REVIEW notification SSE → bump liveTick → refresh table without reload.
  const reloadRef = useRef(reload)
  reloadRef.current = reload
  useEffect(() => {
    if (liveTick <= 0) return
    let cancelled = false
    ;(async () => {
      const prev = prevRowCountRef.current
      const data = await reloadRef.current({ soft: true })
      if (cancelled || data == null) return
      if (prev != null && data.length > prev && statusFilter === "PENDING") {
        toast.info(
          t("entitlement.reviewLiveNew", {
            fallback: "Có hồ sơ miễn giảm mới — danh sách đã cập nhật.",
          }),
        )
      }
    })()
    return () => {
      cancelled = true
    }
  }, [liveTick, statusFilter, t, toast])

  const passengerLabel = (row: EntitlementApplicationDto) =>
    row.passengerFullName?.trim() || t("entitlement.passengerFallback", { fallback: "không rõ tên" })

  const entitlementLabel = useCallback(
    (code: string) => t(`entitlement.code.${code}`, { fallback: code }),
    [t],
  )

  const hasEvidence = (row: EntitlementApplicationDto) => (row.evidenceFiles?.length ?? 0) > 0

  const evidenceDownloadUrl = (row: EntitlementApplicationDto, evidenceId: number) =>
    `${apiBasePath()}/entitlements/${row.passengerEntitlementId}/evidence/${evidenceId}/download`

  const detailImages = useMemo<EvidenceImageItem[]>(() => {
    if (!detailRow) return []
    return (detailRow.evidenceFiles ?? []).map((f, i) => ({
      url: evidenceDownloadUrl(detailRow, f.evidenceId),
      signed: true,
      label: `${t("entitlement.evidence", { fallback: "Minh chứng" })} ${i + 1} (${f.documentType})`,
    }))
  }, [detailRow, t])

  const openDetail = async (row: EntitlementApplicationDto) => {
    if (hasEvidence(row)) {
      await ensureCsrfToken()
    }
    setDetailRow(row)
  }

  const onApprove = async (row: EntitlementApplicationDto) => {
    setActingId(row.passengerEntitlementId)
    try {
      await approveEntitlement(row.passengerEntitlementId)
      toast.success(
        t("entitlement.approveSuccess", {
          name: passengerLabel(row),
          fallback: "Đã duyệt minh chứng cho KH {{name}}.",
        }),
      )
      await reload()
    } catch (err) {
      toast.error(
        err instanceof ApiError ? err.message : t("entitlement.approveError", { fallback: "Duyệt thất bại." }),
      )
    } finally {
      setActingId(null)
    }
  }

  const openReject = (row: EntitlementApplicationDto) => {
    rejectForm.resetFields()
    setRejectRow(row)
  }

  const submitReject = async () => {
    if (!rejectRow) return
    try {
      const { reason } = await rejectForm.validateFields()
      const trimmed = reason.trim()
      setActingId(rejectRow.passengerEntitlementId)
      await rejectEntitlement(rejectRow.passengerEntitlementId, trimmed)
      toast.success(
        t("entitlement.rejectSuccess", {
          name: passengerLabel(rejectRow),
          fallback: "Đã từ chối minh chứng của KH {{name}}.",
        }),
      )
      setRejectRow(null)
      await reload()
    } catch (err) {
      if (err && typeof err === "object" && "errorFields" in err) return
      toast.error(
        err instanceof ApiError ? err.message : t("entitlement.rejectError", { fallback: "Từ chối thất bại." }),
      )
    } finally {
      setActingId(null)
    }
  }

  const columns: ColumnsType<EntitlementApplicationDto> = [
    {
      title: t("entitlement.passenger", { fallback: "Hành khách" }),
      key: "passenger",
      render: (_, row) => (
        <div className="min-w-[10rem] space-y-0.5">
          <div className="font-medium text-text">{passengerLabel(row)}</div>
          {row.issuerReference ? (
            <div className="text-xs text-text-muted">
              {t("entitlement.refShort", { fallback: "Mã / số giấy" })}: {row.issuerReference}
            </div>
          ) : null}
        </div>
      ),
    },
    {
      title: t("entitlement.type", { fallback: "Đối tượng" }),
      dataIndex: "entitlementCode",
      key: "type",
      render: (code: string) => entitlementLabel(code),
    },
    {
      title: t("entitlement.issuer", { fallback: "Nơi cấp / trường" }),
      dataIndex: "issuerName",
      key: "issuer",
      render: (value: string | null | undefined) => value?.trim() || "—",
    },
    {
      title: t("entitlement.validFrom", { fallback: "Hiệu lực từ" }),
      dataIndex: "validFrom",
      key: "validFrom",
      render: (value: string) => value || "—",
    },
    {
      title: t("entitlement.sourceChannel", { fallback: "Kênh nộp" }),
      dataIndex: "sourceChannel",
      key: "sourceChannel",
      render: (value: string) => value || "—",
    },
    {
      title: t("entitlement.status", { fallback: "Trạng thái" }),
      dataIndex: "approvalStatus",
      key: "status",
      render: (status: string) => <ReviewStatusTag status={status} />,
    },
    {
      title: t("entitlement.actions", { fallback: "Thao tác" }),
      key: "actions",
      width: 160,
      render: (_, row) => (
        <Space size="small" wrap>
          <Button
            type="text"
            size="small"
            icon={<EyeOutlined />}
            aria-label={t("entitlement.viewDetail", { fallback: "Xem chi tiết & ảnh" })}
            title={t("entitlement.viewDetail", { fallback: "Xem chi tiết & ảnh" })}
            onClick={() => void openDetail(row)}
          />
          {row.approvalStatus === "PENDING" ? (
            <>
              <Button
                type="primary"
                size="small"
                icon={<CheckOutlined />}
                loading={actingId === row.passengerEntitlementId}
                onClick={() => void onApprove(row)}
              >
                {t("entitlement.approve", { fallback: "Duyệt" })}
              </Button>
              <Button
                danger
                size="small"
                icon={<CloseOutlined />}
                loading={actingId === row.passengerEntitlementId}
                onClick={() => openReject(row)}
              >
                {t("entitlement.reject", { fallback: "Từ chối" })}
              </Button>
            </>
          ) : null}
        </Space>
      ),
    },
  ]

  return (
    <div className="space-y-4">
      <Typography.Paragraph className="!mb-0 text-sm text-text-muted">
        {t("entitlement.reviewHint", {
          fallback: "Xem thông tin và ảnh minh chứng, rồi duyệt hoặc từ chối hồ sơ chờ xử lý.",
        })}
      </Typography.Paragraph>
      <Select
        className="min-w-[12rem]"
        value={statusFilter}
        onChange={setStatusFilter}
        options={[
          { value: "PENDING", label: "PENDING" },
          { value: "APPROVED", label: "APPROVED" },
          { value: "REJECTED", label: "REJECTED" },
          { value: "", label: t("entitlement.filterAll", { fallback: "Tất cả" }) },
        ]}
      />
      {message ? <Alert type={message.type} showIcon message={message.text} /> : null}
      <Card className="rounded-lg border-border bg-surface">
        <Table
          rowKey="passengerEntitlementId"
          loading={loading}
          columns={columns}
          dataSource={rows}
          pagination={{ pageSize: 10 }}
          scroll={{ x: true }}
        />
      </Card>

      <Modal
        open={Boolean(detailRow)}
        title={t("entitlement.passengerDetailTitle", { fallback: "Chi tiết khách hàng / hồ sơ" })}
        footer={null}
        onCancel={() => setDetailRow(null)}
        width={720}
        destroyOnHidden
      >
        {detailRow ? (
          <>
            <Descriptions
              column={1}
              bordered
              size="small"
              styles={{ label: { width: "11rem", fontWeight: 500 } }}
            >
              <Descriptions.Item label={t("entitlement.fullName", { fallback: "Họ và tên" })}>
                {passengerLabel(detailRow)}
              </Descriptions.Item>
              <Descriptions.Item label={t("entitlement.type", { fallback: "Đối tượng" })}>
                {entitlementLabel(detailRow.entitlementCode)}
              </Descriptions.Item>
              <Descriptions.Item label={t("entitlement.class", { fallback: "Nhóm" })}>
                {detailRow.entitlementClass}
              </Descriptions.Item>
              <Descriptions.Item label={t("entitlement.issuer", { fallback: "Nơi cấp / trường" })}>
                {detailRow.issuerName?.trim() || "—"}
              </Descriptions.Item>
              <Descriptions.Item label={t("entitlement.issuerReference", { fallback: "Mã / số giấy tờ" })}>
                {detailRow.issuerReference?.trim() || "—"}
              </Descriptions.Item>
              <Descriptions.Item label={t("entitlement.documentExpiry", { fallback: "Hạn giấy tờ" })}>
                {detailRow.documentExpiry?.trim() || "—"}
              </Descriptions.Item>
              <Descriptions.Item label={t("entitlement.validFrom", { fallback: "Hiệu lực từ" })}>
                {detailRow.validFrom || "—"}
              </Descriptions.Item>
              <Descriptions.Item label={t("entitlement.validTo", { fallback: "Hiệu lực đến" })}>
                {detailRow.validTo || "—"}
              </Descriptions.Item>
              <Descriptions.Item label={t("entitlement.sourceChannel", { fallback: "Kênh nộp" })}>
                {detailRow.sourceChannel || "—"}
              </Descriptions.Item>
              <Descriptions.Item label={t("entitlement.status", { fallback: "Trạng thái" })}>
                <ReviewStatusTag status={detailRow.approvalStatus} />
              </Descriptions.Item>
              {detailRow.reviewedAt ? (
                <Descriptions.Item label={t("entitlement.reviewedAt", { fallback: "Duyệt lúc" })}>
                  {detailRow.reviewedAt}
                </Descriptions.Item>
              ) : null}
              {detailRow.rejectReason ? (
                <Descriptions.Item label={t("entitlement.rejectReason", { fallback: "Lý do từ chối" })}>
                  {detailRow.rejectReason}
                </Descriptions.Item>
              ) : null}
              <Descriptions.Item label={t("entitlement.passengerId", { fallback: "Mã hành khách" })}>
                <Typography.Text copyable className="text-xs">
                  {detailRow.passengerId}
                </Typography.Text>
              </Descriptions.Item>
              <Descriptions.Item label={t("entitlement.applicationId", { fallback: "Mã hồ sơ" })}>
                <Typography.Text copyable className="text-xs">
                  {detailRow.passengerEntitlementId}
                </Typography.Text>
              </Descriptions.Item>
            </Descriptions>
            {hasEvidence(detailRow) ? <AuthenticatedEvidenceImages images={detailImages} /> : null}
          </>
        ) : null}
      </Modal>

      <Modal
        open={Boolean(rejectRow)}
        title={t("entitlement.rejectModalTitle", { fallback: "Từ chối hồ sơ miễn giảm" })}
        okText={t("entitlement.reject", { fallback: "Từ chối" })}
        cancelText={t("common.cancel", { fallback: "Hủy" })}
        okButtonProps={{ danger: true, loading: actingId === rejectRow?.passengerEntitlementId }}
        onOk={() => void submitReject()}
        onCancel={() => setRejectRow(null)}
        destroyOnHidden
      >
        <Form form={rejectForm} layout="vertical" className="mt-2">
          <Form.Item
            name="reason"
            label={t("entitlement.rejectReason", { fallback: "Lý do từ chối" })}
            rules={[
              {
                required: true,
                whitespace: true,
                message: t("entitlement.rejectReasonRequired", { fallback: "Nhập lý do từ chối." }),
              },
            ]}
          >
            <Input.TextArea rows={4} maxLength={500} showCount />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}
