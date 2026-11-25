"use client"

import { useState } from "react"
import { InboxOutlined, QuestionCircleOutlined } from "@ant-design/icons"
import { App, Input, Modal, Tooltip, Upload } from "antd"
import type { UploadFile } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { uploadDataset } from "../../../services/aiModelService"
import type { DatasetCard } from "../../../types/aiModel"
import { isNameTaken } from "../lib/modelView"

const MAX_BYTES = 5 * 1024 * 1024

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
  const nameTaken = isNameTaken(name, existingNames)

  const close = () => {
    setFiles([])
    setName("")
    setError(null)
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
      width="min(560px, calc(100vw - 24px))"
    >
      <p className="mt-0 text-sm text-text-muted">
        {t("aiModels.uploadHelp", { fallback: "Tệp .csv, tối đa 5 MB và 20.000 dòng." })}
        <Tooltip
          title={t("aiModels.uploadFormat", {
            fallback:
              "Các cột: query_id, group, priority, has_period_ticket, wallet_low, candidate_id, in_vehicle_min, wait_min, walk_min, transfers, fare_vnd, chosen. Mỗi truy vấn cần từ 2 hành trình và đúng một dòng chosen = 1.",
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
          return false
        }}
        onChange={({ fileList }) => setFiles(fileList.slice(-1))}
      >
        <p className="m-0 text-3xl text-primary">
          <InboxOutlined />
        </p>
        <p className="m-0 text-sm text-text">{t("aiModels.uploadDrop", { fallback: "Bấm hoặc kéo tệp .csv vào đây" })}</p>
      </Upload.Dragger>
      {error ? <p className="mb-0 mt-3 text-sm text-danger">{error}</p> : null}
    </Modal>
  )
}
