"use client"

import React, { useState } from "react"
import { useRouter } from "next/navigation"
import { Alert, Button, Form, Input, message } from "antd"
import { LockOutlined, LogoutOutlined } from "@ant-design/icons"
import { LanguageSwitcher } from "../../../components/LanguageSwitcher"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { changePassword, getCurrentUser, logout } from "../../../services/authService"
import { useAuthStore } from "../../../stores/authStore"
import { authErrorMessage } from "../lib/authErrorMessage"
import { destinationFor } from "../lib/destination"
import { PasswordPolicyHint, newPasswordRule } from "./PasswordPolicyHint"

interface ChangePasswordValues {
  currentPassword: string
  newPassword: string
  confirmPassword: string
}

export interface ChangePasswordFormProps {
  inAppShell?: boolean
}

/**
 * Change password while logged in; required before anything else when `mustChangePassword` is set.
 * Also holds the logout button until an app shell exists (srs-01 UP-IAM-23, 25, 27; UNI-14 SPECS §1.7, Q19).
 */
export function ChangePasswordForm({ inAppShell = false }: ChangePasswordFormProps = {}) {
  const { t } = useTranslation()
  const router = useRouter()
  const mustChange = useAuthStore((s) => s.status === "passwordChangeRequired")
  const [form] = Form.useForm<ChangePasswordValues>()
  const newPassword = Form.useWatch("newPassword", form) ?? ""
  const [messageApi, messageHolder] = message.useMessage()
  const [loading, setLoading] = useState<boolean>(false)
  const [error, setError] = useState<string | null>(null)

  // After the change the server clears MustChangePassword; the fresh user decides where to go (SPECS §1.7 mục 27).
  const submit = async (values: ChangePasswordValues) => {
    setLoading(true)
    setError(null)
    try {
      await changePassword({ currentPassword: values.currentPassword, newPassword: values.newPassword })
      form.resetFields()
      const user = await getCurrentUser()
      useAuthStore.getState().signedIn(user)
      void messageApi.success(t("auth.changePassword.success", { fallback: "Đã đổi mật khẩu." }))
      router.replace(destinationFor(user))
    } catch (err) {
      setError(authErrorMessage(err, t))
    } finally {
      setLoading(false)
    }
  }

  // Logout deletes the server session at once (UP-IAM-25; SPECS §1.7 mục 29). The page forgets the user only after
  // the server confirms; on a failure the user stays and sees why, since the session may still work (SPECS §6.1 R2).
  const signOut = async () => {
    setLoading(true)
    setError(null)
    try {
      await logout()
      useAuthStore.getState().anonymous(true)
      router.replace("/login")
    } catch (err) {
      setError(authErrorMessage(err, t))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className={inAppShell ? "w-full" : "w-full h-full flex flex-col justify-between"}>
      {messageHolder}
      {!inAppShell && (
        <div className="flex justify-end mb-2 shrink-0">
          <LanguageSwitcher />
        </div>
      )}

      <div className={inAppShell ? "w-full py-1" : "w-full max-w-md mx-auto my-auto py-2"}>
        {!inAppShell && (
          <div className="mb-5">
            <h1 className="text-2xl sm:text-3xl font-bold text-primary tracking-tight m-0">
              {t("auth.changePassword.title", { fallback: "Đổi mật khẩu" })}
            </h1>
          </div>
        )}

        {mustChange && (
          <Alert
            type="warning"
            showIcon
            title={t("auth.changePassword.required", {
              fallback: "Bạn cần đổi mật khẩu trước khi dùng chức năng khác.",
            })}
            className="mb-4"
          />
        )}

        {error && <Alert type="error" showIcon title={error} className="mb-4" />}

        <Form<ChangePasswordValues> form={form} layout="vertical" onFinish={submit} requiredMark={false}>
          <Form.Item
            name="currentPassword"
            label={t("auth.changePassword.currentLabel", { fallback: "Mật khẩu hiện tại" })}
            rules={[{ required: true, message: t("auth.password.required", { fallback: "Nhập mật khẩu" }) }]}
          >
            <Input.Password
              size="large"
              prefix={<LockOutlined className="text-text-muted" aria-hidden />}
              autoComplete="current-password"
              className="min-h-12"
            />
          </Form.Item>

          <Form.Item
            name="newPassword"
            label={t("auth.changePassword.newLabel", { fallback: "Mật khẩu mới" })}
            extra={<PasswordPolicyHint password={newPassword} />}
            dependencies={["currentPassword"]}
            rules={[
              { required: true, message: t("auth.password.required", { fallback: "Nhập mật khẩu" }) },
              newPasswordRule(t),
              ({ getFieldValue }) => ({
                validator: (_, value: string | undefined) =>
                  !value || getFieldValue("currentPassword") !== value
                    ? Promise.resolve()
                    : Promise.reject(
                        new Error(t("auth.changePassword.sameAsCurrent", { fallback: "Mật khẩu mới phải khác mật khẩu hiện tại" })),
                      ),
              }),
            ]}
          >
            <Input.Password
              size="large"
              prefix={<LockOutlined className="text-text-muted" aria-hidden />}
              autoComplete="new-password"
              className="min-h-12"
            />
          </Form.Item>

          <Form.Item
            name="confirmPassword"
            label={t("auth.changePassword.confirmLabel", { fallback: "Nhập lại mật khẩu mới" })}
            dependencies={["newPassword"]}
            rules={[
              { required: true, message: t("auth.password.confirmRequired", { fallback: "Nhập lại mật khẩu" }) },
              ({ getFieldValue }) => ({
                validator: (_, value: string | undefined) =>
                  !value || getFieldValue("newPassword") === value
                    ? Promise.resolve()
                    : Promise.reject(new Error(t("auth.password.mismatch", { fallback: "Hai mật khẩu không khớp" }))),
              }),
            ]}
          >
            <Input.Password
              size="large"
              prefix={<LockOutlined className="text-text-muted" aria-hidden />}
              autoComplete="new-password"
              className="min-h-12"
            />
          </Form.Item>

          <Button type="primary" htmlType="submit" size="large" block loading={loading} className="min-h-12 font-medium">
            {t("auth.changePassword.submit", { fallback: "Đổi mật khẩu" })}
          </Button>
        </Form>

        {!inAppShell && (
          <Button
            size="large"
            block
            icon={<LogoutOutlined aria-hidden />}
            onClick={() => void signOut()}
            disabled={loading}
            className="min-h-12 mt-3"
          >
            {t("auth.logout", { fallback: "Đăng xuất" })}
          </Button>
        )}
      </div>
    </div>
  )
}
