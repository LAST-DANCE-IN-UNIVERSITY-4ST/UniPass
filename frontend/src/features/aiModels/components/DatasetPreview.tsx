"use client"

import { useEffect, useState } from "react"
import { Alert, Table, Tag } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { getDatasetRows } from "../../../services/aiModelService"
import type { DatasetCard, DatasetRow, DatasetRowsPage } from "../../../types/aiModel"
import { entitlementLine, entitlementList, formatDateTime } from "../lib/labels"

const PREVIEW_PAGE_SIZE = 10

type DatasetPreviewProps = { dataset: DatasetCard }

/** Read-only look at the chosen dataset before training: the size, the queries per entitlement type and the first rows. UNI-91 SPECS 1.53, 1.61. */
export function DatasetPreview({ dataset }: DatasetPreviewProps) {
  const { t } = useTranslation()
  const [page, setPage] = useState(1)
  const [rows, setRows] = useState<DatasetRowsPage | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const datasetId = dataset.datasetId

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const data = await getDatasetRows(datasetId, page - 1, PREVIEW_PAGE_SIZE)
        if (!cancelled) setRows(data)
      } catch (err) {
        if (!cancelled) {
          setError(err instanceof ApiError && err.message ? err.message : t("aiModels.datasetLoadError", { fallback: "Không tải được tập dữ liệu." }))
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [datasetId, page, t])

  return (
    <div className="flex flex-col gap-2">
      <p className="m-0 text-xs text-text-muted">
        {t("aiModels.previewSummary", {
          fallback: "{{queries}} truy vấn, {{rows}} dòng. Theo loại đối tượng: {{line}}",
          queries: dataset.nQueries,
          rows: dataset.nRows,
          line: entitlementLine(dataset.entitlementCounts, t),
        })}
      </p>
      {error ? <Alert type="error" showIcon title={error} /> : null}
      <Table<DatasetRow>
        size="small"
        loading={loading}
        pagination={{
          current: page,
          pageSize: PREVIEW_PAGE_SIZE,
          total: rows?.total ?? dataset.nRows,
          showSizeChanger: false,
          onChange: setPage,
          showTotal: (total, range) => t("aiModels.rowRange", { fallback: "{{from}}–{{to}} / {{total}}", from: range[0], to: range[1], total }),
        }}
        rowKey={(row) => `${row.queryId}-${row.candidateNo}`}
        scroll={{ x: true }}
        dataSource={rows?.items ?? []}
        columns={[
          { title: t("aiModels.col.query", { fallback: "Truy vấn" }), dataIndex: "queryId" },
          { title: t("aiModels.col.searchedAt", { fallback: "Thời gian tìm" }), render: (_: unknown, row) => formatDateTime(row.searchedAt) },
          { title: t("aiModels.col.entitlements", { fallback: "Loại đối tượng" }), render: (_: unknown, row) => entitlementList(row.entitlements, t) },
          { title: t("aiModels.col.inVehicle", { fallback: "Phút trên xe" }), dataIndex: "inVehicleMin" },
          { title: t("aiModels.col.wait", { fallback: "Phút chờ" }), dataIndex: "waitMin" },
          { title: t("aiModels.col.walk", { fallback: "Phút đi bộ" }), dataIndex: "walkMin" },
          { title: t("aiModels.col.transfers", { fallback: "Lần chuyển" }), dataIndex: "transfers" },
          { title: t("aiModels.col.fare", { fallback: "Cước (đ)" }), render: (_: unknown, row) => row.fareVnd.toLocaleString("vi-VN") },
          {
            title: t("aiModels.col.chosen", { fallback: "Được chọn" }),
            render: (_: unknown, row) => (row.chosen ? <Tag color="success">{t("aiModels.chosenYes", { fallback: "Được chọn" })}</Tag> : null),
          },
        ]}
      />
    </div>
  )
}
