"use client"

import { useCallback, useEffect, useMemo, useRef, useState } from "react"
import { Alert, App, Button, Descriptions, Form, Input, Modal, Select, Space, Table, Typography } from "antd"
import type { ColumnsType } from "antd/es/table"
import { CheckOutlined, CloseOutlined, EyeOutlined } from "@ant-design/icons"
import { AuthenticatedEvidenceImages } from "../../../components/review/AuthenticatedEvidenceImages"
import type { EvidenceImageItem } from "../../../components/review/useEvidenceImageSources"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { useNotificationStore } from "../../../stores/notificationStore"
import {
  approveIdentity,
  identityPhotoDownloadUrl,
  listIdentityReviews,
  rejectIdentity,
} from "../../../services/identityService"
import type { IdentityReviewDto } from "../../../types/identity"

export function IdentityReviewPanel() {
  const { t } = useTranslation()
  const { message: toast } = App.useApp()
  const [statusFilter, setStatusFilter] = useState<string>("PENDING")
  const [rows, setRows] = useState<IdentityReviewDto[]>([])
  const [loading, setLoading] = useState(true)
  const [actingId, setActingId] = useState<number | null>(null)
  const [message, setMessage] = useState<{ type: "success" | "error"; text: string } | null>(null)
  const [detailRow, setDetailRow] = useState<IdentityReviewDto | null>(null)
  const [rejectRow, setRejectRow] = useState<IdentityReviewDto | null>(null)
  const [rejectForm] = Form.useForm<{ reason: string }>()
  const liveTick = useNotificationStore((s) => s.liveTick)
  const prevRowCountRef = useRef<number | null>(null)

  const reload = useCallback(async (opts?: { soft?: boolean }) => {
    if (!opts?.soft) setMessage(null)
    try {
      const data = await listIdentityReviews(statusFilter || undefined)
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
              : t("identity.reviewLoadError", { fallback: "Không tải được danh sách xác thực." }),
        })
      }
      return null
    }
  }, [statusFilter, t])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const data = await listIdentityReviews(statusFilter || undefined)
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
                : t("identity.reviewLoadError", { fallback: "Không tải được danh sách xác thực." }),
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

  // Passenger submit → IDENTITY:REVIEW notification SSE → bump liveTick → refresh table without reload.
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
          t("identity.reviewLiveNew", {
            fallback: "Có hồ sơ danh tính mới — danh sách đã cập nhật.",
          }),
        )
      }
    })()
    return () => {
      cancelled = true
    }
  }, [liveTick, statusFilter, t, toast])

  const passengerLabel = (row: IdentityReviewDto) =>
    row.passengerFullName?.trim() || t("identity.passengerFallback", { fallback: "không rõ tên" })

  const hasAnyCccd = (row: IdentityReviewDto) => row.hasPhotoFront || row.hasPhotoBack

  const detailImages = useMemo<EvidenceImageItem[]>(() => {
    if (!detailRow) return []
    const images: EvidenceImageItem[] = []
    if (detailRow.hasPhotoFront) {
      images.push({
        url: identityPhotoDownloadUrl(detailRow.passengerIdentityId, "front"),
        label: t("identity.photoFront", { fallback: "Ảnh CCCD mặt trước" }),
      })
    }
    if (detailRow.hasPhotoBack) {
      images.push({
        url: identityPhotoDownloadUrl(detailRow.passengerIdentityId, "back"),
        label: t("identity.photoBack", { fallback: "Ảnh CCCD mặt sau" }),
      })
    }
    return images
  }, [detailRow, t])

  const onApprove = async (row: IdentityReviewDto) => {
    setActingId(row.passengerIdentityId)
    try {
      await approveIdentity(row.passengerIdentityId)
      toast.success(
        t("identity.approveSuccess", {
          name: passengerLabel(row),
          fallback: "Đã duyệt xác thực danh tính cho KH {{name}}.",
        }),
      )
      await reload()
    } catch (err) {
      toast.error(
        err instanceof ApiError ? err.message : t("identity.approveError", { fallback: "Duyệt thất bại." }),
      )
    } finally {
      setActingId(null)
    }
  }

  const openReject = (row: IdentityReviewDto) => {
    rejectForm.resetFields()
    setRejectRow(row)
  }

  const submitReject = async () => {
    if (!rejectRow) return
    try {
      const { reason } = await rejectForm.validateFields()
      const trimmed = reason.trim()
      setActingId(rejectRow.passengerIdentityId)
      await rejectIdentity(rejectRow.passengerIdentityId, trimmed)
      toast.success(
        t("identity.rejectSuccess", {
          name: passengerLabel(rejectRow),
          fallback: "Đã từ chối xác thực danh tính của KH {{name}}.",
        }),
      )
      setRejectRow(null)
      await reload()
    } catch (err) {
      if (err && typeof err === "object" && "errorFields" in err) return
      toast.error(
        err instanceof ApiError ? err.message : t("identity.rejectError", { fallback: "Từ chối thất bại." }),
      )
    } finally {
      setActingId(null)
    }
  }

  const columns: ColumnsType<IdentityReviewDto> = [
    {
      title: t("identity.passenger", { fallback: "Hành khách" }),
      key: "passenger",
      render: (_, row) => (
        <div className="min-w-[10rem] space-y-0.5">
          <div className="font-medium text-text">{passengerLabel(row)}</div>
          <div className="text-xs text-text-muted">
            {t("identity.last4", { fallback: "CCCD ····" })}
            {row.idNumberLast4}
          </div>
          <div className="text-xs text-text-muted">
            {row.identityType} · {row.verificationLevel}
          </div>
        </div>
      ),
    },
    {
      title: t("identity.idNumber", { fallback: "Số CCCD" }),
      key: "last4",
      render: (_, row) => `····${row.idNumberLast4}`,
    },
    {
      title: t("identity.identityType", { fallback: "Loại giấy tờ" }),
      dataIndex: "identityType",
      key: "identityType",
    },
    {
      title: t("identity.verificationLevel", { fallback: "Mức xác thực" }),
      dataIndex: "verificationLevel",
      key: "verificationLevel",
    },
    {
      title: t("identity.status", { fallback: "Trạng thái" }),
      dataIndex: "reviewStatus",
      key: "status",
      render: (status: string) => <ReviewStatusTag status={status} />,
    },
    {
      title: t("identity.actions", { fallback: "Thao tác" }),
      key: "actions",
      width: 160,
      render: (_, row) => (
        <Space size="small" wrap>
          <Button
            type="text"
            size="small"
            icon={<EyeOutlined />}
            aria-label={t("identity.viewDetail", { fallback: "Xem chi tiết & ảnh" })}
            title={t("identity.viewDetail", { fallback: "Xem chi tiết & ảnh" })}
            onClick={() => setDetailRow(row)}
          />
          {row.reviewStatus === "PENDING" ? (
            <>
              <Button
                type="primary"
                size="small"
                icon={<CheckOutlined />}
                loading={actingId === row.passengerIdentityId}
                onClick={() => void onApprove(row)}
              >
                {t("identity.approve", { fallback: "Duyệt" })}
              </Button>
              <Button
                danger
                size="small"
                icon={<CloseOutlined />}
                loading={actingId === row.passengerIdentityId}
                onClick={() => openReject(row)}
              >
                {t("identity.reject", { fallback: "Từ chối" })}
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
        {t("identity.reviewHint", {
          fallback: "Xem ảnh CCCD mặt trước/sau và duyệt hoặc từ chối. Duyệt sẽ gán COUNTER_VERIFIED.",
        })}
      </Typography.Paragraph>
      <Select
        className="min-w-[180px]"
        value={statusFilter}
        onChange={(v) => {
          setLoading(true)
          setStatusFilter(v)
        }}
        options={[
          { value: "PENDING", label: "PENDING" },
          { value: "APPROVED", label: "APPROVED" },
          { value: "REJECTED", label: "REJECTED" },
          { value: "", label: t("identity.filterAll", { fallback: "Tất cả" }) },
        ]}
      />
      {message ? <Alert type={message.type} showIcon message={message.text} /> : null}
      <Table
        rowKey="passengerIdentityId"
        loading={loading}
        columns={columns}
        dataSource={rows}
        pagination={{ pageSize: 10 }}
        scroll={{ x: true }}
      />

      <Modal
        open={Boolean(detailRow)}
        title={t("identity.passengerDetailTitle", { fallback: "Chi tiết khách hàng / hồ sơ" })}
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
              <Descriptions.Item label={t("identity.fullName", { fallback: "Họ và tên" })}>
                {passengerLabel(detailRow)}
              </Descriptions.Item>
              <Descriptions.Item label={t("identity.idNumber", { fallback: "Số CCCD" })}>
                ····{detailRow.idNumberLast4}
              </Descriptions.Item>
              <Descriptions.Item label={t("identity.identityType", { fallback: "Loại giấy tờ" })}>
                {detailRow.identityType}
              </Descriptions.Item>
              <Descriptions.Item label={t("identity.verificationLevel", { fallback: "Mức xác thực" })}>
                {detailRow.verificationLevel}
              </Descriptions.Item>
              <Descriptions.Item label={t("identity.status", { fallback: "Trạng thái" })}>
                <ReviewStatusTag status={detailRow.reviewStatus} />
              </Descriptions.Item>
              {detailRow.verifiedAt ? (
                <Descriptions.Item label={t("identity.verifiedAt", { fallback: "Xác thực lúc" })}>
                  {detailRow.verifiedAt}
                </Descriptions.Item>
              ) : null}
              {detailRow.verifiedMethod ? (
                <Descriptions.Item label={t("identity.verifiedMethod", { fallback: "Phương thức" })}>
                  {detailRow.verifiedMethod}
                </Descriptions.Item>
              ) : null}
              {detailRow.createdAt ? (
                <Descriptions.Item label={t("identity.createdAt", { fallback: "Nộp lúc" })}>
                  {detailRow.createdAt}
                </Descriptions.Item>
              ) : null}
              {detailRow.rejectReason ? (
                <Descriptions.Item label={t("identity.rejectReason", { fallback: "Lý do từ chối" })}>
                  {detailRow.rejectReason}
                </Descriptions.Item>
              ) : null}
              <Descriptions.Item label={t("identity.passengerId", { fallback: "Mã hành khách" })}>
                <Typography.Text copyable className="text-xs">
                  {detailRow.passengerId}
                </Typography.Text>
              </Descriptions.Item>
              <Descriptions.Item label={t("identity.applicationId", { fallback: "Mã hồ sơ" })}>
                <Typography.Text copyable className="text-xs">
                  {detailRow.passengerIdentityId}
                </Typography.Text>
              </Descriptions.Item>
            </Descriptions>
            {hasAnyCccd(detailRow) ? <AuthenticatedEvidenceImages images={detailImages} /> : null}
          </>
        ) : null}
      </Modal>

      <Modal
        open={Boolean(rejectRow)}
        title={t("identity.rejectModalTitle", { fallback: "Từ chối xác thực danh tính" })}
        okText={t("identity.reject", { fallback: "Từ chối" })}
        cancelText={t("common.cancel", { fallback: "Hủy" })}
        okButtonProps={{ danger: true, loading: actingId === rejectRow?.passengerIdentityId }}
        onOk={() => void submitReject()}
        onCancel={() => setRejectRow(null)}
        destroyOnHidden
      >
        <Form form={rejectForm} layout="vertical" className="mt-2">
          <Form.Item
            name="reason"
            label={t("identity.rejectReason", { fallback: "Lý do từ chối" })}
            rules={[
              {
                required: true,
                whitespace: true,
                message: t("identity.rejectReasonRequired", { fallback: "Nhập lý do từ chối." }),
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
