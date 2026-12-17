"use client"

import React, { useState } from "react"
import { Table, Tag, Empty, Button, Tooltip, Modal } from "antd"
import type { TableColumnsType } from "antd"
import {
  CheckCircleOutlined,
  CloseCircleOutlined,
  EyeOutlined,
  SafetyCertificateOutlined,
} from "@ant-design/icons"
import type { SettlementApproval } from "../../../../types/clearing"
import { formatDateTime, formatStaffDisplayName } from "../../lib/clearingFormat"
import { apiBasePath } from "../../../../lib/api/apiClient"
import { FilePreviewModal, type PreviewableFile } from "../FilePreviewModal"
import { FileItemRow } from "../FileItemRow"
import { useTranslation } from "../../../../lib/i18n/i18nContext"

interface ApprovalsTabProps {
  approvals?: SettlementApproval[]
}

// One row of the decision pop-up: a fixed-width label and a value cell that is allowed to shrink (minmax(0, 1fr)).
function DetailRow({ label, children, last = false }: { label: string; children: React.ReactNode; last?: boolean }) {
  return (
    <div className={`grid grid-cols-1 sm:grid-cols-[150px_minmax(0,1fr)] ${last ? "" : "border-b border-border"}`}>
      <div className="bg-surface-muted/60 px-3 py-2.5 text-xs font-semibold text-text-muted sm:border-r border-border">{label}</div>
      <div className="min-w-0 px-3 py-2.5">{children}</div>
    </div>
  )
}

