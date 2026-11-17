"use client"

import { useCallback, useState } from "react"
import Link from "next/link"
import { Alert, Button } from "antd"
import { ClockCircleOutlined, IdcardOutlined, QrcodeOutlined, ThunderboltOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { activateAppQr, listMyFareMedia } from "../../../services/fareMediumService"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import type { PassengerIdentityStatusDto } from "../../../types/identity"
import { IdentityVerifySection } from "./IdentityVerifySection"

/**
 * The one-step citizen ID check, apart from buying a ticket. Once the ID is verified the QR code for riding with the wallet is
 * activated at once (UNI-90, answer of 16/11/2026).
 */
export function IdentityVerifyScreen() {
  const { t } = useTranslation()
  const [done, setDone] = useState(false)

  // Activates the QR card when the verification has just completed and no card is active yet.
  const onStatusChange = useCallback((status: PassengerIdentityStatusDto) => {
    if (!(status.verifiedEnoughForEntitlement || status.reviewStatus === "APPROVED")) return
    void (async () => {
      try {
        const cards = await listMyFareMedia()
        if (!cards.some((card) => card.mediumType === "APP_QR" && card.status === "ACTIVE")) {
          const account = await fetchMyTransitAccount()
          await activateAppQr(account.transitAccountId)
        }
      } catch {
        // The card panel on the home page offers its own activate button.
      } finally {
        setDone(true)
      }
    })()
  }, [])

  return (
    <div className="mx-auto flex w-full max-w-4xl flex-col gap-4 sm:gap-5">
      <header
        className="relative overflow-hidden rounded-3xl px-5 py-6 text-text-inverse shadow-popover sm:px-8 sm:py-8"
        style={{ background: "var(--gradient-hero)" }}
      >
        <span aria-hidden className="absolute -right-8 -top-8 h-40 w-40 rounded-full bg-surface/10" />
        <span aria-hidden className="absolute -bottom-12 right-16 h-32 w-32 rounded-full bg-surface/10" />
        <div className="relative flex items-start gap-4">
          <span className="flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl bg-surface/15 text-3xl backdrop-blur-sm">
            <IdcardOutlined aria-hidden />
          </span>
          <div className="min-w-0">
            <h1 className="m-0 text-xl font-extrabold leading-tight sm:text-2xl">
              {t("identity.flow.heroTitle", { fallback: "Xác thực căn cước một lần, đi xe bằng ví" })}
            </h1>
            <p className="m-0 mt-1.5 max-w-xl text-sm leading-relaxed opacity-90">
              {t("identity.flow.heroSub", {
                fallback: "Chụp hai mặt căn cước, hệ thống tự đọc thông tin và cấp mã QR ngay khi khớp.",
              })}
            </p>
            <ul className="m-0 mt-3 flex list-none flex-wrap gap-2 p-0">
              {[
                { icon: <ClockCircleOutlined aria-hidden />, text: t("identity.flow.chipOnce", { fallback: "Chỉ làm một lần" }) },
                { icon: <ThunderboltOutlined aria-hidden />, text: t("identity.flow.chipAuto", { fallback: "Tự động đọc thông tin" }) },
                { icon: <QrcodeOutlined aria-hidden />, text: t("identity.flow.chipQr", { fallback: "Có mã QR ngay" }) },
              ].map((chip) => (
                <li key={chip.text} className="inline-flex items-center gap-1.5 rounded-full bg-surface/15 px-3 py-1 text-xs font-semibold backdrop-blur-sm">
                  {chip.icon}
                  {chip.text}
                </li>
              ))}
            </ul>
          </div>
        </div>
      </header>

      <IdentityVerifySection onStatusChange={onStatusChange} stepper />

      {done ? (
        <Alert
          className="mx-auto w-full max-w-3xl"
          type="success"
          showIcon
          title={t("identity.verifyDoneTitle", { fallback: "Đã xác thực căn cước, mã QR đi xe đã sẵn sàng" })}
          action={
            <Link href="/tickets">
              <Button size="small" type="primary">
                {t("identity.verifyDoneAction", { fallback: "Mở mã QR" })}
              </Button>
            </Link>
          }
        />
      ) : null}
    </div>
  )
}
