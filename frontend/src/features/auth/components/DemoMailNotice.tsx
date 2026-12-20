"use client"

import { MailOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export const DEMO_MAIL_SINK = process.env.NEXT_PUBLIC_DEMO_MAIL_SINK === "true"

export function DemoMailNotice() {
  const { t } = useTranslation()
  return (
    <div role="note" className="mt-2 flex items-start gap-2 rounded-md bg-surface-muted px-3 py-2 text-sm leading-5 text-text">
      <MailOutlined className="mt-0.5 text-base text-primary" aria-hidden />
      <p className="m-0">
        <strong className="mr-1 rounded bg-primary/10 px-1.5 py-0.5 text-xs text-primary">{t("auth.demoMail.title", { fallback: "Bản demo" })}</strong>{" "}
        {t("auth.demoMail.notice", {
          fallback: "Chỉ dùng dữ liệu thử. Email dùng để đăng nhập. Mã OTP và mọi thư đều về hộp thư demo chung của UniPass.",
        })}
      </p>
    </div>
  )
}
