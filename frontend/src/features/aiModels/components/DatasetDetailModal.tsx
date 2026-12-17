"use client"

import { useCallback, useEffect, useState } from "react"
import { DeleteOutlined, DownloadOutlined } from "@ant-design/icons"
import { SearchOutlined } from "@ant-design/icons"
import { Alert, App, Button, DatePicker, Input, Modal, Popconfirm, Select, Table, Tag } from "antd"
import dayjs, { type Dayjs } from "dayjs"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { deleteQuery, downloadDataset, getDatasetRows } from "../../../services/aiModelService"
import type { DatasetCard, DatasetRow, DatasetRowsPage } from "../../../types/aiModel"
import { entitlementList, entitlementName, formatDateTime, sourceName } from "../lib/labels"

const PAGE_SIZE = 20
const DAY_FORMAT = "YYYY-MM-DD"

/** For each row of a page: how many rows in a row share its query when it is the first of them, else 0, so the query cells merge. */
function querySpans(items: readonly DatasetRow[]): number[] {
  const spans = items.map(() => 0)
  let start = 0
  items.forEach((row, index) => {
    if (index > 0 && row.queryId !== items[index - 1].queryId) start = index
    spans[start] += 1
  })
  return spans
}

type DatasetDetailModalProps = {
  dataset: DatasetCard | null
  canManage: boolean
  onClose: () => void
  /** Called after a query was deleted, so the list of datasets reloads its sizes. */
  onChanged: () => void
}

/**
 * One dataset: three figures, the queries per entitlement type, a day range filter (Vietnam time, both days included), every row in a
 * table 20 a page, a CSV download and, for AI:MANAGE, deleting one whole query. UNI-91 SPECS 1.53.
 */
