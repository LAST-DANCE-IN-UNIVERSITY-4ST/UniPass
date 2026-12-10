"use client"

import { useCallback, useEffect, useState } from "react"
import { Alert, Button, Spin } from "antd"
import { GiftOutlined } from "@ant-design/icons"
import { PurchaseStepShell } from "../../tickets/components/PurchaseStepShell"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listMyEntitlements } from "../../../services/entitlementService"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { purchaseEntitlementGate } from "../../tickets/lib/purchaseEntitlementGate"
import { EntitlementApplyForm } from "../../entitlement/components/EntitlementApplyForm"
import type { SubmitEntitlementInput } from "../../../services/entitlementService"
import { entitlementDisplayName } from "../../entitlement/lib/entitlementDisplayName"
import { AutoElderlyConcessionPanel } from "../../profile/components/AutoElderlyConcessionPanel"
import { SeniorWaitTip } from "../../identity/components/SeniorCccdToast"

const AUTO_FREE_CODES = new Set(["FREE_ELDERLY", "FREE_CHILD_UNDER6"])

function isAutoElderlyActive(rows: EntitlementApplicationDto[]): boolean {
  return rows.some(
    (row) =>
      row.entitlementCode === "FREE_ELDERLY" &&
      row.approvalStatus === "APPROVED" &&
      row.sourceChannel === "AUTO_DOB",
  )
}

type Props = {
  identityApproved: boolean
  onContinue: (justSubmittedEntitlementId?: string) => void
  /** Citizen ID read on the previous step, not yet filed. */
  identitySeed?: { fullName?: string; dateOfBirth?: string }
  /** Store the proof and continue. The confirm screen files it. */
  onHoldContinue?: (input: SubmitEntitlementInput) => void
  resumeDraft?: SubmitEntitlementInput | null
  /** Bump to reload after staff approve or reject. */
  refreshKey?: number
  /** Back to the citizen-ID step. Proof already entered stays on this step. */
  onStepBack?: () => void
}

/** Bước nộp minh chứng trên đăng ký đối tượng ưu tiên: miễn phí và học sinh, công nhân. */
export function FreeEntitlementRegistrationStep({ identityApproved, onContinue, identitySeed, onHoldContinue, refreshKey = 0, resumeDraft = null, onStepBack }: Props) {
  const { t } = useTranslation()
  const [rows, setRows] = useState<EntitlementApplicationDto[]>([])
  const [loading, setLoading] = useState(true)

  const reload = useCallback(() => {
    void listMyEntitlements()
      .then(setRows)
      .finally(() => setLoading(false))
  }, [])

  useEffect(() => {
    reload()
  }, [reload])

  if (loading) {
    return (
      <div className="flex justify-center py-12">
        <Spin />
      </div>
    )
  }

  if (isAutoElderlyActive(rows)) {
    return (
      <div className="flex flex-col gap-4">
        <AutoElderlyConcessionPanel />
        <Button type="primary" size="large" className="h-12 rounded-full font-semibold" onClick={() => onContinue()}>
          {t("ticket.purchase.continue", { fallback: "Tiếp tục" })}
        </Button>
      </div>
    )
  }

  if (!identityApproved && !onHoldContinue) {
    return (
      <PurchaseStepShell
        icon={GiftOutlined}
        title={t("home.freeFlow.stepProof", { fallback: "Minh chứng" })}
        subtitle={t("home.freeFlow.waitIdentityHint", {
          fallback:
            "Căn cước đang chờ duyệt. Học sinh, công nhân, hộ nghèo, người khuyết tật và người có công nộp giấy tờ tại bước này sau khi căn cước được duyệt.",
        })}
      >
        <Alert type="info" showIcon message={t("home.freeFlow.waitIdentityTitle", { fallback: "Chưa mở nộp minh chứng" })} />
      </PurchaseStepShell>
    )
  }

  const pendingProof = rows.find(
    (row) =>
      (row.entitlementClass === "FREE" || row.entitlementClass === "PRIORITY") &&
      row.approvalStatus === "PENDING" &&
      !AUTO_FREE_CODES.has(row.entitlementCode),
  )

  if (pendingProof) {
    const gate = purchaseEntitlementGate(rows)
    return (
      <div className="flex flex-col gap-4">
        <Alert
          type="success"
          showIcon
          message={t("home.freeFlow.proofReceived", { fallback: "Đã nhận minh chứng" })}
          description={entitlementDisplayName(pendingProof.entitlementCode, t)}
        />
        {rows.some((row) => row.entitlementClass === "PRIORITY" && row.approvalStatus === "APPROVED") &&
        pendingProof.entitlementClass === "FREE" ? (
          <Alert
            type="info"
            showIcon
            message={t("entitlement.upgrade.pendingKeep", {
              fallback: "Vé tháng giảm giá vẫn dùng được trong lúc chờ duyệt miễn vé.",
            })}
          />
        ) : null}
        <SeniorWaitTip
          text={t("home.freeFlow.proofWaitTip", {
            fallback: "Quý khách vui lòng chờ kiểm tra trong 1 đến 3 ngày làm việc.",
          })}
        />
        <Button
          type="primary"
          size="large"
          className="h-12 rounded-full font-semibold"
          onClick={() =>
            onContinue(gate.action === "face" ? pendingProof.passengerEntitlementId : undefined)
          }
        >
          {t("ticket.purchase.continue", { fallback: "Tiếp tục" })}
        </Button>
      </div>
    )
  }

  return (
    <PurchaseStepShell
      icon={GiftOutlined}
      title={t("home.freeFlow.proofTitle", { fallback: "Minh chứng đối tượng ưu tiên" })}
    >
      <EntitlementApplyForm
        verificationUnlocked
        excludeEntitlementCodes={AUTO_FREE_CODES}
        compactUi
        identitySeed={identitySeed}
        onHoldContinue={onHoldContinue}
        resumeDraft={resumeDraft}
        onStepBack={onStepBack}
        refreshKey={refreshKey}
        onApplicationsChange={setRows}
        onSubmitted={(created) => {
          const next = [
            created,
            ...rows.filter((row) => row.passengerEntitlementId !== created.passengerEntitlementId),
          ]
          const gate = purchaseEntitlementGate(next)
          onContinue(gate.action === "face" ? created.passengerEntitlementId : undefined)
        }}
      />
    </PurchaseStepShell>
  )
}