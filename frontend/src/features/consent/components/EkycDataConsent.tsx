"use client"

import { Checkbox } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"

const TERMS_SCROLL_ID = "ekyc-consent-terms"

export function useEkycConsentSections() {
  const { t } = useTranslation()
  return [
    {
      title: t("privacy.ekycScopeTitle", { fallback: "1. Phạm vi thu thập và xử lý dữ liệu cá nhân" }),
      body: t("privacy.ekycScopeBody", {
        fallback:
          "Trung tâm thu thập và xử lý dữ liệu cá nhân cơ bản và dữ liệu cá nhân nhạy cảm của Quý khách, bao gồm thông tin định danh, thông tin liên lạc, dữ liệu sinh trắc học... phục vụ xác thực danh tính và các dữ liệu phát sinh trong quá trình Quý khách sử dụng dịch vụ trên ứng dụng.",
      }),
    },
    {
      title: t("privacy.ekycPurposeTitle", { fallback: "2. Mục đích xử lý dữ liệu cá nhân" }),
      body: t("privacy.ekycPurposeBody", {
        fallback:
          "Dữ liệu cá nhân của Quý khách được Trung tâm xử lý nhằm thực hiện các mục đích sau: Xác thực danh tính và cung cấp dịch vụ thẻ vé giao thông; vận hành, quản lý và nâng cao chất lượng ứng dụng; điều hành hệ thống giao thông công cộng; phòng, chống gian lận và bảo đảm an ninh hệ thống; thực hiện các nghĩa vụ theo quy định của pháp luật và yêu cầu của cơ quan nhà nước có thẩm quyền.",
      }),
    },
    {
      title: t("privacy.ekycRightsTitle", { fallback: "3. Quyền của Quý khách đối với dữ liệu cá nhân" }),
      body: t("privacy.ekycRightsBody", {
        fallback:
          "Quý khách có đầy đủ các quyền của chủ thể dữ liệu cá nhân theo quy định của Luật Bảo vệ dữ liệu cá nhân số 91/2025/QH15, bao gồm quyền được biết, quyền đồng ý, quyền truy cập, quyền chỉnh sửa, quyền rút lại sự đồng ý, quyền xóa dữ liệu, quyền hạn chế xử lý, quyền phản đối xử lý và quyền khiếu nại, tố cáo.",
      }),
    },
  ]
}

type ScrollProps = {
  showIntro?: boolean
  scrollId?: string
  maxHeightClass?: string
}

export function EkycTermsScroll({ showIntro = true, scrollId = TERMS_SCROLL_ID, maxHeightClass = "max-h-40" }: ScrollProps) {
  const { t } = useTranslation()
  const sections = useEkycConsentSections()

  return (
    <div className="flex flex-col gap-3">
      {showIntro ? (
        <p className="m-0 text-sm leading-relaxed text-text">
          {t("privacy.ekycIntro", {
            fallback:
              "Từ ngày 01/06/2026, Trung tâm Quản lý và Điều hành Giao thông Thành phố Hà Nội yêu cầu tất cả tài khoản sử dụng dịch vụ thẻ vé giao thông công cộng phải được định danh (eKYC).",
          })}
        </p>
      ) : null}
      <div
        id={scrollId}
        className={`overflow-y-auto rounded-lg border border-primary p-3 text-sm leading-relaxed text-text ${maxHeightClass}`}
      >
        <p className="m-0 mb-3">
          {t("privacy.ekycLead", {
            fallback:
              "Để đăng ký, xác thực và sử dụng dịch vụ trên ứng dụng UniPass, Trung tâm Quản lý và Điều hành Giao thông Thành phố Hà Nội (sau đây gọi là “Trung tâm”) cần thu thập, xử lý một số dữ liệu cá nhân của Quý khách theo Luật Bảo vệ dữ liệu cá nhân số 91/2025/QH15 và Nghị định số 356/2025/NĐ-CP.",
          })}
        </p>
        {sections.map((section) => (
          <section key={section.title} className="mb-3 last:mb-0">
            <h3 className="m-0 mb-1 text-sm font-bold text-text">{section.title}</h3>
            <p className="m-0">{section.body}</p>
          </section>
        ))}
      </div>
    </div>
  )
}

type CheckboxProps = {
  checked: boolean
  onChange: (checked: boolean) => void
  disabled?: boolean
  termsScrollId?: string
}

export function EkycConsentCheckbox({ checked, onChange, disabled = false, termsScrollId = TERMS_SCROLL_ID }: CheckboxProps) {
  const { t } = useTranslation()

  return (
    <Checkbox checked={checked} disabled={disabled} onChange={(event) => onChange(event.target.checked)} className="items-start">
      <span className="text-sm leading-relaxed text-text">
        {t("privacy.ekycCheckBefore", { fallback: "Tôi đã đọc, hiểu " })}
        <button
          type="button"
          className="cursor-pointer border-0 bg-transparent p-0 text-sm font-semibold text-primary"
          onClick={(event) => {
            event.preventDefault()
            event.stopPropagation()
            document.getElementById(termsScrollId)?.scrollIntoView({ block: "nearest" })
          }}
        >
          {t("privacy.ekycCheckLink", { fallback: "Chính sách bảo mật" })}
        </button>
        {t("privacy.ekycCheckAfter", {
          fallback:
            " và đồng ý cho phép Trung tâm Quản lý và Điều hành giao thông Thành phố Hà Nội thu thập, xử lý dữ liệu cá nhân của tôi để đăng ký, xác thực và cung cấp dịch vụ thẻ vé giao thông.",
        })}
      </span>
    </Checkbox>
  )
}