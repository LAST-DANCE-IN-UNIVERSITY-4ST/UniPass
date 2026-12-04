"use client"

import { useEffect, useState } from "react"
import { App, Form, Input, Modal } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { renameDataset } from "../../../services/aiModelService"
import type { DatasetCard } from "../../../types/aiModel"
import { isNameTaken } from "../lib/modelView"

type FormValues = { name: string }

type EditDatasetModalProps = {
  dataset: DatasetCard | null
  /** Names of the other datasets, so a name already used is refused at once (SPECS 1.47). */
  otherNames: readonly string[]
  onClose: () => void
  onSaved: (card: DatasetCard) => void
}

/** Renames a dataset (80 characters); its rows do not change. UNI-91 SPECS 1.47, Q81. */
export function EditDatasetModal({ dataset, otherNames, onClose, onSaved }: EditDatasetModalProps) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [form] = Form.useForm<FormValues>()
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (dataset) {
      form.setFieldsValue({ name: dataset.name })
    }
  }, [dataset, form])

  const submit = async (values: FormValues) => {
    if (!dataset) {
      return
    }
    setBusy(true)
    try {
      const saved = await renameDataset(dataset.datasetId, values.name.trim())
      message.success(t("aiModels.saved", { fallback: "Đã lưu." }))
      onSaved(saved)
    } catch (err) {
      message.error(err instanceof ApiError && err.message ? err.message : t("aiModels.saveError", { fallback: "Không lưu được." }))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal
      open={dataset !== null}
      onCancel={onClose}
      title={t("aiModels.editDatasetTitle", { fallback: "Đổi tên tập dữ liệu" })}
      okText={t("common.save", { fallback: "Lưu" })}
      cancelText={t("common.cancel", { fallback: "Hủy" })}
      okButtonProps={{ loading: busy }}
      onOk={() => form.submit()}
      width="min(480px, calc(100vw - 24px))"
      destroyOnHidden
    >
      <Form<FormValues> form={form} layout="vertical" onFinish={submit}>
        <Form.Item
          name="name"
          label={t("aiModels.nameLabel", { fallback: "Tên tập" })}
          rules={[
            { required: true, whitespace: true, message: t("aiModels.nameRequired", { fallback: "Hãy nhập tên." }) },
            { max: 80 },
            {
              validator: (_, value: string | undefined) =>
                isNameTaken(value ?? "", otherNames) ? Promise.reject(new Error(t("aiModels.nameTaken", { fallback: "Đã có tên này. Hãy đặt tên khác." }))) : Promise.resolve(),
            },
          ]}
        >
          <Input maxLength={80} showCount style={{ fontSize: 16 }} />
        </Form.Item>
      </Form>
    </Modal>
  )
}
