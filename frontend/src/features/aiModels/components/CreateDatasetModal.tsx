"use client"

import { useState } from "react"
import { QuestionCircleOutlined } from "@ant-design/icons"
import { App, Form, Input, InputNumber, Modal, Tooltip } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { simulateDataset } from "../../../services/aiModelService"
import { GROUPS, type DatasetCard, type PassengerGroup } from "../../../types/aiModel"
import { groupName } from "../lib/labels"
import { isNameTaken } from "../lib/modelView"

type FormValues = { name: string; nQueries: number; seed: number } & Record<PassengerGroup, number>

type CreateDatasetModalProps = {
  open: boolean
  /** The most queries the real candidates can give (the size of the original dataset). */
  maxQueries: number
  /** Names of the datasets that exist, so a name already used is refused at once (SPECS 1.47). */
  existingNames: readonly string[]
  onClose: () => void
  onCreated: (card: DatasetCard) => void
}

/** Makes a simulated dataset: how many queries, what share of each passenger group, and the seed. UNI-91 SPECS 1.38. */
export function CreateDatasetModal({ open, maxQueries, existingNames, onClose, onCreated }: CreateDatasetModalProps) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [form] = Form.useForm<FormValues>()
  const [busy, setBusy] = useState(false)
  const values = Form.useWatch([], form)
  const total = GROUPS.reduce((sum, g) => sum + Number(values?.[g] ?? 0), 0)
  // The real journey searches are drawn without repeating, so no more than `maxQueries` can be asked for (SPECS 1.38).
  const asked = Number(values?.nQueries ?? 0)
  const outOfRange = asked < 2 || asked > maxQueries
  const nameTaken = isNameTaken(String(values?.name ?? ""), existingNames)

  const submit = async (v: FormValues) => {
    setBusy(true)
    try {
      const card = await simulateDataset({
        name: v.name ?? "",
        nQueries: v.nQueries,
        seed: v.seed,
        shares: { STUDENT: v.STUDENT, OFFICE: v.OFFICE, PASS: v.PASS, SENIOR: v.SENIOR },
      })
      message.success(t("aiModels.createDone", { fallback: "Đã tạo tập dữ liệu {{name}}.", name: card.name }))
      onCreated(card)
      form.resetFields()
    } catch (err) {
      message.error(err instanceof ApiError && err.message ? err.message : t("aiModels.createError", { fallback: "Không tạo được tập dữ liệu." }))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal
      open={open}
      onCancel={onClose}
      title={t("aiModels.createTitle", { fallback: "Tạo tập dữ liệu mô phỏng" })}
      okText={t("aiModels.create", { fallback: "Tạo tập" })}
      cancelText={t("common.cancel", { fallback: "Hủy" })}
      okButtonProps={{ disabled: Math.abs(total - 100) > 0.01 || outOfRange || nameTaken, loading: busy }}
      onOk={() => form.submit()}
      width="min(560px, calc(100vw - 24px))"
    >
      <p className="mt-0 text-sm text-text-muted">{t("aiModels.createHelp", { fallback: "Chọn số truy vấn và tỉ lệ từng nhóm khách ảo." })}</p>
      <Form<FormValues>
        form={form}
        layout="vertical"
        onFinish={submit}
        initialValues={{ name: "", nQueries: Math.min(200, maxQueries), seed: 42, STUDENT: 30, OFFICE: 25, PASS: 20, SENIOR: 25 }}
      >
        <Form.Item
          name="name"
          label={t("aiModels.nameLabel", { fallback: "Tên tập" })}
          rules={[
            {
              validator: (_, value: string | undefined) =>
                isNameTaken(value ?? "", existingNames) ? Promise.reject(new Error(t("aiModels.nameTaken", { fallback: "Đã có tên này. Hãy đặt tên khác." }))) : Promise.resolve(),
            },
          ]}
        >
          <Input maxLength={80} style={{ fontSize: 16 }} />
        </Form.Item>
        <Form.Item
          name="nQueries"
          label={
            <span>
              {t("aiModels.nQueriesLabel", { fallback: "Số truy vấn (tối đa {{max}})", max: maxQueries })}
              <Tooltip
                title={t("aiModels.nQueriesTip", {
                  fallback:
                    "Hệ thống bốc ngẫu nhiên, không lặp lại, từ {{max}} lượt tìm đường thật đã thu thập (mỗi lượt có từ 2 hành trình để chọn). Vì vậy không thể lấy nhiều hơn {{max}}.",
                  max: maxQueries,
                })}
              >
                <QuestionCircleOutlined className="ml-2 text-text-muted" />
              </Tooltip>
            </span>
          }
          validateFirst
          rules={[
            { required: true },
            {
              validator: (_, value: number | null) =>
                value !== null && value !== undefined && (value < 2 || value > maxQueries)
                  ? Promise.reject(new Error(t("aiModels.nQueriesRange", { fallback: "Chỉ có {{max}} lượt tìm đường thật để lấy. Nhập số từ 2 đến {{max}}.", max: maxQueries })))
                  : Promise.resolve(),
            },
          ]}
        >
          <InputNumber precision={0} className="w-full" style={{ fontSize: 16 }} />
        </Form.Item>
        <div className="grid grid-cols-2 gap-x-3">
          {GROUPS.map((g) => (
            <Form.Item key={g} name={g} label={t("aiModels.shareLabel", { fallback: "{{group}} (%)", group: groupName(g, t) })} rules={[{ required: true }]}>
              <InputNumber min={0} max={100} className="w-full" style={{ fontSize: 16 }} />
            </Form.Item>
          ))}
        </div>
        <p className={`mt-0 text-sm ${Math.abs(total - 100) > 0.01 ? "text-danger" : "text-text-muted"}`}>
          {t("aiModels.shareTotal", { fallback: "Tổng các tỉ lệ: {{n}}% (phải bằng 100%).", n: total })}
        </p>
        <Form.Item
          name="seed"
          label={
            <span>
              {t("aiModels.seedLabel", { fallback: "Hạt giống ngẫu nhiên" })}
              <Tooltip
                title={t("aiModels.seedTip", {
                  fallback:
                    "Con số quyết định cách bốc thăm khi tạo tập: chọn truy vấn nào và khách ảo chọn hành trình nào. Cùng con số cho ra đúng cùng một tập; đổi con số ra tập khác. Không cần đổi nếu không có lý do.",
                })}
              >
                <QuestionCircleOutlined className="ml-2 text-text-muted" />
              </Tooltip>
            </span>
          }
          rules={[{ required: true }]}
        >
          <InputNumber precision={0} className="w-full" style={{ fontSize: 16 }} />
        </Form.Item>
      </Form>
    </Modal>
  )
}
