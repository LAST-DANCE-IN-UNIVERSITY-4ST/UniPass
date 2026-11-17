"use client"

import { useState } from "react"
import { Button, Segmented } from "antd"
import { PercentageOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { ConcessionRefundPolicyNote } from "./ConcessionRefundPolicyNote"
import { PurchaseStepShell } from "./PurchaseStepShell"
import { EntitlementApplyForm } from "../../entitlement/components/EntitlementApplyForm"

type Props = {
  /** True when the citizen ID is approved: the benefit form unlocks only then (UNI-103 Q10 a). */
  identityApproved: boolean
  /** Gets the id of the application the buyer just filed (pending), or null when there is none: only then the face photos follow. */
  onContinue: (pendingApplicationId: string | null) => void
}

/** Step 3 of buying a ticket: "Có" opens the benefit form (pick the group, upload the proof), "Không" goes straight on. UNI-90 Q11. */
export function PurchaseBenefitStep({ identityApproved, onContinue }: Props) {
  const { t } = useTranslation()
  const [wants, setWants] = useState<"NO" | "YES">("NO")
  const [applications, setApplications] = useState<EntitlementApplicationDto[]>([])

  // Face photos are evidence of an application, so they are asked only when the buyer filed one that still waits for review.
  const continueOn = () => {
    const pending = wants === "YES" ? applications.find((row) => row.approvalStatus === "PENDING") : undefined
    onContinue(pending ? pending.passengerEntitlementId : null)
  }

  return (
    <PurchaseStepShell
      icon={PercentageOutlined}
      title={t("ticket.purchase.benefitTitle", { fallback: "Bạn có thuộc đối tượng được miễn, giảm giá vé không?" })}
      subtitle={t("ticket.purchase.benefitSubtitle", {
        fallback:
          "Miễn giá vé: người có công, người khuyết tật, người cao tuổi, trẻ em dưới 6 tuổi, nhân khẩu hộ nghèo. Giảm giá vé tháng: học sinh, sinh viên, công nhân khu công nghiệp.",
      })}
      footer={
        <Button type="primary" size="large" onClick={continueOn} className="h-12 min-w-56 rounded-full font-semibold">
          {t("ticket.purchase.continue", { fallback: "Tiếp tục" })}
        </Button>
      }
    >
      <Segmented<"NO" | "YES">
        block
        size="large"
        value={wants}
        onChange={setWants}
        options={[
          { value: "NO", label: t("ticket.purchase.benefitNo", { fallback: "Không" }) },
          { value: "YES", label: t("ticket.purchase.benefitYes", { fallback: "Có, tôi thuộc đối tượng miễn giảm" }) },
        ]}
      />
      {wants === "YES" ? <ConcessionRefundPolicyNote /> : null}
      {wants === "YES" ? <EntitlementApplyForm verificationUnlocked={identityApproved} onApplicationsChange={setApplications} /> : null}
    </PurchaseStepShell>
  )
}
