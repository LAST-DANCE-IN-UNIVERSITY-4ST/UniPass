"use client"

import { useState } from "react"
import { DeleteOutlined, EyeOutlined, PlusOutlined, UploadOutlined } from "@ant-design/icons"
import { App, Button, Card, Popconfirm, Table, Tag, Tooltip } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { deleteDataset } from "../../../services/aiModelService"
import type { DatasetCard } from "../../../types/aiModel"
import { formatDateTime, sourceName } from "../lib/labels"
import { CreateDatasetModal } from "./CreateDatasetModal"
import { DatasetDetailModal } from "./DatasetDetailModal"
import { UploadDatasetModal } from "./UploadDatasetModal"

type DatasetsTabProps = {
  datasets: DatasetCard[]
  canManage: boolean
  onChanged: () => void
}

/** "Tập dữ liệu": every dataset in one table; "Xem" opens all its rows, and (for AI:MANAGE) two buttons make or upload one. UNI-91 SPECS 1.36 to 1.39. */
export function DatasetsTab({ datasets, canManage, onChanged }: DatasetsTabProps) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [busyId, setBusyId] = useState<string | null>(null)
  const [viewing, setViewing] = useState<DatasetCard | null>(null)
  const [creating, setCreating] = useState(false)
  const [uploading, setUploading] = useState(false)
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
  const maxQueries = datasets.find((d) => d.source === "BUILT_IN")?.nQueries ?? 2

  return (
    <Card
      className="border-border shadow-card"
      title={t("aiModels.datasetsTitle", { fallback: "Tập dữ liệu" })}
      extra={
        canManage ? (
          <div className="flex flex-wrap gap-2">
            <Button icon={<PlusOutlined />} onClick={() => setCreating(true)}>
              {t("aiModels.createShort", { fallback: "Tạo mô phỏng" })}
            </Button>
            <Button icon={<UploadOutlined />} onClick={() => setUploading(true)}>
              {t("aiModels.uploadShort", { fallback: "Tải CSV lên" })}
            </Button>
          </div>
        ) : null
      }
    >
      <Table<DatasetCard>
        size="middle"
        rowKey="datasetId"
        pagination={false}
        scroll={{ x: true }}
        dataSource={datasets}
        locale={{ emptyText: t("aiModels.datasetsEmpty", { fallback: "Chưa có tập dữ liệu." }) }}
        columns={[
          { title: t("aiModels.nameCol", { fallback: "Tên" }), dataIndex: "name" },
          {
            title: t("aiModels.sourceCol", { fallback: "Nguồn" }),
            render: (_: unknown, row) => <Tag color={row.source === "UPLOADED" ? "processing" : "default"}>{sourceName(row.source, t)}</Tag>,
          },
          { title: t("aiModels.queries", { fallback: "Số truy vấn" }), dataIndex: "nQueries" },
          { title: t("aiModels.createdCol", { fallback: "Tạo lúc" }), render: (_: unknown, row) => formatDateTime(row.createdAt) },
          {
            title: "",
            width: 110,
            render: (_: unknown, row) => (
              <span className="flex items-center gap-1">
                <Tooltip title={t("aiModels.action.view", { fallback: "Xem chi tiết" })}>
                  <Button type="text" shape="circle" aria-label={t("aiModels.action.view", { fallback: "Xem chi tiết" })} icon={<EyeOutlined />} onClick={() => setViewing(row)} />
                </Tooltip>
                {canManage ? (
                  row.source === "BUILT_IN" ? (
                    <Tooltip title={t("aiModels.datasetDeleteBlocked", { fallback: "Không xóa được tập gốc" })}>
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
      <DatasetDetailModal key={viewing?.datasetId ?? "none"} dataset={viewing} onClose={() => setViewing(null)} />
      <CreateDatasetModal
        open={creating}
        maxQueries={maxQueries}
        existingNames={datasets.map((d) => d.name)}
        onClose={() => setCreating(false)}
        onCreated={() => {
          setCreating(false)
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