export function ApprovalsTab({ approvals = [] }: ApprovalsTabProps) {
  const { t } = useTranslation()
  const [previewFile, setPreviewFile] = useState<PreviewableFile | null>(null)
  const [detailApproval, setDetailApproval] = useState<SettlementApproval | null>(null)

  if (approvals.length === 0) {
    return (
      <div className="bg-surface rounded-xl border border-border p-8 shadow-sm text-center">
        <Empty
          image={Empty.PRESENTED_IMAGE_SIMPLE}
          description="Kỳ đối soát chưa có lượt phê duyệt nào."
        />
      </div>
    )
  }

  const columns: TableColumnsType<SettlementApproval> = [
    {
      title: t("clearing.colApprovalLevel", { fallback: "Cấp duyệt" }),
      key: "approvalLevel",
      render: (_, record) => {
        const isL1 = record.stepNo === 1 || record.approvalLevel === "LEVEL_1"
        return (
          <div>
            <div className="font-semibold text-text">
              {isL1
                ? t("clearing.deptLevel1", { fallback: "Cấp 1 — Trung tâm QL&ĐH (FMC)" })
                : t("clearing.deptLevel2", { fallback: "Cấp 2 — Sở GTVT / STC" })}
            </div>
            <div className="text-[11px] text-text-muted mt-0.5">
              Lần duyệt #{record.stepNo} • Phiên bản V{record.runVersion || 1}
            </div>
          </div>
        )
      },
    },
    {
      title: t("clearing.colApprovalDecision", { fallback: "Quyết định" }),
      dataIndex: "decision",
      key: "decision",
      render: (val: string) =>
        val === "APPROVED" ? (
          <Tag icon={<CheckCircleOutlined />} className="!bg-emerald-50 !text-emerald-700 !border-emerald-200 !font-semibold">
            {t("clearing.decisionApproved", { fallback: "Đồng ý phê duyệt" })}
          </Tag>
        ) : (
          <Tag icon={<CloseCircleOutlined />} className="!bg-red-50 !text-red-700 !border-red-200 !font-semibold">
            {t("clearing.decisionRejected", { fallback: "Từ chối phê duyệt" })}
          </Tag>
        ),
    },
    {
      title: t("clearing.colDecidedBy", { fallback: "Người quyết định" }),
      key: "decidedBy",
      render: (_, record) => {
        const isL1 = record.stepNo === 1 || record.approvalLevel === "LEVEL_1"
        const defaultRole = isL1
          ? "Lãnh đạo Trung tâm QL&ĐH (Cấp 1)"
          : "Lãnh đạo Sở GTVT / STC (Cấp 2)"
        const defaultOrg = isL1
          ? "Trung tâm Quản lý & Điều hành Giao thông công cộng (FMC)"
          : record.organizationCode || "Sở Giao thông Vận tải Hà Nội"
        const name = formatStaffDisplayName(record.decidedByName, record.decidedBy, defaultRole)

        return (
          <div>
            <div className="font-semibold text-text">{name}</div>
            <div className="text-[11px] text-text-muted">{defaultOrg}</div>
          </div>
        )
      },
    },
    {
      title: t("clearing.colTimestamp", { fallback: "Thời điểm" }),
      dataIndex: "decidedAt",
      key: "decidedAt",
      render: (val: string) => <span className="text-xs text-text-muted">{formatDateTime(val)}</span>,
    },
    {
      title: t("clearing.colApprovalComments", { fallback: "Ý kiến / Ghi chú" }),
      dataIndex: "comment",
      key: "comment",
      render: (val?: string) => (
        <span className="text-xs text-text">{val || "Không có ý kiến bổ sung."}</span>
      ),
    },
    {
      title: t("clearing.colAttachments", { fallback: "Tệp đính kèm" }),
      key: "files",
      width: 220,
      render: (_, record) => {
        const files = record.evidenceFiles ?? []
        if (files.length === 0) return <span className="text-xs text-text-muted">-</span>

        return (
          <div className="flex flex-col gap-1.5 w-full">
            {files.map((f, idx) => {
              const fId = f.statementEvidenceId ?? f.evidenceId ?? `appr-${idx}`
              const fileUrl = `${apiBasePath()}/settlement-runs/${record.settlementRunId}/decision-evidence/${fId}/download`

              return (
                <FileItemRow
                  key={fId}
                  fileName={f.fileName}
                  fileUrl={fileUrl}
                  sizeBytes={f.sizeBytes ?? f.fileSizeBytes}
                  mimeType={f.mimeType ?? f.contentType}
                  uploadedAt={f.uploadedAt}
                  onPreview={(previewObj) => setPreviewFile(previewObj)}
                  compact={true}
                />
              )
            })}
          </div>
        )
      },
    },
    {
      title: t("clearing.colAction", { fallback: "Thao tác" }),
      key: "action",
      align: "center",
      width: 80,
      render: (_, record) => (
        <Tooltip title={t("clearing.viewApprovalDetail", { fallback: "Xem chi tiết phê duyệt" })}>
          <Button
            type="text"
            shape="circle"
            icon={<EyeOutlined className="text-primary text-base" />}
            onClick={() => setDetailApproval(record)}
            aria-label="Xem chi tiết"
          />
        </Tooltip>
      ),
    },
  ]

  const isModalL1 =
    detailApproval?.stepNo === 1 || detailApproval?.approvalLevel === "LEVEL_1"
  const modalRole = isModalL1
    ? "Lãnh đạo Trung tâm QL&ĐH (Cấp 1)"
    : "Lãnh đạo Sở GTVT / STC (Cấp 2)"
  const modalOrg = isModalL1
    ? "Trung tâm Quản lý & Điều hành Giao thông công cộng (FMC)"
    : detailApproval?.organizationCode || "Sở Giao thông Vận tải Hà Nội"
  const modalName = detailApproval
    ? formatStaffDisplayName(detailApproval.decidedByName, detailApproval.decidedBy, modalRole)
    : ""

  return (
    <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
      <div className="flex items-center justify-between mb-3">
        <h3 className="text-sm font-bold text-text m-0">Lịch sử thẩm định &amp; phê duyệt</h3>
        <span className="text-xs text-text-muted">
          Tổng số: <strong className="text-text">{approvals.length}</strong> lượt quyết định
        </span>
      </div>

      <Table<SettlementApproval>
        columns={columns}
        dataSource={approvals}
        rowKey="settlementApprovalId"
        pagination={false}
        size="middle"
      />

      {/* Modal Xem chi tiết phê duyệt */}
      <Modal
        title={
          <div className="flex items-center gap-2 text-base font-bold text-text">
            <SafetyCertificateOutlined className="text-primary" />
            <span>Chi tiết quyết định phê duyệt hồ sơ</span>
          </div>
        }
        open={Boolean(detailApproval)}
        onCancel={() => setDetailApproval(null)}
        footer={[
          <Button key="close" type="primary" onClick={() => setDetailApproval(null)}>
            Đóng
          </Button>,
        ]}
        width="min(650px, 94vw)"
        destroyOnHidden
      >
        {detailApproval && (
          <div className="space-y-4 py-2">
            {/* A plain grid, not a table: the label column has a fixed width and the value column is minmax(0, 1fr), so a long file
                name or reason wraps or is cut inside its cell and can never push the layout past the pop-up. */}
            <div className="rounded-lg border border-border overflow-hidden text-sm">
              <DetailRow label="Cấp thẩm định">
                <div className="font-semibold text-text break-words">
                  {isModalL1
                    ? "Cấp 1 — Trung tâm Quản lý & Điều hành Giao thông công cộng (FMC)"
                    : "Cấp 2 — Sở Giao thông Vận tải & Sở Tài chính"}
                </div>
                <div className="text-xs text-text-muted mt-0.5">
                  Lần #{detailApproval.stepNo} • Phiên bản V{detailApproval.runVersion || 1}
                </div>
              </DetailRow>
              <DetailRow label="Quyết định">
                {detailApproval.decision === "APPROVED" ? (
                  <Tag icon={<CheckCircleOutlined />} color="success" className="font-semibold !m-0">
                    Đồng ý phê duyệt chính thức
                  </Tag>
                ) : (
                  <Tag icon={<CloseCircleOutlined />} color="error" className="font-semibold !m-0">
                    Từ chối phê duyệt hồ sơ
                  </Tag>
                )}
              </DetailRow>
              <DetailRow label="Người quyết định">
                <div className="font-bold text-text break-words">{modalName}</div>
                <div className="text-xs text-text-muted break-words">{modalOrg}</div>
              </DetailRow>
              <DetailRow label="Thời điểm quyết định">
                <span className="text-xs font-semibold text-text">{formatDateTime(detailApproval.decidedAt)}</span>
              </DetailRow>
              <DetailRow label="Ý kiến / Lý do thẩm định">
                <div className="text-xs text-text leading-relaxed bg-surface-muted/60 p-2.5 rounded border border-border/60 whitespace-pre-wrap break-words">
                  {detailApproval.comment || "Không có ý kiến bổ sung."}
                </div>
              </DetailRow>
              <DetailRow label="Văn bản & Bằng chứng" last>
                {detailApproval.evidenceFiles && detailApproval.evidenceFiles.length > 0 ? (
                  <div className="space-y-1.5 w-full min-w-0">
                    {detailApproval.evidenceFiles.map((f, idx) => {
                      const fId = f.statementEvidenceId ?? f.evidenceId ?? `modal-appr-${idx}`
                      const fileUrl = `${apiBasePath()}/settlement-runs/${detailApproval.settlementRunId}/decision-evidence/${fId}/download`
                      return (
                        <FileItemRow
                          key={fId}
                          fileName={f.fileName}
                          fileUrl={fileUrl}
                          sizeBytes={f.sizeBytes ?? f.fileSizeBytes}
                          mimeType={f.mimeType ?? f.contentType}
                          uploadedAt={f.uploadedAt}
                          onPreview={(previewObj) => setPreviewFile(previewObj)}
                          compact={false}
                        />
                      )
                    })}
                  </div>
                ) : (
                  <span className="text-xs text-text-muted">Không có tệp văn bản đính kèm</span>
                )}
              </DetailRow>
            </div>
          </div>
        )}
      </Modal>

      {/* File Preview Modal */}
      <FilePreviewModal
        open={Boolean(previewFile)}
        file={previewFile}
        onClose={() => setPreviewFile(null)}
      />
    </div>
  )
}
