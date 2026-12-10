"use client"

import { useCallback, useEffect, useState } from "react"
import Link from "next/link"
import { Alert, App, Button, Card, Descriptions, Form, Input, Popconfirm, Segmented, Select, Space, Spin } from "antd"
import { DeleteOutlined, IdcardOutlined, PhoneOutlined, SaveOutlined } from "@ant-design/icons"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { getMyIdentityStatus, listMyIdentities } from "../../../services/identityService"
import { ProfileIdentityDetailModal } from "./ProfileIdentityDetailModal"
import { getMyProfile, updateMyProfile } from "../../../services/passengerProfileService"
import type { PassengerIdentityApplicationDto, PassengerIdentityStatusDto } from "../../../types/identity"
import type { PassengerProfileDto, UpdateProfileBody } from "../../../types/passengerProfile"

type Translate = (key: string, options?: { fallback?: string; [name: string]: unknown }) => string

// The rider never reads a server sentence here: a technical message would look like the system broke. A known case gets its own
// kind words, everything else a gentle "try again" (UNI-90).
function kindMessage(err: unknown, t: Translate, fallbackKey: string, fallback: string): string {
  if (err instanceof ApiError && err.status === 409) {
    return t("profile.edit.errLocked", { fallback: "Thông tin này đã được lưu và không thể thay đổi." })
  }
  if (err instanceof ApiError && err.status === 400) {
    return t("profile.edit.errInvalid", { fallback: "Thông tin chưa hợp lệ. Vui lòng kiểm tra lại." })
  }
  return t(fallbackKey, { fallback })
}

type FormValues = { phoneNumber: string; gender: "MALE" | "FEMALE" | "OTHER" | undefined; preferredLanguage: "vi" | "en" }

/**
 * Profile of a passenger who already has an identity (UNI-90). The name, the date of birth and the ID number belong to the citizen
 * ID and are shown, not edited (the date of birth can be added once). Contact details are added, changed or removed here: phone,
 * gender and language. A rider without an identity is sent to the home page, where buying a ticket walks through verification.
 */
