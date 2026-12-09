"use client"

import { useEffect, useState } from "react"
import { App, Form, Input, Modal } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { updateVersion } from "../../../services/aiModelService"
import type { JourneyModelCard } from "../../../types/aiModel"
import { isNameTaken } from "../lib/modelView"

type FormValues = { label: string; description: string }

type EditVersionModalProps = {
  card: JourneyModelCard | null
  /** Display names of the other versions, so a name already used is refused at once (SPECS 1.47). */
  otherLabels: readonly string[]
  onClose: () => void
  onSaved: (card: JourneyModelCard) => void
}

/** Edits the display name (80 characters) and the note (300) of a version; nothing else about it changes. UNI-91 SPECS 1.45. */
export function EditVersionModal({ card, otherLabels, onClose, onSaved }: EditVersionModalProps) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [form] = Form.useForm<FormValues>()
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (card) {
      form.setFieldsValue({ label: card.label, description: card.description ?? undefined })
    }
  }, [card, form])

  const submit = async (values: FormValues) => {
    if (!card) {
      return
    }
    setBusy(true)
    try {
      const saved = await updateVersion(card.versionId, { label: values.label ?? "", description: values.description ?? "" })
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
      open={card !== null}
      onCancel={onClose}
      title={t("aiModels.editTitle", { fallback: "Sửa phiên bản {{v}}", v: card?.modelVersion ?? "" })}
      okText={t("common.save", { fallback: "Lưu" })}
      cancelText={t("common.cancel", { fallback: "Hủy" })}
      okButtonProps={{ loading: busy }}
      onOk={() => form.submit()}
      width="min(520px, calc(100vw - 24px))"
      destroyOnHidden
    >
      <Form<FormValues> form={form} layout="vertical" onFinish={submit}>
        <Form.Item name="label" label={t("aiModels.labelLabel", { fallback: "Tên hiển thị" })} rules={[
            { max: 80 },
            {
              validator: (_, value: string | undefined) =>
                isNameTaken(value ?? "", otherLabels) ? Promise.reject(new Error(t("aiModels.nameTaken", { fallback: "Đã có tên này. Hãy đặt tên khác." }))) : Promise.resolve(),
            },
          ]}
        >
          <Input maxLength={80} showCount style={{ fontSize: 16 }} />
        </Form.Item>
        <Form.Item name="description" label={t("aiModels.descriptionLabel", { fallback: "Ghi chú" })} rules={[{ max: 300 }]}>
          <Input.TextArea maxLength={300} showCount rows={4} style={{ fontSize: 16 }} />
        </Form.Item>
      </Form>
    </Modal>
  )
}
