import { useState } from "react"
import { AlertBox, Button } from "../../../components/ui"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { PassengerIdentityStatusDto } from "../../../types/identity"
import { IdentitySection } from "../../profile/IdentitySection"
import { StepShell } from "./StepShell"

/**
 * Step 2 of buying a ticket: the citizen ID. The server reads both photos and approves a matching ID at once; a number that does not
 * match or an expired card is refused with a reason and the rider takes the photos again (UNI-90 Q27).
 */
export function IdentityStep({ onContinue, onVerified }: { onContinue: () => void; onVerified: () => void }) {
  const { t } = useTranslation()
  const [status, setStatus] = useState<PassengerIdentityStatusDto | null>(null)
  const verified = status !== null && (status.verifiedEnoughForEntitlement || status.reviewStatus === "APPROVED")
  return (
    <StepShell
      icon="idcard"
      title={t("ticket.purchase.identityTitle", { fallback: "Xác thực căn cước công dân" })}
      subtitle={t("ticket.purchase.identitySubtitle", { fallback: "Thông tin căn cước dùng để xác nhận chủ thẻ và xét miễn, giảm giá vé." })}
      footer={<Button kind="primary" disabled={!verified} title={t("ticket.purchase.continue", { fallback: "Tiếp tục" })} onPress={onContinue} />}
    >
      <IdentitySection
        onChanged={(next) => {
          setStatus(next)
          if (next.verifiedEnoughForEntitlement || next.reviewStatus === "APPROVED") onVerified()
        }}
      />
      {status?.reviewStatus === "PENDING" && !verified ? (
        <AlertBox kind="info" message={t("ticket.purchase.identityPending", { fallback: "Hồ sơ đang chờ duyệt. Bạn vẫn mua được vé giá thường. Vé ưu tiên và vé miễn phí cần hồ sơ đã duyệt." })} />
      ) : null}
    </StepShell>
  )
}