export function ProfileEditor() {
  const { t, locale, setLocale } = useTranslation()
  const { message } = App.useApp()
  const [form] = Form.useForm<FormValues>()
  const [profile, setProfile] = useState<PassengerProfileDto | null>(null)
  const [identity, setIdentity] = useState<PassengerIdentityStatusDto | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [dob, setDob] = useState("")
  const [error, setError] = useState<string | null>(null)
  const [loadFailed, setLoadFailed] = useState(false)
  const [identityDetail, setIdentityDetail] = useState<PassengerIdentityApplicationDto | null>(null)
  const [openingDetail, setOpeningDetail] = useState(false)

  const load = useCallback(async () => {
    setError(null)
    setLoadFailed(false)
    try {
      const [loaded, status] = await Promise.all([getMyProfile(), getMyIdentityStatus().catch(() => null)])
      setProfile(loaded)
      setIdentity(status)
      form.setFieldsValue({ phoneNumber: "", gender: loaded.gender ?? undefined, preferredLanguage: loaded.preferredLanguage })
    } catch (err) {
      setLoadFailed(true)
    } finally {
      setLoading(false)
    }
  }, [form, t])

  useEffect(() => {
    void load()
  }, [load])

  const apply = async (body: UpdateProfileBody, done: string) => {
    setSaving(true)
    setError(null)
    try {
      const saved = await updateMyProfile(body)
      setProfile(saved)
      form.setFieldsValue({ phoneNumber: "", gender: saved.gender ?? undefined, preferredLanguage: saved.preferredLanguage })
      if (body.preferredLanguage) setLocale(body.preferredLanguage)
      void message.success(done)
    } catch (err) {
      setError(kindMessage(err, t, "profile.edit.saveError", "Chưa lưu được thông tin. Vui lòng thử lại."))
    } finally {
      setSaving(false)
    }
  }

  const save = (values: FormValues) => {
    if (!profile) return
    const body: UpdateProfileBody = {}
    if (values.phoneNumber.trim()) body.phoneNumber = values.phoneNumber.trim()
    if ((values.gender ?? null) !== profile.gender) body.gender = values.gender ?? ""
    if (values.preferredLanguage !== profile.preferredLanguage) body.preferredLanguage = values.preferredLanguage
    if (Object.keys(body).length === 0) {
      void message.info(t("profile.edit.nothingChanged", { fallback: "Chưa có thay đổi nào." }))
      return
    }
    void apply(body, t("profile.edit.saved", { fallback: "Đã lưu thông tin." }))
  }

  if (loading) {
    return (
      <div className="flex justify-center p-10">
        <Spin />
      </div>
    )
  }

  const hasIdentity =
    identity !== null && (identity.verifiedEnoughForEntitlement || identity.reviewStatus === "APPROVED" || identity.reviewStatus === "PENDING")

  if (loadFailed) {
    return (
      <Card className="rounded-lg border-border bg-surface w-full">
        <p className="m-0 text-sm text-text">
          {t("profile.edit.loadFailed", {
            fallback: "Chưa tải được hồ sơ. Vui lòng thử lại.",
          })}
        </p>
        <Button className="mt-3" onClick={() => { setLoading(true); void load() }}>
          {t("profile.edit.retry", { fallback: "Tải lại" })}
        </Button>
      </Card>
    )
  }

  if (!profile || !hasIdentity) {
    return (
      <Card className="rounded-lg border-border bg-surface w-full">
        <p className="m-0 text-sm text-text">
          {t("profile.edit.needIdentity", {
            fallback: "Chưa có thông tin định danh. Vui lòng xác thực căn cước khi mua vé tại Trang chủ, sau đó quay lại đây để chỉnh sửa thông tin cá nhân.",
          })}
        </p>
        <Link href="/home#buy" className="mt-3 inline-block">
          <Button type="primary">{t("profile.edit.goBuy", { fallback: "Đến Trang chủ để mua vé" })}</Button>
        </Link>
      </Card>
    )
  }

  return (
    <div className="flex flex-col gap-6">
      <Card
        title={
          <Space size={8}>
            <IdcardOutlined className="text-primary text-base" />
            <span className="font-semibold text-text">{t("profile.edit.fromIdTitle", { fallback: "Thông tin theo căn cước" })}</span>
          </Space>
        }
        className="rounded-lg border-border bg-surface w-full"
      >
        <Descriptions column={1} bordered size="middle" styles={{ label: { width: "240px", fontWeight: 500 } }}>
          <Descriptions.Item label={t("profile.fullName", { fallback: "Họ và tên" })}>
            <span className="font-semibold text-text">{profile.fullName}</span>
          </Descriptions.Item>
          <Descriptions.Item label={t("profile.dateOfBirth", { fallback: "Ngày sinh" })}>
            {profile.dateOfBirth ? (
              <span className="text-text">{new Date(profile.dateOfBirth).toLocaleDateString(locale === "en" ? "en-GB" : "vi-VN")}</span>
            ) : (
              <Space wrap>
                <Input type="date" value={dob} onChange={(e) => setDob(e.target.value)} className="max-w-[12rem]" aria-label={t("profile.dateOfBirth", { fallback: "Ngày sinh" })} />
                <Button disabled={!dob} loading={saving} onClick={() => void apply({ dateOfBirth: dob }, t("profile.edit.dobSaved", { fallback: "Đã lưu ngày sinh. Ngày sinh không đổi được sau khi lưu." }))}>
                  {t("common.save", { fallback: "Lưu" })}
                </Button>
              </Space>
            )}
          </Descriptions.Item>
          <Descriptions.Item label={t("profile.edit.idNumber", { fallback: "Số căn cước" })}>
            <span className="font-mono text-text">{identity?.idNumberLast4 ? `•••• ${identity.idNumberLast4}` : "—"}</span>
          </Descriptions.Item>
          <Descriptions.Item label={t("profile.edit.idStatus", { fallback: "Trạng thái" })}>
            {identity?.reviewStatus ? <ReviewStatusTag status={identity.reviewStatus} /> : "—"}
          </Descriptions.Item>
        </Descriptions>
        <p className="m-0 mt-2 text-xs text-text-muted">
          {t("profile.edit.lockedNote", { fallback: "Họ tên, ngày sinh và số căn cước lấy từ căn cước, không sửa ở đây." })}
        </p>
        <div className="mt-3 flex flex-wrap gap-2">
          <Button
            loading={openingDetail}
            onClick={() => {
              setOpeningDetail(true)
              void listMyIdentities()
                .then((rows) => {
                  const latest =
                    rows.find((r) => r.reviewStatus === "APPROVED") ??
                    rows[0] ??
                    null
                  if (latest) {
                    setIdentityDetail(latest)
                    return
                  }
                  void message.info(
                    t("profile.verifyHistoryIdentityEmpty", { fallback: "Chưa có hồ sơ danh tính." }),
                  )
                })
                .catch(() => {
                  void message.error(
                    t("profile.verifyHistoryLoadError", { fallback: "Không tải được lịch sử hồ sơ." }),
                  )
                })
                .finally(() => setOpeningDetail(false))
            }}
          >
            {t("profile.viewIdentityDetail", { fallback: "Xem ảnh & chi tiết CCCD" })}
          </Button>
          <Button
            type="link"
            className="!px-0"
            onClick={() => document.getElementById("passenger-verify-history")?.scrollIntoView({ behavior: "smooth" })}
          >
            {t("profile.scrollToDocuments", { fallback: "Xem tất cả hồ sơ đã nộp" })}
          </Button>
        </div>
      </Card>

      <Card
        title={
          <Space size={8}>
            <PhoneOutlined className="text-primary text-base" />
            <span className="font-semibold text-text">{t("profile.edit.contactTitle", { fallback: "Thông tin liên hệ" })}</span>
          </Space>
        }
        className="rounded-lg border-border bg-surface w-full"
      >
        {error ? <Alert type="error" showIcon title={error} className="mb-3" /> : null}
        <Form<FormValues> form={form} layout="vertical" onFinish={save} requiredMark={false}>
          <Form.Item
            label={t("profile.edit.phone", { fallback: "Số điện thoại" })}
            name="phoneNumber"
            rules={[{ pattern: /^\d{9,11}$/, message: t("profile.edit.phoneInvalid", { fallback: "Số điện thoại gồm 9 đến 11 chữ số." }) }]}
            extra={
              profile.phoneMasked
                ? t("profile.edit.phoneCurrent", { fallback: "Đang lưu: {{phone}}. Nhập số mới để đổi.", phone: profile.phoneMasked })
                : t("profile.edit.phoneNone", { fallback: "Chưa có số điện thoại." })
            }
          >
            <Input inputMode="numeric" maxLength={11} placeholder="09xxxxxxxx" className="max-w-xs" />
          </Form.Item>
          <Form.Item label={t("profile.edit.gender", { fallback: "Giới tính" })} name="gender">
            <Select
              allowClear
              className="max-w-xs"
              placeholder={t("profile.edit.genderPlaceholder", { fallback: "Chưa chọn" })}
              options={[
                { value: "MALE", label: t("profile.edit.male", { fallback: "Nam" }) },
                { value: "FEMALE", label: t("profile.edit.female", { fallback: "Nữ" }) },
                { value: "OTHER", label: t("profile.edit.other", { fallback: "Khác" }) },
              ]}
            />
          </Form.Item>
          <Form.Item label={t("profile.edit.language", { fallback: "Ngôn ngữ" })} name="preferredLanguage">
            <Segmented<"vi" | "en"> options={[{ value: "vi", label: "Tiếng Việt" }, { value: "en", label: "English" }]} />
          </Form.Item>
          <Space wrap>
            <Button type="primary" htmlType="submit" icon={<SaveOutlined aria-hidden />} loading={saving}>
              {t("common.save", { fallback: "Lưu" })}
            </Button>
            {profile.phoneMasked ? (
              <Popconfirm
                title={t("profile.edit.deletePhoneAsk", { fallback: "Xóa số điện thoại đã lưu?" })}
                okText={t("profile.edit.delete", { fallback: "Xóa" })}
                cancelText={t("common.cancel", { fallback: "Hủy" })}
                onConfirm={() => void apply({ phoneNumber: "" }, t("profile.edit.phoneDeleted", { fallback: "Đã xóa số điện thoại." }))}
              >
                <Button danger icon={<DeleteOutlined aria-hidden />} loading={saving}>
                  {t("profile.edit.deletePhone", { fallback: "Xóa số điện thoại" })}
                </Button>
              </Popconfirm>
            ) : null}
          </Space>
        </Form>
      </Card>
      <ProfileIdentityDetailModal detail={identityDetail} onClose={() => setIdentityDetail(null)} />
    </div>
  )
}
