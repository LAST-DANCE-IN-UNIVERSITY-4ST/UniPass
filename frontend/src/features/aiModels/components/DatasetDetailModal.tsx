"use client"

import { useEffect, useState } from "react"
import { Alert, Modal, Table, Tag } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { getDatasetRows } from "../../../services/aiModelService"
import type { DatasetCard, DatasetRow, DatasetRowsPage } from "../../../types/aiModel"
import { formatDateTime, groupName, sourceName } from "../lib/labels"
import { StatTile } from "./StatTile"

const PAGE_SIZE = 20
const SEGMENT_COLORS = ["bg-primary", "bg-info", "bg-warning", "bg-text-muted"]

type DatasetDetailModalProps = { dataset: DatasetCard | null; onClose: () => void }

/** One dataset: three figures, the share of each passenger group as one bar, and every row in a table, 20 rows a page. UNI-91 SPECS 1.37. */
export function DatasetDetailModal({ dataset, onClose }: DatasetDetailModalProps) {
  const { t } = useTranslation()
  const [page, setPage] = useState(1)
  const [rows, setRows] = useState<DatasetRowsPage | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const datasetId = dataset?.datasetId ?? null

  useEffect(() => {
    if (!datasetId) {
      return
    }
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const data = await getDatasetRows(datasetId, page - 1, PAGE_SIZE)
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

  const groups = Object.entries(dataset?.groupCounts ?? {})

  return (
    <Modal
      open={dataset !== null}
      onCancel={onClose}
      footer={null}
      width="min(860px, calc(100vw - 24px))"
      title={
        <span className="flex flex-wrap items-center gap-2">
          {dataset?.name}
          {dataset ? <Tag className="m-0">{sourceName(dataset.source, t)}</Tag> : null}
        </span>
      }
    >
      {dataset ? (
        <div className="flex flex-col gap-4">
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            <StatTile label={t("aiModels.queries", { fallback: "Số truy vấn" })} value={dataset.nQueries} />
            <StatTile label={t("aiModels.rowsLabel", { fallback: "Số dòng" })} value={dataset.nRows} />
            <StatTile label={t("aiModels.createdCol", { fallback: "Tạo lúc" })} value={<span className="text-lg">{formatDateTime(dataset.createdAt)}</span>} />
          </div>

          <div className="flex flex-col gap-2">
            <span className="flex h-3 w-full overflow-hidden rounded-full bg-border" role="img" aria-label={t("aiModels.groups", { fallback: "Nhóm khách" })}>
              {groups.map(([group, count], index) => (
                <span key={group} className={`h-full ${SEGMENT_COLORS[index % SEGMENT_COLORS.length]}`} style={{ width: `${(count / dataset.nQueries) * 100}%` }} />
              ))}
            </span>
            <ul className="m-0 flex list-none flex-wrap gap-x-4 gap-y-1 p-0 text-sm text-text-muted">
              {groups.map(([group, count], index) => (
                <li key={group} className="flex items-center gap-1.5">
                  <span aria-hidden className={`h-2.5 w-2.5 rounded-full ${SEGMENT_COLORS[index % SEGMENT_COLORS.length]}`} />
                  {groupName(group, t)} · {count}
                </li>
              ))}
            </ul>
          </div>

          {error ? <Alert type="error" showIcon title={error} /> : null}

          <Table<DatasetRow>
            size="small"
            loading={loading}
            rowKey={(row, index) => `${row.queryId}-${index}`}
            scroll={{ x: true }}
            dataSource={rows?.items ?? []}
            pagination={{
              current: page,
              pageSize: PAGE_SIZE,
              total: rows?.total ?? dataset.nRows,
              showSizeChanger: false,
              onChange: setPage,
              showTotal: (total, range) => t("aiModels.rowRange", { fallback: "{{from}}–{{to}} / {{total}}", from: range[0], to: range[1], total }),
            }}
            columns={[
              { title: t("aiModels.col.query", { fallback: "Truy vấn" }), dataIndex: "queryId" },
              { title: t("aiModels.col.group", { fallback: "Nhóm khách" }), render: (_: unknown, row) => groupName(row.group, t) },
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
      ) : null}
    </Modal>
  )
}
