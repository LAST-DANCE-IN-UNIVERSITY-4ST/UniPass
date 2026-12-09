"use client"

import { useMemo, useState } from "react"
import { DeleteOutlined, EditOutlined, EyeOutlined, UploadOutlined } from "@ant-design/icons"
import { App, Button, Card, Popconfirm, Select, Table, Tag, Tooltip } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { deleteDataset } from "../../../services/aiModelService"
import type { DatasetCard } from "../../../types/aiModel"
import { EMPTY_DATASET_FILTER, filterDatasets, type DatasetFilter } from "../lib/filters"
import { formatDateTime, sourceName } from "../lib/labels"
import { DatasetDetailModal } from "./DatasetDetailModal"
import { ListFilterBar } from "./ListFilterBar"
import { EditDatasetModal } from "./EditDatasetModal"
import { UploadDatasetModal } from "./UploadDatasetModal"

type DatasetsTabProps = {
  datasets: DatasetCard[]
  canManage: boolean
  onChanged: () => void
}

/** "Tập dữ liệu": every dataset in one table; "Xem" opens all its rows, and (for AI:MANAGE) a button uploads one. UNI-91 SPECS 1.36, 1.39. */
export function DatasetsTab({ datasets, canManage, onChanged }: DatasetsTabProps) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [busyId, setBusyId] = useState<string | null>(null)
  const [viewing, setViewing] = useState<DatasetCard | null>(null)
  const [uploading, setUploading] = useState(false)
  const [editing, setEditing] = useState<DatasetCard | null>(null)
  const [filter, setFilter] = useState<DatasetFilter>(EMPTY_DATASET_FILTER)
  const shown = useMemo(() => filterDatasets(datasets, filter), [datasets, filter])
  const filtered = filter.text !== "" || filter.source !== "" || filter.from !== "" || filter.to !== ""
  const remove = async (row: DatasetCard) => {
    setBusyId(row.datasetId)
    try {
      await deleteDataset(row.datasetId)
      message.success(t("aiModels.datasetDeleted", { fallback: "Đã xóa tập {{name}}.", name: row.name }))
      onChanged()
    } catch (err) {
      message.error(err instanceof ApiError && err.message ? err.message : t("aiModels.deleteError", { fallback: "Không xóa được." }))
    } finally {
      setBusyId(null)
    }
  }

  return (
    <Card
      className="border-border shadow-card"
      title={t("aiModels.datasetsTitle", { fallback: "Tập dữ liệu" })}
      extra={
        canManage ? (
          <div className="flex flex-wrap gap-2">
            <Button icon={<UploadOutlined />} onClick={() => setUploading(true)}>
              {t("aiModels.uploadShort", { fallback: "Tải CSV lên" })}
            </Button>
          </div>
        ) : null
      }
    >
      <ListFilterBar
        text={filter.text}
        onText={(text) => setFilter({ ...filter, text })}
        searchPlaceholder={t("aiModels.filterDatasetSearch", { fallback: "Tìm theo tên tập" })}
        from={filter.from}
        to={filter.to}
        onRange={(from, to) => setFilter({ ...filter, from, to })}
        rangeLabel={t("aiModels.createdCol", { fallback: "Tạo lúc" })}
        shown={shown.length}
        total={datasets.length}
        filtered={filtered}
        onClear={() => setFilter(EMPTY_DATASET_FILTER)}
      >
        <Select
          value={filter.source}
          onChange={(source) => setFilter({ ...filter, source })}
          aria-label={t("aiModels.sourceCol", { fallback: "Nguồn" })}
          className="w-40"
          options={[
            { value: "", label: t("aiModels.filterAllSources", { fallback: "Mọi nguồn" }) },
            ...(["REAL", "UPLOADED"] as const).map((source) => ({ value: source, label: sourceName(source, t) })),
          ]}
        />
      </ListFilterBar>
      <Table<DatasetCard>
        size="middle"
        rowKey="datasetId"
        pagination={false}
        scroll={{ x: true }}
        dataSource={shown}
        locale={{ emptyText: filtered ? t("aiModels.filterNoMatch", { fallback: "Không có mục nào khớp bộ lọc." }) : t("aiModels.datasetsEmpty", { fallback: "Chưa có tập dữ liệu." }) }}
        columns={[
          { title: t("aiModels.nameCol", { fallback: "Tên" }), dataIndex: "name" },
          {
            title: t("aiModels.sourceCol", { fallback: "Nguồn" }),
            render: (_: unknown, row) => (
              <span className="flex items-center gap-2">
                <Tag color={row.source === "UPLOADED" ? "processing" : row.source === "REAL" ? "success" : "default"}>{sourceName(row.source, t)}</Tag>
                {row.builtIn ? <Tag className="m-0">{t("aiModels.builtIn", { fallback: "Gốc" })}</Tag> : null}
              </span>
            ),
          },
          { title: t("aiModels.queries", { fallback: "Số truy vấn" }), dataIndex: "nQueries" },
          { title: t("aiModels.createdCol", { fallback: "Tạo lúc" }), render: (_: unknown, row) => formatDateTime(row.createdAt) },
          {
            title: "",
            width: 150,
            render: (_: unknown, row) => (
              <span className="flex items-center gap-1">
                <Tooltip title={t("aiModels.action.view", { fallback: "Xem chi tiết" })}>
                  <Button type="text" shape="circle" aria-label={t("aiModels.action.view", { fallback: "Xem chi tiết" })} icon={<EyeOutlined />} onClick={() => setViewing(row)} />
                </Tooltip>
                {canManage && !row.builtIn && row.source !== "REAL" ? (
                  <Tooltip title={t("aiModels.action.edit", { fallback: "Sửa" })}>
                    <Button type="text" shape="circle" aria-label={t("aiModels.action.edit", { fallback: "Sửa" })} icon={<EditOutlined />} onClick={() => setEditing(row)} />
                  </Tooltip>
                ) : null}
                {canManage ? (
                  row.builtIn || row.source === "REAL" ? (
                    <Tooltip title={t("aiModels.datasetDeleteBlocked", { fallback: "Không xóa được tập gốc hoặc tập dữ liệu thật" })}>
                      <span>
                        <Button type="text" shape="circle" danger disabled aria-label={t("aiModels.action.delete", { fallback: "Xóa" })} icon={<DeleteOutlined />} />
                      </span>
                    </Tooltip>
                  ) : (
                    <Popconfirm
                      title={t("aiModels.datasetDeleteConfirmTitle", { fallback: "Xóa tập {{name}}?", name: row.name })}
                      description={t("aiModels.datasetDeleteConfirmBody", { fallback: "Các phiên bản đã huấn luyện từ tập này vẫn giữ nguyên." })}
                      okText={t("aiModels.action.delete", { fallback: "Xóa" })}
                      okButtonProps={{ danger: true }}
                      cancelText={t("common.cancel", { fallback: "Hủy" })}
                      onConfirm={() => remove(row)}
                    >
                      <Tooltip title={t("aiModels.action.delete", { fallback: "Xóa" })}>
                        <Button type="text" shape="circle" danger aria-label={t("aiModels.action.delete", { fallback: "Xóa" })} icon={<DeleteOutlined />} loading={busyId === row.datasetId} />
                      </Tooltip>
                    </Popconfirm>
                  )
                ) : null}
              </span>
            ),
          },
        ]}
      />
      <DatasetDetailModal key={viewing?.datasetId ?? "none"} dataset={viewing} canManage={canManage} onClose={() => setViewing(null)} onChanged={onChanged} />
      <EditDatasetModal
        dataset={editing}
        otherNames={datasets.filter((d) => d.datasetId !== editing?.datasetId).map((d) => d.name)}
        onClose={() => setEditing(null)}
        onSaved={() => {
          setEditing(null)
          onChanged()
        }}
      />
      <UploadDatasetModal
        open={uploading}
        existingNames={datasets.map((d) => d.name)}
        onClose={() => setUploading(false)}
        onUploaded={() => {
          setUploading(false)
          onChanged()
        }}
      />
    </Card>
  )
}
