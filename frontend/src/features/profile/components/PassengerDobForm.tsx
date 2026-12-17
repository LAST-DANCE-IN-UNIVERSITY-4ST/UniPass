"use client"

import { useState } from "react"
import { Alert, Button, Input, Space, Typography } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { updateDateOfBirth } from "../../../services/passengerProfileService"

export function PassengerDobForm() {
  const { t } = useTranslation()
  const [value, setValue] = useState("")
  const [saving, setSaving] = useState(false)
  const [message, setMessage] = useState<{ type: "success" | "error"; text: string } | null>(null)

  const onSave = async () => {
    if (!value) return
    setSaving(true)
    setMessage(null)
    try {
      await updateDateOfBirth(value)
      setMessage({
        type: "success",
        text: t("profile.dobSaved", { fallback: "Đã lưu ngày sinh. Quyền lợi miễn giảm được cập nhật vào đêm." }),
      })
    } catch (err) {
      setMessage({
        type: "error",
        text:
          err instanceof ApiError
            ? err.message
            : t("profile.dobError", { fallback: "Không lưu được ngày sinh." }),
      })
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="space-y-3">
      <Typography.Paragraph className="!mb-0 text-sm text-text-muted">
        {t("profile.dobHint", {
          fallback: "Ngày sinh dùng để cấp miễn giảm theo tuổi (≥60, dưới 6).",
        })}
      </Typography.Paragraph>
      <Space wrap>
        <Input
          type="date"
          value={value}
          onChange={(e) => setValue(e.target.value)}
          aria-label={t("profile.dateOfBirth", { fallback: "Ngày sinh" })}
          className="max-w-[12rem]"
        />
        <Button type="primary" disabled={!value} loading={saving} onClick={() => void onSave()}>
          {t("common.save", { fallback: "Lưu" })}
        </Button>
      </Space>
      {message ? <Alert type={message.type} showIcon message={message.text} /> : null}
    </div>
  )
}
