"use client"

import { useCallback, useEffect, useState } from "react"
import { Alert, App, Button, Card, Descriptions, Input, Modal, Select, Space, Table, Typography } from "antd"
import type { ColumnsType } from "antd/es/table"
import { EvidenceImageModal, type EvidenceImageItem } from "../../../components/review/EvidenceImageModal"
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
  const [previewImages, setPreviewImages] = useState<EvidenceImageItem[] | null>(null)
  const [previewTitle, setPreviewTitle] = useState("")
  const [detailRow, setDetailRow] = useState<EntitlementApplicationDto | null>(null)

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

  const entitlementLabel = useCallback(
    (code: string) => t(`entitlement.code.${code}`, { fallback: code }),
    [t],
  )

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

  const evidenceDownloadUrl = (row: EntitlementApplicationDto, evidenceId: number) =>
    `${apiBasePath()}/entitlements/${row.passengerEntitlementId}/evidence/${evidenceId}/download`

  const openEvidencePhotos = async (row: EntitlementApplicationDto) => {
    const files = row.evidenceFiles ?? []
    if (files.length === 0) return
    await ensureCsrfToken()
    setPreviewTitle(
      `${row.passengerFullName ?? ""} — ${entitlementLabel(row.entitlementCode)} — ${t("entitlement.viewEvidence", {
        fallback: "Ảnh minh chứng",
      })}`,
    )
    setPreviewImages(
      files.map((f, i) => ({
        url: evidenceDownloadUrl(row, f.evidenceId),
        signed: true,
        label: `${t("entitlement.evidence", { fallback: "Minh chứng" })} ${i + 1} (${f.documentType})`,
      })),
    )
  }

  const hasEvidence = (row: EntitlementApplicationDto) => (row.evidenceFiles?.length ?? 0) > 0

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
      render: (_, row) => (
        <Space direction="vertical" size="small" className="w-full max-w-xs">
          <Space wrap size="small">
            {hasEvidence(row) ? (
              <Button size="small" onClick={() => void openEvidencePhotos(row)}>
                {t("entitlement.viewEvidence", { fallback: "Xem minh chứng" })}
              </Button>
            ) : null}
            <Button size="small" onClick={() => setDetailRow(row)}>
              {t("entitlement.viewPassengerDetail", { fallback: "Xem chi tiết" })}
            </Button>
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
      {previewImages?.length ? (
        <EvidenceImageModal
          open
          images={previewImages}
          title={previewTitle || t("entitlement.viewEvidence", { fallback: "Xem minh chứng" })}
          onClose={() => {
            setPreviewImages(null)
            setPreviewTitle("")
          }}
        />
      ) : null}
      {detailRow ? (
        <Modal
          open
          title={t("entitlement.passengerDetailTitle", { fallback: "Chi tiết khách hàng / hồ sơ" })}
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
          {hasEvidence(detailRow) ? (
            <div className="mt-4">
              <Button
                onClick={() => {
                  const row = detailRow
                  setDetailRow(null)
                  void openEvidencePhotos(row)
                }}
              >
                {t("entitlement.viewEvidence", { fallback: "Xem minh chứng" })}
              </Button>
            </div>
          ) : null}
        </Modal>
      ) : null}
    </div>
  )
}
