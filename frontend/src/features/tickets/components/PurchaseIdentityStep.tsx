"use client"

import { useCallback, useEffect, useRef, useState } from "react"
import { Alert, Button } from "antd"
import { IdcardOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { PassengerIdentityStatusDto } from "../../../types/identity"
import type { CarriedCccd } from "../../identity/lib/carriedCccd"
import { IdentityVerifySection } from "../../identity/components/IdentityVerifySection"
import { PurchaseStepShell } from "./PurchaseStepShell"

type Props = {
  onContinue: () => void
  /** Mua vé: gợi ý vẫn mua giá thường. Đăng ký miễn phí: gợi ý sang bước minh chứng. */
  purpose?: "purchase" | "freeRegistration"
  skipEkycConsent?: boolean
  onSwitchToFreePass?: (draft: CarriedCccd) => void
  /** CCCD scanned on the buy page, shown filled in on priority registration. */
  prefill?: CarriedCccd | null
  /** Senior handoff: the citizen ID is filed and the next screen is the staff face photo. */
  onPrefillSubmitted?: () => void
  /** Priority registration: a 60+ card skips the paper proof screen. */
  onContinueSenior?: () => void
  /** Keep the citizen-ID photos locally. Filing happens on the confirm screen. */
  holdUntilConfirm?: boolean
  onHoldContinue?: (draft: CarriedCccd) => void
  /** Citizen ID already filled on this registration, shown again for editing. */
  seedDraft?: CarriedCccd | null
}

/**
 * First step of buying a period pass: photograph the citizen ID and confirm the reading. Day, week and month
 * passes continue only after the identity is verified. A file that is still pending does not open the product list.
 */
export function PurchaseIdentityStep({ onContinue, purpose = "purchase", skipEkycConsent = false, onSwitchToFreePass, prefill = null, onPrefillSubmitted, onContinueSenior, holdUntilConfirm = false, onHoldContinue, seedDraft = null }: Props) {
  const { t } = useTranslation()
  const [status, setStatus] = useState<PassengerIdentityStatusDto | null>(null)
  const [seniorBlocked, setSeniorBlocked] = useState(false)
  const [senior, setSenior] = useState(false)
  // Verified or not when the step first read the status; null until then.
  const firstVerified = useRef<boolean | null>(null)
  const continueRef = useRef(onContinue)
  useEffect(() => {
    continueRef.current = onContinue
  }, [onContinue])
  // Buying a ticket: the moment eKYC approves the card just sent, go on to the passes without a Tiếp tục tap; the small
  // "verified" toast stays. A card waiting for staff (aged 60 or more) stays on this step (owner, 10/12/2026).
  const onStatus = useCallback(
    (next: PassengerIdentityStatusDto) => {
      setStatus(next)
      const nowVerified = next.verifiedEnoughForEntitlement || next.reviewStatus === "APPROVED"
      if (firstVerified.current === null) {
        firstVerified.current = nowVerified
        return
      }
      if (purpose === "purchase" && !firstVerified.current && nowVerified) {
        firstVerified.current = true
        continueRef.current()
      }
    },
    [purpose],
  )
  const verified = status !== null && (status.verifiedEnoughForEntitlement || status.reviewStatus === "APPROVED")
  const identityOnFile =
    status?.passengerIdentityId != null &&
    (status.reviewStatus === "PENDING" || status.reviewStatus === "APPROVED" || status.verifiedEnoughForEntitlement)
  const canContinue =
    !seniorBlocked &&
    status !== null &&
    (purpose === "freeRegistration" ? identityOnFile : verified)

  return (
    <PurchaseStepShell
      icon={IdcardOutlined}
      title={t("ticket.purchase.identityTitle", { fallback: "Xác thực căn cước công dân" })}
      footer={
        seniorBlocked || prefill || (holdUntilConfirm && !identityOnFile) ? null : (
        <Button
          type="primary"
          size="large"
          disabled={!canContinue}
          onClick={() => {
            if (purpose === "freeRegistration" && senior && onContinueSenior) {
              onContinueSenior()
              return
            }
            onContinue()
          }}
          className="h-12 min-w-56 rounded-full font-semibold"
        >
          {t("ticket.purchase.continue", { fallback: "Tiếp tục" })}
        </Button>
        )
      }
    >
      <IdentityVerifySection
        interceptSeniorPurchase={purpose === "purchase"}
        onSeniorPurchaseBlock={setSeniorBlocked}
        onSwitchToFreePass={onSwitchToFreePass}
        prefill={prefill}
        onPrefillSubmitted={onPrefillSubmitted}
        onSeniorChange={setSenior}
        holdUntilConfirm={holdUntilConfirm}
        onHoldContinue={onHoldContinue}
        seedDraft={seedDraft}
        skipEkycConsent={skipEkycConsent}
        collapseWhenAwaitingReview
        hideRejectNotice={purpose === "purchase"}
        pendingContinueHint={
          purpose === "freeRegistration"
            ? senior
              ? t("home.freeFlow.identityPendingSenior", {
                  fallback: "Bấm Tiếp tục để nộp ảnh khuôn mặt. Người từ 60 tuổi không cần tải giấy tờ khác.",
                })
              : t("home.freeFlow.identityPendingContinue", {
                  fallback: "Bấm Tiếp tục để sang bước minh chứng. Hồ sơ được nộp ở màn xác nhận.",
                })
            : t("ticket.purchase.identityPendingContinue", {
                fallback: "Vé ngày, vé tuần và vé tháng chờ căn cước được xác thực. Vé lượt vẫn dùng được.",
              })
        }
        onStatusChange={onStatus}
      />
      {status?.reviewStatus === "PENDING" && !status.verifiedEnoughForEntitlement && purpose === "purchase" ? (
        <Alert
          type="info"
          showIcon
          title={t("ticket.purchase.identityPending", {
            fallback: "Căn cước chưa được xác thực. Vé ngày, vé tuần và vé tháng chưa mua được. Vé lượt vẫn dùng được.",
          })}
        />
      ) : null}
    </PurchaseStepShell>
  )
}