export function DatasetDetailModal({ dataset, canManage, onClose, onChanged }: DatasetDetailModalProps) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [page, setPage] = useState(1)
  const [fromDate, setFromDate] = useState("")
  const [toDate, setToDate] = useState("")
  const [queryText, setQueryText] = useState("")
  const [queryApplied, setQueryApplied] = useState("")
  const [entitlement, setEntitlement] = useState("")
  const [rows, setRows] = useState<DatasetRowsPage | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [reloadKey, setReloadKey] = useState(0)
  const datasetId = dataset?.datasetId ?? null
  const rangeInvalid = fromDate !== "" && toDate !== "" && fromDate > toDate
  const hasDates = dataset !== null && !dataset.builtIn
  const range: [Dayjs | null, Dayjs | null] = [fromDate ? dayjs(fromDate, DAY_FORMAT) : null, toDate ? dayjs(toDate, DAY_FORMAT) : null]
  const spans = querySpans(rows?.items ?? [])

  // The search text is sent a moment after typing stops, so each key does not ask the server.
  useEffect(() => {
    const timer = window.setTimeout(() => {
      setQueryApplied(queryText.trim())
      setPage(1)
    }, 300)
    return () => window.clearTimeout(timer)
  }, [queryText])

  useEffect(() => {
    if (!datasetId || rangeInvalid) {
      return
    }
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const data = await getDatasetRows(datasetId, page - 1, PAGE_SIZE, { fromDate: fromDate || undefined, toDate: toDate || undefined }, { query: queryApplied || undefined, entitlement: entitlement || undefined })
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
  }, [datasetId, page, fromDate, toDate, rangeInvalid, queryApplied, entitlement, reloadKey, t])

  const removeQuery = useCallback(
    async (queryId: string) => {
      if (!datasetId) return
      try {
        await deleteQuery(datasetId, queryId)
        message.success(t("aiModels.queryDeleted", { fallback: "Đã xóa truy vấn {{id}}.", id: queryId }))
        setReloadKey((key) => key + 1)
        onChanged()
      } catch (err) {
        message.error(err instanceof ApiError && err.message ? err.message : t("aiModels.deleteError", { fallback: "Không xóa được." }))
      }
    },
    [datasetId, message, onChanged, t],
  )

  const download = async () => {
    if (!datasetId) return
    try {
      await downloadDataset(datasetId, { fromDate: fromDate || undefined, toDate: toDate || undefined })
    } catch (err) {
      message.error(err instanceof ApiError && err.message ? err.message : t("aiModels.downloadError", { fallback: "Không tải xuống được." }))
    }
  }

  return (
    <Modal
      open={dataset !== null}
      onCancel={onClose}
      footer={null}
      width="min(980px, calc(100vw - 24px))"
      title={
        <span className="flex flex-wrap items-center gap-2 text-lg">
          {dataset?.name}
          {dataset ? <Tag className="m-0">{sourceName(dataset.source, t)}</Tag> : null}
        </span>
      }
    >
      {dataset ? (
        <div className="flex flex-col gap-4">
          <dl className="m-0 flex flex-wrap gap-x-10 gap-y-3">
            <div>
              <dt className="text-xs text-text-muted">{t("aiModels.queries", { fallback: "Số truy vấn" })}</dt>
              <dd className="m-0 text-xl font-semibold tabular-nums text-text">{dataset.nQueries.toLocaleString("vi-VN")}</dd>
            </div>
            <div>
              <dt className="text-xs text-text-muted">{t("aiModels.rowsLabel", { fallback: "Số dòng" })}</dt>
              <dd className="m-0 text-xl font-semibold tabular-nums text-text">{dataset.nRows.toLocaleString("vi-VN")}</dd>
            </div>
            <div>
              <dt className="text-xs text-text-muted">{t("aiModels.createdCol", { fallback: "Tạo lúc" })}</dt>
              <dd className="m-0 text-xl font-semibold text-text">{formatDateTime(dataset.createdAt)}</dd>
            </div>
          </dl>

          <div className="flex flex-col gap-2">
            <span className="text-xs text-text-muted">{t("aiModels.datasetGroupsTitle", { fallback: "Số truy vấn theo loại đối tượng" })}</span>
            <div className="flex flex-wrap gap-2">
              {Object.entries(dataset.entitlementCounts)
                .sort((x, y) => y[1] - x[1])
                .map(([code, count]) => (
                  <Tag key={code} className="m-0">
                    {entitlementName(code, t)} <span className="font-semibold tabular-nums">{count}</span>
                  </Tag>
                ))}
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2 rounded-lg bg-surface-muted p-3">
            <Input
              allowClear
              prefix={<SearchOutlined className="text-text-muted" aria-hidden />}
              value={queryText}
              onChange={(event) => setQueryText(event.target.value)}
              placeholder={t("aiModels.datasetFilterQuery", { fallback: "Tìm mã truy vấn" })}
              aria-label={t("aiModels.datasetFilterQuery", { fallback: "Tìm mã truy vấn" })}
              maxLength={100}
              className="w-full sm:w-52"
            />
            <Select
              value={entitlement}
              onChange={(code) => {
                setEntitlement(code)
                setPage(1)
              }}
              aria-label={t("aiModels.col.entitlements", { fallback: "Loại đối tượng" })}
              className="w-52"
              options={[
                { value: "", label: t("aiModels.datasetFilterAllTypes", { fallback: "Mọi loại đối tượng" }) },
                ...Object.keys(dataset.entitlementCounts).map((code) => ({ value: code, label: entitlementName(code, t) })),
              ]}
            />
            {hasDates ? (
              <DatePicker.RangePicker
                value={range}
                format="DD/MM/YYYY"
                allowEmpty={[true, true]}
                onChange={(next) => {
                  setFromDate(next?.[0] ? next[0].format(DAY_FORMAT) : "")
                  setToDate(next?.[1] ? next[1].format(DAY_FORMAT) : "")
                  setPage(1)
                }}
                placeholder={[t("aiModels.fromDate", { fallback: "Từ ngày" }), t("aiModels.toDate", { fallback: "Đến ngày" })]}
              />
            ) : null}
            {canManage ? (
              <Button className="ml-auto" icon={<DownloadOutlined />} onClick={download} disabled={rangeInvalid}>
                {t("aiModels.download", { fallback: "Tải CSV xuống" })}
              </Button>
            ) : null}
          </div>
          {rangeInvalid ? <Alert type="warning" showIcon title={t("aiModels.rangeInvalid", { fallback: "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc." })} /> : null}
          {error ? <Alert type="error" showIcon title={error} /> : null}

          <Table<DatasetRow>
            size="small"
            loading={loading}
            rowKey={(row) => `${row.queryId}-${row.candidateNo}`}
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
              {
                title: t("aiModels.col.query", { fallback: "Truy vấn" }),
                onCell: (_row, index) => ({ rowSpan: spans[index ?? 0] }),
                render: (_: unknown, row) => (
                  <span className="flex flex-col">
                    <span className="font-semibold">{row.queryId}</span>
                    <span className="text-xs text-text-muted">{formatDateTime(row.searchedAt)}</span>
                  </span>
                ),
              },
              {
                title: t("aiModels.col.entitlements", { fallback: "Loại đối tượng" }),
                onCell: (_row, index) => ({ rowSpan: spans[index ?? 0] }),
                render: (_: unknown, row) => entitlementList(row.entitlements, t),
              },
              { title: t("aiModels.col.inVehicle", { fallback: "Phút trên xe" }), dataIndex: "inVehicleMin", align: "right" },
              { title: t("aiModels.col.wait", { fallback: "Phút chờ" }), dataIndex: "waitMin", align: "right" },
              { title: t("aiModels.col.walk", { fallback: "Phút đi bộ" }), dataIndex: "walkMin", align: "right" },
              { title: t("aiModels.col.transfers", { fallback: "Lần chuyển" }), dataIndex: "transfers", align: "right" },
              { title: t("aiModels.col.fare", { fallback: "Cước (đ)" }), align: "right", render: (_: unknown, row) => row.fareVnd.toLocaleString("vi-VN") },
              {
                title: t("aiModels.col.chosen", { fallback: "Được chọn" }),
                align: "center",
                render: (_: unknown, row) => (row.chosen ? <Tag color="success">{t("aiModels.chosenYes", { fallback: "Được chọn" })}</Tag> : null),
              },
              ...(canManage && !dataset.builtIn
                ? [
                    {
                      title: "",
                      width: 56,
                      onCell: (_row: DatasetRow, index?: number) => ({ rowSpan: spans[index ?? 0] }),
                      render: (_: unknown, row: DatasetRow) => (
                        <Popconfirm
                          title={t("aiModels.queryDeleteConfirm", { fallback: "Xóa cả truy vấn {{id}}?", id: row.queryId })}
                          description={t("aiModels.queryDeleteBody", { fallback: "Mọi hành trình của truy vấn này sẽ bị xóa khỏi tập." })}
                          okText={t("aiModels.action.delete", { fallback: "Xóa" })}
                          okButtonProps={{ danger: true }}
                          cancelText={t("common.cancel", { fallback: "Hủy" })}
                          onConfirm={() => removeQuery(row.queryId)}
                        >
                          <Button type="text" shape="circle" danger aria-label={t("aiModels.action.delete", { fallback: "Xóa" })} icon={<DeleteOutlined />} />
                        </Popconfirm>
                      ),
                    },
                  ]
                : []),
            ]}
          />
        </div>
      ) : null}
    </Modal>
  )
}
