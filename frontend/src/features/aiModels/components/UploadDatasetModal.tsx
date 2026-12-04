"use client"

import { useState } from "react"
import { InboxOutlined, QuestionCircleOutlined } from "@ant-design/icons"
import { Alert, App, Input, Modal, Table, Tooltip, Upload } from "antd"
import type { UploadFile } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { uploadDataset } from "../../../services/aiModelService"
import type { DatasetCard } from "../../../types/aiModel"
import { previewCsv, type CsvPreview } from "../lib/csvPreview"
import { isNameTaken } from "../lib/modelView"

const MAX_BYTES = 5 * 1024 * 1024
const PREVIEW_PAGE_SIZE = 10

type UploadDatasetModalProps = {
  open: boolean
  /** Names of the datasets that exist, so a name already used is refused at once (SPECS 1.47). */
  existingNames: readonly string[]
  onClose: () => void
  onUploaded: (card: DatasetCard) => void
}

/** Sends a CSV file as a new dataset; the file is checked on the server and the first bad line is named. UNI-91 SPECS 1.39, Q45. */
export function UploadDatasetModal({ open, existingNames, onClose, onUploaded }: UploadDatasetModalProps) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [files, setFiles] = useState<UploadFile[]>([])
  const [name, setName] = useState("")
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [preview, setPreview] = useState<CsvPreview | null>(null)
  const [previewPage, setPreviewPage] = useState(1)
  const nameTaken = isNameTaken(name, existingNames)

  const close = () => {
    setFiles([])
    setName("")
    setError(null)
    setPreview(null)
    setPreviewPage(1)
    onClose()
  }

  const submit = async () => {
    const file = files[0]?.originFileObj
    if (!file) {
      return
    }
    setBusy(true)
    setError(null)
    try {
      const card = await uploadDataset(name, file)
      message.success(t("aiModels.uploadDone", { fallback: "Đã tải lên tập dữ liệu {{name}}.", name: card.name }))
      onUploaded(card)
      close()
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("aiModels.uploadError", { fallback: "Không tải lên được tập dữ liệu." }))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal
      open={open}
      onCancel={close}
      title={t("aiModels.uploadTitle", { fallback: "Tải tập dữ liệu CSV lên" })}
      okText={t("aiModels.upload", { fallback: "Tải lên" })}
      cancelText={t("common.cancel", { fallback: "Hủy" })}
      okButtonProps={{ disabled: files.length === 0 || nameTaken, loading: busy }}
      onOk={submit}
      width="min(860px, calc(100vw - 24px))"
    >
      <p className="mt-0 text-sm text-text-muted">
        {t("aiModels.uploadHelp", { fallback: "Tệp .csv, tối đa 5 MB và 20.000 dòng." })}
        <Tooltip
          title={t("aiModels.uploadFormat", {
            fallback:
              "Các cột: query_id, searched_at (có thể trống), entitlements (mã loại đối tượng nối bằng dấu |, có thể trống), priority, has_period_ticket, wallet_low, candidate_id, in_vehicle_min, wait_min, walk_min, transfers, fare_vnd, chosen. Mỗi truy vấn cần từ 2 hành trình và đúng một dòng chosen = 1.",
          })}
        >
          <QuestionCircleOutlined className="ml-2" />
        </Tooltip>
      </p>
      <Input
        value={name}
        maxLength={80}
        onChange={(event) => setName(event.target.value)}
        placeholder={t("aiModels.nameLabel", { fallback: "Tên tập" })}
        style={{ fontSize: 16 }}
        status={nameTaken ? "error" : undefined}
        className={nameTaken ? "mb-1" : "mb-3"}
      />
      {nameTaken ? <p className="mb-3 mt-0 text-sm text-danger">{t("aiModels.nameTaken", { fallback: "Đã có tên này. Hãy đặt tên khác." })}</p> : null}
      <Upload.Dragger
        accept=".csv,text/csv"
        maxCount={1}
        fileList={files}
        beforeUpload={(file) => {
          if (file.size > MAX_BYTES) {
            setError(t("aiModels.uploadTooBig", { fallback: "Tệp lớn hơn 5 MB." }))
            return Upload.LIST_IGNORE
          }
          setError(null)
          file
            .text()
            .then((text) => {
              setPreview(previewCsv(text))
              setPreviewPage(1)
            })
            .catch(() => setPreview(null))
          return false
        }}
        onRemove={() => setPreview(null)}
        onChange={({ fileList }) => setFiles(fileList.slice(-1))}
      >
        <p className="m-0 text-3xl text-primary">
          <InboxOutlined />
        </p>
        <p className="m-0 text-sm text-text">{t("aiModels.uploadDrop", { fallback: "Bấm hoặc kéo tệp .csv vào đây" })}</p>
      </Upload.Dragger>
      {files.length > 0 && preview ? (
        <div className="mt-3 flex flex-col gap-2">
          <span className="text-sm font-semibold text-text">{t("aiModels.uploadPreview", { fallback: "Xem trước tệp" })}</span>
          {preview.header.length === 0 ? (
            <Alert type="warning" showIcon title={t("aiModels.uploadEmpty", { fallback: "Tệp trống." })} />
          ) : (
            <>
              <Table<Record<string, string>>
                size="small"
                pagination={{
                  current: previewPage,
                  pageSize: PREVIEW_PAGE_SIZE,
                  showSizeChanger: false,
                  onChange: setPreviewPage,
                  showTotal: (total, range) => t("aiModels.rowRange", { fallback: "{{from}}–{{to}} / {{total}}", from: range[0], to: range[1], total }),
                }}
                scroll={{ x: true }}
                rowKey="_row"
                dataSource={preview.rows.map((cells, index) => ({ _row: String(index), ...Object.fromEntries(preview.header.map((name, i) => [name, cells[i] ?? ""])) }))}
                columns={preview.header.map((name) => ({ title: name, dataIndex: name }))}
              />
              <span className="text-xs text-text-muted">
                {t("aiModels.uploadPreviewNote", { fallback: "Chỉ để xem. Máy chủ vẫn kiểm tra cả tệp khi tải lên." })}
              </span>
            </>
          )}
        </div>
      ) : null}
      {error ? <p className="mb-0 mt-3 text-sm text-danger">{error}</p> : null}
    </Modal>
  )
}
