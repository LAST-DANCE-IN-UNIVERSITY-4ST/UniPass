"use client"

import React, { useEffect, useState, useMemo } from "react"
import Link from "next/link"
import { Alert, Table, Empty, Button, Tooltip, Spin } from "antd"
import type { TableColumnsType } from "antd"
import {
  WarningOutlined,
  EyeOutlined,
} from "@ant-design/icons"
import type { OperatorStatementSummary, StatementEvidence } from "../../../../types/clearing"
import { formatMoneyVnd, formatDateTime } from "../../lib/clearingFormat"
import { apiBasePath } from "../../../../lib/api/apiClient"
import { getOperatorStatement } from "../../../../services/clearingService"
import { FilePreviewModal, type PreviewableFile } from "../FilePreviewModal"
import { FileItemRow } from "../FileItemRow"
import { useTranslation } from "../../../../lib/i18n/i18nContext"

interface DisputesTabProps {
  statements?: OperatorStatementSummary[]
}

export function DisputesTab({ statements = [] }: DisputesTabProps) {
  const { t } = useTranslation()
  const disputedStatements = useMemo(() => statements.filter((s) => s.status === "DISPUTED"), [statements])

  const [evidenceMap, setEvidenceMap] = useState<Record<string, StatementEvidence[]>>({})
  const [loadingEvidence, setLoadingEvidence] = useState(false)
  const [previewFile, setPreviewFile] = useState<PreviewableFile | null>(null)

  // Fetch full statement detail to get evidence files for each disputed statement
  useEffect(() => {
    if (disputedStatements.length === 0) return

    let cancelled = false
    setLoadingEvidence(true)

    Promise.all(
      disputedStatements.map(async (st) => {
        try {
          const detail = await getOperatorStatement(String(st.operatorStatementId))
          return { id: String(st.operatorStatementId), files: detail.evidenceFiles ?? [] }
        } catch {
          return { id: String(st.operatorStatementId), files: [] }
        }
      })
    )
      .then((results) => {
        if (!cancelled) {
          const map: Record<string, StatementEvidence[]> = {}
          results.forEach((r) => {
            map[r.id] = r.files
          })
          setEvidenceMap(map)
        }
      })
      .finally(() => {
        if (!cancelled) setLoadingEvidence(false)
      })

    return () => {
      cancelled = true
    }
  }, [disputedStatements])

  if (disputedStatements.length === 0) {
    return (
      <div className="bg-surface rounded-xl border border-border p-8 shadow-sm text-center">
        <Empty
          image={Empty.PRESENTED_IMAGE_SIMPLE}
          description="Kỳ đối soát này không có bảng kê nào đang bị tranh chấp hoặc khiếu nại."
        />
      </div>
    )
  }

  const columns: TableColumnsType<OperatorStatementSummary> = [
    {
      title: t("clearing.colStatementNo", { fallback: "Số sao kê" }),
      dataIndex: "statementNo",
      key: "statementNo",
      render: (val: string, record) => (
        <Link
          href={`/statements/${record.operatorStatementId}`}
          className="font-semibold text-primary hover:text-primary-dark hover:underline"
        >
          {val}
        </Link>
      ),
    },
    {
      title: t("clearing.colOperator", { fallback: "Đơn vị khiếu nại" }),
      dataIndex: "organizationName",
      key: "organizationName",
      render: (val: string, record) => (
        <span className="font-medium text-text">{val || record.organizationCode}</span>
      ),
    },
    {
      title: t("clearing.colDisputedAmount", { fallback: "Số tiền tranh chấp" }),
      dataIndex: "grossRevenueVnd",
      key: "grossRevenueVnd",
      align: "right",
      render: (val: number) => <span className="font-bold text-red-600">{formatMoneyVnd(val)}</span>,
    },
    {
      title: t("clearing.colDisputeReason", { fallback: "Lý do từ chối / khiếu nại" }),
      dataIndex: "confirmComment",
      key: "confirmComment",
      render: (comment?: string) => (
        <div className="p-2.5 bg-amber-50/70 border border-amber-200 rounded-lg text-xs text-amber-900 leading-relaxed">
          {comment || "Không có ghi chú cụ thể."}
        </div>
      ),
    },
    {
      title: t("clearing.colAttachments", { fallback: "Tệp đính kèm" }),
      key: "evidence",
      width: 280,
      render: (_, record) => {
        const files =
          evidenceMap[String(record.operatorStatementId)] ??
          record.evidenceFiles ??
          []

        if (loadingEvidence && files.length === 0) {
          return (
            <div className="flex items-center gap-1.5 text-xs text-text-muted">
              <Spin size="small" />
              <span>Đang tải tệp...</span>
            </div>
          )
        }

        if (files.length === 0) {
          return <span className="text-xs text-text-muted">Không có tệp</span>
        }

        return (
          <div className="flex flex-col gap-1.5 w-full">
            {files.map((f, idx) => {
              const fId = f.statementEvidenceId ?? f.evidenceId ?? `disp-${idx}`
              const fileUrl = `${apiBasePath()}/operator-statements/${record.operatorStatementId}/evidence/${fId}/download`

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
        )
      },
    },
    {
      title: t("clearing.colTimestamp", { fallback: "Thời điểm" }),
      dataIndex: "confirmedAt",
      key: "confirmedAt",
      render: (val?: string) => <span className="text-xs text-text-muted">{formatDateTime(val)}</span>,
    },
    {
      title: t("clearing.actionCol", { fallback: "Thao tác" }),
      key: "action",
      align: "center",
      render: (_, record) => (
        <Tooltip title="Xem chi tiết sao kê">
          <Link href={`/statements/${record.operatorStatementId}`}>
            <Button
              type="text"
              icon={<EyeOutlined className="text-primary text-base" />}
              className="hover:!bg-emerald-50 !p-1.5"
            />
          </Link>
        </Tooltip>
      ),
    },
  ]

  return (
    <div className="space-y-4">
      <Alert
        title="Cảnh báo: Có sao kê đang bị từ chối đối soát"
        description="Khi có sao kê bị tranh chấp, người lập kỳ cần phối hợp với đơn vị vận hành để rà soát dữ liệu và thực hiện Tính lại kỳ đối soát (Recalculate) trước khi trình duyệt."
        type="warning"
        showIcon
        icon={<WarningOutlined className="text-amber-600" />}
        className="!border-amber-200 !bg-amber-50/90"
      />

      <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
        <h3 className="text-sm font-bold text-text mb-3">
          Danh sách bảng kê có tranh chấp ({disputedStatements.length})
        </h3>
        <Table<OperatorStatementSummary>
          columns={columns}
          dataSource={disputedStatements}
          rowKey="operatorStatementId"
          pagination={false}
          size="middle"
        />
      </div>

      {/* File Preview Modal */}
      <FilePreviewModal
        open={Boolean(previewFile)}
        file={previewFile}
        onClose={() => setPreviewFile(null)}
      />
    </div>
  )
}
