"use client"

import { useState } from "react"
import { Button, Checkbox, Modal } from "antd"
import { SafetyCertificateOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { PRIVACY_POLICY_VERSION } from "../../../lib/policy/privacyPolicy"

type ConsentProps = {
  checked: boolean
  onChange: (checked: boolean) => void
  disabled?: boolean
}

/**
 * The consent block above a Submit button: one checkbox, unticked, and a link that opens the policy in a window on the same
 * screen, so the photos already chosen stay. Source: UNI-97 Q81; NĐ 13/2023/NĐ-CP.
 */
export function PrivacyConsent({ checked, onChange, disabled = false }: ConsentProps) {
  const { t } = useTranslation()
  const [open, setOpen] = useState(false)

  const sections = [
    {
      title: t("privacy.dataTitle", { fallback: "Dữ liệu được thu thập" }),
      body: t("privacy.dataBody", {
        fallback: "Ảnh căn cước công dân, ảnh chân dung và giấy tờ chứng minh đối tượng miễn, giảm giá vé mà bạn tải lên.",
      }),
    },
    {
      title: t("privacy.purposeTitle", { fallback: "Mục đích sử dụng" }),
      body: t("privacy.purposeBody", {
        fallback: "Chỉ để kiểm tra danh tính và điều kiện được miễn, giảm giá vé. Dữ liệu không dùng cho mục đích khác.",
      }),
    },
    {
      title: t("privacy.keepTitle", { fallback: "Thời gian lưu và quyền của bạn" }),
      body: t("privacy.keepBody", {
        fallback:
          "Dữ liệu được lưu đến khi hết mục đích xét duyệt. Theo Nghị định 13/2023/NĐ-CP, bạn có quyền yêu cầu xóa dữ liệu của mình. Hãy gửi yêu cầu qua bộ phận hỗ trợ của UniPass.",
      }),
    },
  ]

  return (
    <div className="rounded-xl border border-border bg-surface-muted p-3">
      <Checkbox checked={checked} disabled={disabled} onChange={(event) => onChange(event.target.checked)}>
        <span className="text-sm text-text">
          {t("privacy.consentBefore", { fallback: "Tôi đã đọc và đồng ý với " })}
          <button
            type="button"
            className="cursor-pointer border-0 bg-transparent p-0 text-sm font-semibold text-primary underline"
            onClick={(event) => {
              event.preventDefault()
              event.stopPropagation()
              setOpen(true)
            }}
          >
            {t("privacy.linkText", { fallback: "Chính sách bảo mật dữ liệu cá nhân" })}
          </button>
          {t("privacy.consentAfter", {
            fallback: " để hệ thống xác thực thông tin định danh và quyền miễn giảm.",
          })}
        </span>
      </Checkbox>
      <Modal
        open={open}
        centered
        onCancel={() => setOpen(false)}
        title={t("privacy.modalTitle", { fallback: "Chính sách bảo mật dữ liệu cá nhân" })}
        footer={
          <Button type="primary" onClick={() => setOpen(false)}>
            {t("privacy.understood", { fallback: "Đã hiểu" })}
          </Button>
        }
      >
        <div className="flex flex-col gap-4">
          {sections.map((section) => (
            <section key={section.title}>
              <h3 className="m-0 mb-1 text-sm font-bold text-text">{section.title}</h3>
              <p className="m-0 text-sm leading-relaxed text-text-muted">{section.body}</p>
            </section>
          ))}
          <p className="m-0 text-xs text-text-muted">
            {t("privacy.versionLabel", { fallback: "Phiên bản" })} {PRIVACY_POLICY_VERSION}
          </p>
        </div>
      </Modal>
    </div>
  )
}

/** The small note under the photo area: where the photos go, and that they are used only to review. */
export function PhotoPrivacyNote() {
  const { t } = useTranslation()
  return (
    <p className="m-0 inline-flex items-start gap-1.5 text-xs text-text-muted">
      <SafetyCertificateOutlined aria-hidden className="mt-0.5" />
      <span>
        {t("privacy.photoNote", {
          fallback: "Ảnh căn cước và giấy tờ của bạn được lưu ở nơi cần quyền truy cập và chỉ dùng để xét duyệt đối tượng sử dụng dịch vụ.",
        })}
      </span>
    </p>
  )
}
