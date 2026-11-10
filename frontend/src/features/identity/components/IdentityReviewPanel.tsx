"use client"

import { useCallback, useEffect, useState } from "react"
import { Alert, App, Button, Input, Select, Space, Table, Typography } from "antd"
import type { ColumnsType } from "antd/es/table"
import { EvidenceImageModal } from "../../../components/review/EvidenceImageModal"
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
  const [previewUrl, setPreviewUrl] = useState<string | null>(null)
  const [previewTitle, setPreviewTitle] = useState("")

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

  const openPhoto = (row: IdentityReviewDto, side: "front" | "back") => {
    const sideLabel =
      side === "front"
        ? t("identity.photoFront", { fallback: "Mặt trước" })
        : t("identity.photoBack", { fallback: "Mặt sau" })
    setPreviewTitle(`${row.passengerFullName ?? ""} — ····${row.idNumberLast4} (${sideLabel})`)
    setPreviewUrl(identityPhotoDownloadUrl(row.passengerIdentityId, side))
  }

  const columns: ColumnsType<IdentityReviewDto> = [
    {
      title: t("identity.passenger", { fallback: "Hành khách" }),
      dataIndex: "passengerFullName",
      key: "name",
    },
    {
      title: t("identity.idNumber", { fallback: "Số CCCD" }),
      key: "last4",
      render: (_, row) => `····${row.idNumberLast4}`,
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
            {row.hasPhotoFront ? (
              <Button size="small" onClick={() => openPhoto(row, "front")}>
                {t("identity.viewPhotoFront", { fallback: "Xem mặt trước" })}
              </Button>
            ) : null}
            {row.hasPhotoBack ? (
              <Button size="small" onClick={() => openPhoto(row, "back")}>
                {t("identity.viewPhotoBack", { fallback: "Xem mặt sau" })}
              </Button>
            ) : null}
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
      <EvidenceImageModal
        open={Boolean(previewUrl)}
        imageUrl={previewUrl}
        title={previewTitle || t("identity.viewPhoto", { fallback: "Xem ảnh" })}
        onClose={() => {
          setPreviewUrl(null)
          setPreviewTitle("")
        }}
      />
    </div>
  )
}
