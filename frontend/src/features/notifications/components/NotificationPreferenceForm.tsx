"use client"

import { useEffect, useState } from "react"
import { Alert, App, Button, Checkbox, Skeleton, Switch, TimePicker } from "antd"
import dayjs from "dayjs"
import type { Dayjs } from "dayjs"
import { FormPanel, FormPanelRow, FormPanelTitle } from "../../../components/layout/FormPanel"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { getNotificationPreferences, updateEmailPreference } from "../../../services/notificationService"

const TIME_FORMAT = "HH:mm"
const WIRE_FORMAT = "HH:mm:ss"

type QuietRange = [Dayjs, Dayjs]

/**
 * A passenger's EMAIL switch and quiet hours. In-app notifications always arrive and are not listed. During quiet hours
 * an email waits until the window ends. Source: UNI-81 Q10, Q16 (c).
 */
export function NotificationPreferenceForm() {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [emailEnabled, setEmailEnabled] = useState(true)
  const [useQuietHours, setUseQuietHours] = useState(false)
  const [range, setRange] = useState<QuietRange | null>(null)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      try {
        const rows = await getNotificationPreferences()
        if (cancelled) return
        const email = rows.find((row) => row.channel === "EMAIL")
        if (email) {
          setEmailEnabled(email.enabled)
          if (email.quietHoursStart && email.quietHoursEnd) {
            setUseQuietHours(true)
            setRange([dayjs(email.quietHoursStart, WIRE_FORMAT), dayjs(email.quietHoursEnd, WIRE_FORMAT)])
          }
        }
      } catch (err) {
        if (cancelled) return
        setError(err instanceof ApiError && err.message ? err.message : t("notifications.loadError", { fallback: "Không tải được thông báo" }))
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [t])

  // Quiet hours only make sense while email is on, so they are shown, required and saved only then (UNI-81 Q10, UI review).
  const quietActive = emailEnabled && useQuietHours
  const quietIncomplete = quietActive && range === null

  const save = async () => {
    setSaving(true)
    try {
      await updateEmailPreference({
        enabled: emailEnabled,
        quietHoursStart: quietActive && range ? range[0].format(WIRE_FORMAT) : null,
        quietHoursEnd: quietActive && range ? range[1].format(WIRE_FORMAT) : null,
      })
      message.success(t("notifications.saved", { fallback: "Đã lưu cài đặt thông báo" }))
    } catch (err) {
      message.error(err instanceof ApiError && err.message ? err.message : t("notifications.saveError", { fallback: "Không lưu được cài đặt" }))
    } finally {
      setSaving(false)
    }
  }

  if (loading) {
    return (
      <FormPanel>
        <div className="p-4">
          <Skeleton active paragraph={{ rows: 3 }} />
        </div>
      </FormPanel>
    )
  }

  return (
    <FormPanel>
      <FormPanelTitle>{t("notifications.settingsTitle", { fallback: "Cài đặt thông báo" })}</FormPanelTitle>
      {error ? (
        <div className="p-4">
          <Alert type="error" showIcon message={error} />
        </div>
      ) : null}
      <FormPanelRow label={t("notifications.inAppLabel", { fallback: "Thông báo trong ứng dụng" })}>
        <span className="text-sm" style={{ color: "var(--color-text-muted)" }}>
          {t("notifications.inAppAlways", { fallback: "Luôn bật" })}
        </span>
      </FormPanelRow>
      <FormPanelRow label={t("notifications.emailLabel", { fallback: "Nhận thông báo qua email" })}>
        <Switch checked={emailEnabled} onChange={setEmailEnabled} aria-label={t("notifications.emailLabel", { fallback: "Nhận thông báo qua email" })} />
      </FormPanelRow>
      {emailEnabled ? (
        <div className="flex flex-col gap-3 px-4 py-3 sm:px-5" style={{ borderBottom: "1px solid var(--color-border)" }}>
          <Checkbox checked={useQuietHours} onChange={(event) => setUseQuietHours(event.target.checked)}>
            {t("notifications.quietHours", { fallback: "Đặt giờ yên tĩnh cho email" })}
          </Checkbox>
          {useQuietHours ? (
            <>
              <TimePicker.RangePicker
                format={TIME_FORMAT}
                minuteStep={5}
                value={range}
                onChange={(value) => setRange(value && value[0] && value[1] ? [value[0], value[1]] : null)}
                aria-label={t("notifications.quietHours", { fallback: "Đặt giờ yên tĩnh cho email" })}
              />
              <span className="text-xs" style={{ color: "var(--color-text-muted)" }}>
                {t("notifications.quietHoursHint", { fallback: "Giờ Việt Nam. Trong khung giờ này email được giữ lại và gửi khi hết giờ yên tĩnh." })}
              </span>
            </>
          ) : null}
        </div>
      ) : null}
      <div className="flex justify-end px-4 py-3 sm:px-5">
        <Button type="primary" loading={saving} disabled={quietIncomplete} onClick={() => void save()}>
          {t("notifications.save", { fallback: "Lưu cài đặt" })}
        </Button>
      </div>
    </FormPanel>
  )
}
