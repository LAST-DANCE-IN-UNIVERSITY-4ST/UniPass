import { useState } from "react"
import { Button, Segmented } from "../../../components/ui"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { EntitlementSection } from "../../profile/EntitlementSection"
import { StepShell } from "./StepShell"

/** Step 3 of buying a ticket: "Có" opens the fare concession form (pick the group, attach the proof), "Không" goes straight on. UNI-90 Q11. */
export function BenefitStep({ identityApproved, onContinue }: { identityApproved: boolean; onContinue: (pendingApplicationId: string | null) => void }) {
  const { t } = useTranslation()
  const [wants, setWants] = useState<"NO" | "YES">("NO")
  const [pendingId, setPendingId] = useState<string | null>(null)
  return (
    <StepShell
      icon="percentage"
      title={t("ticket.purchase.benefitTitle", { fallback: "Bạn có thuộc đối tượng được miễn, giảm giá vé không?" })}
      subtitle={t("ticket.purchase.benefitSubtitle", {
        fallback: "Miễn giá vé: người có công, người khuyết tật, người cao tuổi, trẻ em dưới 6 tuổi, nhân khẩu hộ nghèo. Giảm giá vé tháng: học sinh, sinh viên, công nhân khu công nghiệp.",
      })}
      footer={<Button kind="primary" title={t("ticket.purchase.continue", { fallback: "Tiếp tục" })} onPress={() => onContinue(wants === "YES" ? pendingId : null)} />}
    >
      <Segmented<"NO" | "YES">
        value={wants}
        onChange={setWants}
        options={[
          { value: "NO", label: t("ticket.purchase.benefitNo", { fallback: "Không" }) },
          { value: "YES", label: t("ticket.purchase.benefitYes", { fallback: "Có, tôi thuộc đối tượng miễn giảm" }) },
        ]}
      />
      {wants === "YES" ? <EntitlementSection identityApproved={identityApproved} onPendingChange={setPendingId} /> : null}
    </StepShell>
  )
}
