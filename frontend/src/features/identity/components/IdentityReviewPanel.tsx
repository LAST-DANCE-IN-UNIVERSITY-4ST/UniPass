"use client"

import { useCallback, useEffect, useState } from "react"
import { Alert, App, Button, Descriptions, Input, Modal, Select, Space, Table, Typography } from "antd"
import type { ColumnsType } from "antd/es/table"
import { EvidenceImageModal, type EvidenceImageItem } from "../../../components/review/EvidenceImageModal"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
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
  const [rejectReasons, setRejectReasons] = useState<Record<number, string>>({})
  const [message, setMessage] = useState<{ type: "success" | "error"; text: string } | null>(null)
  const [previewImages, setPreviewImages] = useState<EvidenceImageItem[] | null>(null)
  const [previewTitle, setPreviewTitle] = useState("")
  const [detailRow, setDetailRow] = useState<IdentityReviewDto | null>(null)

  const reload = useCallback(async () => {
    setMessage(null)
    try {
      const data = await listIdentityReviews(statusFilter || undefined)
      setRows(data)
    } catch (err) {
      setMessage({
        type: "error",
        text:
          err instanceof ApiError
            ? err.message
            : t("identity.reviewLoadError", { fallback: "Không tải được danh sách xác thực." }),
      })
    }
  }, [statusFilter, t])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const data = await listIdentityReviews(statusFilter || undefined)
        if (!cancelled) setRows(data)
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

  const passengerLabel = (row: IdentityReviewDto) =>
    row.passengerFullName?.trim() || t("identity.passengerFallback", { fallback: "không rõ tên" })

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

  const onReject = async (row: IdentityReviewDto) => {
    const id = row.passengerIdentityId
    const reason = (rejectReasons[id] ?? "").trim()
    if (!reason) {
      toast.error(t("identity.rejectReasonRequired", { fallback: "Nhập lý do từ chối." }))
      return
    }
    setActingId(id)
    try {
      await rejectIdentity(id, reason)
      toast.success(
        t("identity.rejectSuccess", {
          name: passengerLabel(row),
          fallback: "Đã từ chối xác thực danh tính của KH {{name}}.",
        }),
      )
      await reload()
    } catch (err) {
      toast.error(
        err instanceof ApiError ? err.message : t("identity.rejectError", { fallback: "Từ chối thất bại." }),
      )
    } finally {
      setActingId(null)
    }
  }

  const hasAnyCccd = (row: IdentityReviewDto) => row.hasPhotoFront || row.hasPhotoBack

  const openCccdPhotos = (row: IdentityReviewDto) => {
    const images: EvidenceImageItem[] = []
    if (row.hasPhotoFront) {
      images.push({
        url: identityPhotoDownloadUrl(row.passengerIdentityId, "front"),
        label: t("identity.photoFront", { fallback: "Ảnh CCCD mặt trước" }),
      })
    }
    if (row.hasPhotoBack) {
      images.push({
        url: identityPhotoDownloadUrl(row.passengerIdentityId, "back"),
        label: t("identity.photoBack", { fallback: "Ảnh CCCD mặt sau" }),
      })
    }
    if (images.length === 0) return
    setPreviewTitle(
      `${row.passengerFullName ?? ""} — ····${row.idNumberLast4} — ${t("identity.viewCccd", {
        fallback: "Ảnh CCCD",
      })}`,
    )
    setPreviewImages(images)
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
      render: (_, row) => (
        <Space direction="vertical" size="small" className="w-full min-w-[220px]">
          <Space wrap size="small">
            {hasAnyCccd(row) ? (
              <Button size="small" onClick={() => openCccdPhotos(row)}>
                {t("identity.viewCccd", { fallback: "Xem ảnh CCCD" })}
              </Button>
            ) : null}
            <Button size="small" onClick={() => setDetailRow(row)}>
              {t("identity.viewPassengerDetail", { fallback: "Xem chi tiết" })}
            </Button>
          </Space>
          {row.reviewStatus === "PENDING" ? (
            <>
              <Input.TextArea
                rows={2}
                placeholder={t("identity.rejectReason", { fallback: "Lý do từ chối" })}
                value={rejectReasons[row.passengerIdentityId] ?? ""}
                onChange={(e) =>
                  setRejectReasons((prev) => ({ ...prev, [row.passengerIdentityId]: e.target.value }))
                }
              />
              <Space wrap>
                <Button
                  type="primary"
                  size="small"
                  loading={actingId === row.passengerIdentityId}
                  onClick={() => void onApprove(row)}
                >
                  {t("identity.approve", { fallback: "Duyệt" })}
                </Button>
                <Button
                  danger
                  size="small"
                  loading={actingId === row.passengerIdentityId}
                  onClick={() => void onReject(row)}
                >
                  {t("identity.reject", { fallback: "Từ chối" })}
                </Button>
              </Space>
            </>
          ) : null}
          {row.rejectReason ? (
            <Typography.Text type="secondary" className="text-xs">
              {row.rejectReason}
            </Typography.Text>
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
      {previewImages?.length ? (
        <EvidenceImageModal
          open
          images={previewImages}
          title={previewTitle || t("identity.viewCccd", { fallback: "Xem ảnh CCCD" })}
          onClose={() => {
            setPreviewImages(null)
            setPreviewTitle("")
          }}
        />
      ) : null}
      {detailRow ? (
        <Modal
          open
          title={t("identity.passengerDetailTitle", { fallback: "Chi tiết khách hàng / hồ sơ" })}
          footer={null}
          onCancel={() => setDetailRow(null)}
          width={640}
          destroyOnHidden
        >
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
          {hasAnyCccd(detailRow) ? (
            <div className="mt-4">
              <Button
                onClick={() => {
                  const row = detailRow
                  setDetailRow(null)
                  openCccdPhotos(row)
                }}
              >
                {t("identity.viewCccd", { fallback: "Xem ảnh CCCD" })}
              </Button>
            </div>
          ) : null}
        </Modal>
      ) : null}
    </div>
  )
}
