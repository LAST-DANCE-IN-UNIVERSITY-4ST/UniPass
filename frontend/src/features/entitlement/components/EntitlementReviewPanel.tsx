"use client"

import { useCallback, useEffect, useState } from "react"
import { Alert, App, Button, Card, Input, Select, Space, Table, Typography } from "antd"
import type { ColumnsType } from "antd/es/table"
import { EvidenceImageModal } from "../../../components/review/EvidenceImageModal"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError, apiBasePath, ensureCsrfToken } from "../../../lib/api/apiClient"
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
  const [rejectReasons, setRejectReasons] = useState<Record<string, string>>({})
  const [message, setMessage] = useState<{ type: "success" | "error"; text: string } | null>(null)
  const [previewUrl, setPreviewUrl] = useState<string | null>(null)
  const [previewTitle, setPreviewTitle] = useState("")

  const reload = useCallback(async () => {
    setMessage(null)
    try {
      const data = await listReviewEntitlements(statusFilter || undefined)
      setRows(data)
    } catch (err) {
      setMessage({
        type: "error",
        text:
          err instanceof ApiError
            ? err.message
            : t("entitlement.reviewLoadError", { fallback: "Không tải được danh sách hồ sơ." }),
      })
    }
  }, [statusFilter, t])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const data = await listReviewEntitlements(statusFilter || undefined)
        if (!cancelled) setRows(data)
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

  const passengerLabel = (row: EntitlementApplicationDto) =>
    row.passengerFullName?.trim() || t("entitlement.passengerFallback", { fallback: "không rõ tên" })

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

  const onReject = async (row: EntitlementApplicationDto) => {
    const id = row.passengerEntitlementId
    const reason = (rejectReasons[id] ?? "").trim()
    if (!reason) {
      toast.error(t("entitlement.rejectReasonRequired", { fallback: "Nhập lý do từ chối." }))
      return
    }
    setActingId(id)
    try {
      await rejectEntitlement(id, reason)
      toast.success(
        t("entitlement.rejectSuccess", {
          name: passengerLabel(row),
          fallback: "Đã từ chối minh chứng của KH {{name}}.",
        }),
      )
      await reload()
    } catch (err) {
      toast.error(
        err instanceof ApiError ? err.message : t("entitlement.rejectError", { fallback: "Từ chối thất bại." }),
      )
    } finally {
      setActingId(null)
    }
  }

  const pickEvidence = (row: EntitlementApplicationDto, side: "front" | "back") => {
    const files = row.evidenceFiles ?? []
    const wanted = side === "front" ? "CCCD_FRONT" : "CCCD_BACK"
    const byType = files.find((f) => f.documentType === wanted)
    if (byType) return byType
    if (side === "front") return files[0]
    return files[1]
  }

  const openEvidence = async (row: EntitlementApplicationDto, side: "front" | "back") => {
    const evidence = pickEvidence(row, side)
    if (!evidence) return
    await ensureCsrfToken()
    const sideLabel =
      side === "front"
        ? t("entitlement.photoFront", { fallback: "Mặt trước" })
        : t("entitlement.photoBack", { fallback: "Mặt sau" })
    setPreviewTitle(
      `${row.passengerFullName ?? ""} — ${t(`entitlement.code.${row.entitlementCode}`, {
        fallback: row.entitlementCode,
      })} (${sideLabel})`,
    )
    setPreviewUrl(
      `${apiBasePath()}/entitlements/${row.passengerEntitlementId}/evidence/${evidence.evidenceId}/download`,
    )
  }

  const columns: ColumnsType<EntitlementApplicationDto> = [
    {
      title: t("entitlement.passenger", { fallback: "Hành khách" }),
      dataIndex: "passengerFullName",
      key: "passenger",
    },
    {
      title: t("entitlement.type", { fallback: "Đối tượng" }),
      dataIndex: "entitlementCode",
      key: "type",
      render: (code: string) => t(`entitlement.code.${code}`, { fallback: code }),
    },
    {
      title: t("entitlement.status", { fallback: "Trạng thái" }),
      dataIndex: "approvalStatus",
      key: "status",
      render: (status: string) => <ReviewStatusTag status={status} />,
    },
    {
      title: t("entitlement.issuer", { fallback: "Nơi cấp / trường" }),
      dataIndex: "issuerName",
      key: "issuer",
    },
    {
      title: t("entitlement.actions", { fallback: "Thao tác" }),
      key: "actions",
      render: (_, row) => (
        <Space direction="vertical" size="small" className="w-full max-w-xs">
          <Space wrap size="small">
            {pickEvidence(row, "front") ? (
              <Button size="small" onClick={() => void openEvidence(row, "front")}>
                {t("entitlement.viewPhotoFront", { fallback: "Xem mặt trước" })}
              </Button>
            ) : null}
            {pickEvidence(row, "back") ? (
              <Button size="small" onClick={() => void openEvidence(row, "back")}>
                {t("entitlement.viewPhotoBack", { fallback: "Xem mặt sau" })}
              </Button>
            ) : null}
          </Space>
          {row.approvalStatus === "PENDING" ? (
            <>
              <Button
                type="primary"
                size="small"
                loading={actingId === row.passengerEntitlementId}
                onClick={() => void onApprove(row)}
              >
                {t("entitlement.approve", { fallback: "Duyệt" })}
              </Button>
              <Input.TextArea
                rows={2}
                placeholder={t("entitlement.rejectReason", { fallback: "Lý do từ chối" })}
                value={rejectReasons[row.passengerEntitlementId] ?? ""}
                onChange={(e) =>
                  setRejectReasons((prev) => ({
                    ...prev,
                    [row.passengerEntitlementId]: e.target.value,
                  }))
                }
              />
              <Button
                danger
                size="small"
                loading={actingId === row.passengerEntitlementId}
                onClick={() => void onReject(row)}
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
      <EvidenceImageModal
        open={Boolean(previewUrl)}
        imageUrl={previewUrl}
        title={previewTitle || t("entitlement.viewEvidence", { fallback: "Xem ảnh" })}
        onClose={() => {
          setPreviewUrl(null)
          setPreviewTitle("")
        }}
      />
    </div>
  )
}
