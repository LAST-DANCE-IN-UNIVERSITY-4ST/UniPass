"use client"

import { useEffect, useState } from "react"
import { Alert, Button, Segmented } from "antd"
import { PercentageOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listMyEntitlements } from "../../../services/entitlementService"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { purchaseEntitlementGate } from "../lib/purchaseEntitlementGate"
import { ConcessionRefundPolicyNote } from "./ConcessionRefundPolicyNote"
import { PurchaseStepShell } from "./PurchaseStepShell"
import { EntitlementApplyForm } from "../../entitlement/components/EntitlementApplyForm"

type Props = {
  /** True when the citizen ID is approved: the benefit form unlocks only then (UNI-103 Q10 a). */
  identityApproved: boolean
  /** Mua vé: chỉ học sinh / CN KCN (PRIORITY). */
  priorityOnly?: boolean
  /** After submit, pass the new application id so face opens even before list API catches up. */
  onContinue: (justSubmittedEntitlementId?: string) => void
}

/** Step 3 of buying a ticket: "Có" opens the benefit form (pick the group, upload the proof), "Không" goes straight on. UNI-90 Q11. */
export function PurchaseBenefitStep({ identityApproved, priorityOnly = false, onContinue }: Props) {
  const { t } = useTranslation()
  const [wants, setWants] = useState<"NO" | "YES">("NO")
  const [applications, setApplications] = useState<EntitlementApplicationDto[]>([])
  const [skipToConfirm, setSkipToConfirm] = useState<"approved" | "pendingWithFace" | null>(null)

  useEffect(() => {
    let cancelled = false
    void listMyEntitlements().then((rows) => {
      if (cancelled) return
      setApplications(rows)
      const gate = purchaseEntitlementGate(rows)
      if (gate.action === "face") {
        setSkipToConfirm(null)
        return
      }
      if (gate.action !== "confirm") return
      const now = Date.now()
      const hasApproved = rows.some(
        (row) =>
          row.approvalStatus === "APPROVED" && (row.validTo == null || new Date(row.validTo).getTime() > now),
      )
      setSkipToConfirm(hasApproved ? "approved" : "pendingWithFace")
    })
    return () => {
      cancelled = true
    }
  }, [])

  const continueOn = () => {
    onContinue()
  }

  const handleSubmitted = (created: EntitlementApplicationDto) => {
    const next = [created, ...applications.filter((row) => row.passengerEntitlementId !== created.passengerEntitlementId)]
    setApplications(next)
    if (created.approvalStatus !== "PENDING") return
    const gate = purchaseEntitlementGate(next)
    queueMicrotask(() => onContinue(gate.action === "face" ? created.passengerEntitlementId : undefined))
  }

  const benefitTitle = priorityOnly
    ? t("ticket.purchase.priorityBenefitTitle", { fallback: "Giá ưu đãi vé tháng (học sinh, sinh viên, CN KCN)" })
    : t("ticket.purchase.benefitTitle", { fallback: "Bạn có thuộc đối tượng được miễn, giảm giá vé không?" })

  if (skipToConfirm === "approved") {
    return (
      <PurchaseStepShell
        icon={PercentageOutlined}
        title={benefitTitle}
        footer={
          <Button type="primary" size="large" onClick={continueOn} className="h-12 min-w-56 rounded-full font-semibold">
            {t("ticket.purchase.continue", { fallback: "Tiếp tục" })}
          </Button>
        }
      >
        <Alert
          type="success"
          showIcon
          message={t("ticket.purchase.benefitAlreadyApproved", {
            fallback: "Hồ sơ miễn giảm của bạn đã được duyệt.",
          })}
          description={t("ticket.purchase.benefitAlreadyApprovedHint", {
            fallback: "Bấm Tiếp tục để xem giá vé đã áp dụng ưu đãi.",
          })}
        />
      </PurchaseStepShell>
    )
  }

  if (skipToConfirm === "pendingWithFace") {
    return (
      <PurchaseStepShell
        icon={PercentageOutlined}
        title={benefitTitle}
        footer={
          <Button type="primary" size="large" onClick={continueOn} className="h-12 min-w-56 rounded-full font-semibold">
            {t("ticket.purchase.continue", { fallback: "Tiếp tục" })}
          </Button>
        }
      >
        <Alert
          type="info"
          showIcon
          message={t("ticket.purchase.benefitPendingReview", {
            fallback: "Hồ sơ miễn giảm đang chờ nhân viên duyệt.",
          })}
          description={t("ticket.purchase.benefitPendingReviewHint", {
            fallback:
              "Ảnh khuôn mặt đã nộp. Bạn có thể tiếp tục mua với giá phổ thông; giá ưu đãi áp dụng sau khi được duyệt.",
          })}
        />
      </PurchaseStepShell>
    )
  }

  return (
    <PurchaseStepShell
      icon={PercentageOutlined}
      title={benefitTitle}
      subtitle={
        priorityOnly
          ? t("ticket.purchase.priorityBenefitSubtitle", {
              fallback: "Chỉ áp dụng khi mua vé tháng đa phương thức. Miễn phí vé (cao tuổi, hộ nghèo…) đăng ký ở mục Đăng ký đối tượng ưu tiên trên Trang chủ.",
            })
          : t("ticket.purchase.benefitSubtitle", {
              fallback:
                "Miễn giá vé: người có công, người khuyết tật, người cao tuổi, trẻ em dưới 6 tuổi, nhân khẩu hộ nghèo. Giảm giá vé tháng: học sinh, sinh viên, công nhân khu công nghiệp.",
            })
      }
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
            {
              value: "YES",
              label: priorityOnly
                ? t("ticket.purchase.priorityBenefitYes", { fallback: "Có — học sinh / SV / CN KCN" })
                : t("ticket.purchase.benefitYes", { fallback: "Có, tôi thuộc đối tượng miễn giảm" }),
            },
          ]}
        />
      {wants === "YES" ? <ConcessionRefundPolicyNote /> : null}
      {wants === "YES" ? (
        <EntitlementApplyForm
          verificationUnlocked={identityApproved}
          entitlementClassFilter={priorityOnly ? "PRIORITY" : undefined}
          compactUi={priorityOnly}
          onApplicationsChange={setApplications}
          onSubmitted={handleSubmitted}
        />
      ) : null}
    </PurchaseStepShell>
  )
}
