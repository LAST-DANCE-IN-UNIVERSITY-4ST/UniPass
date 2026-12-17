"use client"

import { useCallback, useEffect, useMemo, useRef, useState } from "react"
import { Alert, App, Button, Card, Space, Steps, Typography } from "antd"
import { IdcardOutlined, SafetyCertificateOutlined } from "@ant-design/icons"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { useNotificationStore } from "../../../stores/notificationStore"
import { listMyEntitlements } from "../../../services/entitlementService"
import { getMyIdentityStatus } from "../../../services/identityService"
import { EntitlementApplyForm } from "../../entitlement/components/EntitlementApplyForm"
import { IdentityVerifySection } from "../../identity/components/IdentityVerifySection"
import { AutoElderlyConcessionPanel } from "./AutoElderlyConcessionPanel"
import { PassengerVerifyHistory } from "./PassengerVerifyHistory"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import type { PassengerIdentityStatusDto } from "../../../types/identity"

type StepStatus = "wait" | "process" | "finish" | "error"

function isAutoElderlyRow(row: EntitlementApplicationDto): boolean {
  return (
    row.entitlementCode === "FREE_ELDERLY" &&
    row.approvalStatus === "APPROVED" &&
    row.sourceChannel === "AUTO_DOB"
  )
}

/** 0 nộp danh tính · 1 duyệt danh tính · 2 nộp miễn giảm · 3 duyệt miễn giảm */
function deriveStep(opts: {
  identityDone: boolean
  identityPending: boolean
  entitlementDone: boolean
  entitlementPending: boolean
  autoElderlyDone: boolean
}): number {
  if (!opts.identityDone) {
    if (opts.identityPending) return 1
    return 0
  }
  if (opts.entitlementDone || opts.entitlementPending || opts.autoElderlyDone) return 3
  return 2
}

export function PassengerVerifyWizard() {
  const { t } = useTranslation()
  const { message: toast, modal } = App.useApp()
  const [identityStatus, setIdentityStatus] = useState<PassengerIdentityStatusDto | null>(null)
  const [entitlementPending, setEntitlementPending] = useState(false)
  const [entitlementDone, setEntitlementDone] = useState(false)
  const [entitlementRejected, setEntitlementRejected] = useState(false)
  const [entitlementRejectReason, setEntitlementRejectReason] = useState<string | null>(null)
  const [autoElderlyActive, setAutoElderlyActive] = useState(false)
  const [showManualEntitlementForm, setShowManualEntitlementForm] = useState(false)
  const [activeStep, setActiveStep] = useState(0)
  /** After full completion: user chose to re-submit identity; bar resets visually to step 1. */
  const [restartMode, setRestartMode] = useState(false)
  const [entitlementUpdateKey, setEntitlementUpdateKey] = useState(0)
  const [liveRefreshKey, setLiveRefreshKey] = useState(0)
  const [historyRefreshKey, setHistoryRefreshKey] = useState(0)
  const restartModeRef = useRef(false)
  const seeded = useRef(false)
  const prevIdentityReviewRef = useRef<string | null | undefined>(undefined)
  const prevEntitlementDoneRef = useRef<boolean | undefined>(undefined)
  const prevEntitlementRejectedRef = useRef<boolean | undefined>(undefined)
  useEffect(() => {
    restartModeRef.current = restartMode
  }, [restartMode])

  /** Live tick from notification SSE (FMC approve/reject → Redis → EventSource). */
  const liveTick = useNotificationStore((s) => s.liveTick)

  const identityDone = Boolean(identityStatus?.verifiedEnoughForEntitlement)
  const identityPending = identityStatus?.reviewStatus === "PENDING"
  const identityRejected = identityStatus?.reviewStatus === "REJECTED"
  const allDone = identityDone && entitlementDone

  const syncEntitlements = useCallback((rows: EntitlementApplicationDto[]) => {
    const autoElderly = rows.some(isAutoElderlyRow)
    setAutoElderlyActive(autoElderly)
    const pending = rows.some((r) => r.approvalStatus === "PENDING")
    const done = rows.some((r) => r.approvalStatus === "APPROVED")
    const rejected = !done && !pending && rows.some((r) => r.approvalStatus === "REJECTED")
    const rejectedRow = rows.find((r) => r.approvalStatus === "REJECTED")
    const reason = rejected && rejectedRow?.rejectReason ? rejectedRow.rejectReason : null
    setEntitlementPending(pending)
    setEntitlementDone(done)
    setEntitlementRejected(rejected)
    setEntitlementRejectReason(reason)
    return { pending, done, rejected, autoElderly, reason }
  }, [])

  const applyDerived = useCallback(
    (
      identity: PassengerIdentityStatusDto,
      entitlement: { pending: boolean; done: boolean; autoElderly: boolean },
      mode: "seed" | "forward",
    ) => {
      const inRestart = restartModeRef.current
      // New identity submission while restarting → leave restart visual mode, follow real status
      if (inRestart && (identity.reviewStatus === "PENDING" || identity.reviewStatus === "REJECTED")) {
        restartModeRef.current = false
        setRestartMode(false)
      }

      const derived = deriveStep({
        identityDone: Boolean(identity.verifiedEnoughForEntitlement),
        identityPending: identity.reviewStatus === "PENDING",
        entitlementDone: entitlement.done,
        entitlementPending: entitlement.pending,
        autoElderlyDone: entitlement.autoElderly,
      })

      setActiveStep((prev) => {
        if (inRestart && identity.reviewStatus !== "PENDING" && identity.verifiedEnoughForEntitlement) {
          return 0
        }
        if (mode === "seed" || !seeded.current) {
          seeded.current = true
          return derived
        }
        if (!identity.verifiedEnoughForEntitlement && identity.reviewStatus === "REJECTED") return 0
        if (!identity.verifiedEnoughForEntitlement && identity.reviewStatus === "PENDING" && prev === 0) {
          return 1
        }
        if (derived > prev) return derived
        return prev
      })
    },
    [],
  )

  const onApplicationsChange = useCallback(
    (rows: EntitlementApplicationDto[]) => {
      const entitlement = syncEntitlements(rows)
      setHistoryRefreshKey((k) => k + 1)
      if (!identityStatus) return
      if (restartMode) return
      applyDerived(identityStatus, entitlement, "forward")
    },
    [syncEntitlements, identityStatus, applyDerived, restartMode],
  )

  const onIdentityStatus = useCallback(
    (next: PassengerIdentityStatusDto) => {
      const prevReview = prevIdentityReviewRef.current
      if (
        prevReview === "PENDING" &&
        next.reviewStatus === "APPROVED" &&
        next.verifiedEnoughForEntitlement
      ) {
        toast.success(
          t("profile.verifyToastApproved", {
            fallback: "Hồ sơ của bạn đã được duyệt.",
          }),
        )
      } else if (prevReview === "PENDING" && next.reviewStatus === "REJECTED") {
        toast.warning(
          next.rejectReason
            ? t("profile.verifyToastRejectedReason", {
                reason: next.rejectReason,
                fallback: "Hồ sơ danh tính bị từ chối. Lý do: {{reason}}",
              })
            : t("profile.verifyToastRejected", {
                fallback: "Hồ sơ danh tính bị từ chối. Vui lòng nộp lại.",
              }),
        )
      }
      prevIdentityReviewRef.current = next.reviewStatus ?? null

      setIdentityStatus(next)
      setHistoryRefreshKey((k) => k + 1)
      void listMyEntitlements()
        .then((rows) => {
          const entitlement = syncEntitlements(rows)
          if (prevEntitlementDoneRef.current === false && entitlement.done) {
            toast.success(
              t("profile.verifyToastApproved", {
                fallback: "Hồ sơ của bạn đã được duyệt.",
              }),
            )
          } else if (
            prevEntitlementRejectedRef.current === false &&
            entitlement.rejected &&
            !entitlement.pending
          ) {
            toast.warning(
              entitlement.reason
                ? t("profile.verifyToastEntitlementRejectedReason", {
                    reason: entitlement.reason,
                    fallback: "Hồ sơ miễn giảm bị từ chối. Lý do: {{reason}}",
                  })
                : t("profile.verifyToastEntitlementRejected", {
                    fallback: "Hồ sơ miễn giảm bị từ chối. Vui lòng nộp lại.",
                  }),
            )
          }
          prevEntitlementDoneRef.current = entitlement.done
          prevEntitlementRejectedRef.current = entitlement.rejected
          applyDerived(next, entitlement, seeded.current ? "forward" : "seed")
        })
        .catch(() => {
          applyDerived(next, { pending: false, done: false, autoElderly: false }, seeded.current ? "forward" : "seed")
        })
    },
    [syncEntitlements, applyDerived, toast, t],
  )

  const onIdentityStatusRef = useRef(onIdentityStatus)
  useEffect(() => {
    onIdentityStatusRef.current = onIdentityStatus
  }, [onIdentityStatus])

  // When FMC reviews, the notification stream bumps liveTick — refetch without page reload.
  useEffect(() => {
    if (liveTick <= 0) return
    let cancelled = false
    ;(async () => {
      try {
        const identity = await getMyIdentityStatus()
        if (cancelled) return
        setLiveRefreshKey((k) => k + 1)
        onIdentityStatusRef.current(identity)
      } catch {
        // Keep current UI if the live reload fails; next tick / visibility poll will retry.
      }
    })()
    return () => {
      cancelled = true
    }
  }, [liveTick])

  useEffect(() => {
    let cancelled = false
    void (async () => {
      try {
        const rows = await listMyEntitlements()
        if (!cancelled) {
          syncEntitlements(rows)
        }
      } catch {
        // Entitlement list is optional until identity is done.
      }
    })()
    return () => {
      cancelled = true
    }
  }, [syncEntitlements])

  /** Toast when clicking staff steps 2 or 4 (indexes 1 / 3). */
  const toastStaffStep = (staffIndex: 1 | 3) => {
    if (staffIndex === 1) {
      // Bước 2 — duyệt danh tính; bước trước = nộp danh tính
      if (identityDone && !restartMode) {
        toast.success(
          t("profile.verifyToastApproved", {
            fallback: "Hồ sơ của bạn đã được duyệt.",
          }),
        )
        return
      }
      if (identityPending) {
        toast.info(
          t("profile.verifyToastProcessing", {
            fallback: "Hồ sơ của bạn đang được xử lý.",
          }),
        )
        return
      }
      toast.warning(
        t("profile.verifyToastCompleteIdentity", {
          fallback: "Hãy hoàn thành nộp danh tính trước.",
        }),
      )
      return
    }

    // Bước 4 — duyệt miễn giảm; bước trước = nộp miễn giảm
    if (autoElderlyActive && !restartMode) {
      toast.success(
        t("profile.autoElderly.step4Toast", {
          fallback: "Đối tượng miễn phí người cao tuổi đã được áp dụng tự động.",
        }),
      )
      return
    }
    if (entitlementDone && !restartMode) {
      toast.success(
        t("profile.verifyToastApproved", {
          fallback: "Hồ sơ của bạn đã được duyệt.",
        }),
      )
      return
    }
    if (entitlementPending && identityDone && !restartMode) {
      toast.info(
        t("profile.verifyToastProcessing", {
          fallback: "Hồ sơ của bạn đang được xử lý.",
        }),
      )
      return
    }
    if (!identityDone || restartMode) {
      toast.warning(
        t("profile.verifyToastCompleteIdentity", {
          fallback: "Hãy hoàn thành nộp danh tính trước.",
        }),
      )
      return
    }
    toast.warning(
      t("profile.verifyToastCompleteEntitlement", {
        fallback: "Hãy hoàn thành nộp miễn giảm trước.",
      }),
    )
  }

  const confirmIdentityUpdate = () => {
    modal.confirm({
      title: t("profile.verifyUpdateIdentityConfirmTitle", {
        fallback: "Cập nhật danh tính?",
      }),
      content: t("profile.verifyUpdateIdentityConfirmBody", {
        fallback:
          "Bạn có chắc muốn cập nhật danh tính? Sau khi nộp lại, bạn sẽ phải đăng ký / cập nhật miễn giảm lại và chờ nhân viên duyệt. Hồ sơ đã duyệt trước đó vẫn được lưu trên hệ thống.",
      }),
      okText: t("profile.verifyUpdateIdentity", { fallback: "Cập nhật danh tính" }),
      cancelText: t("common.cancel", { fallback: "Hủy" }),
      onOk: () => {
        setRestartMode(true)
        setActiveStep(0)
      },
    })
  }

  const confirmEntitlementUpdate = () => {
    modal.confirm({
      title: t("profile.verifyUpdateEntitlementConfirmTitle", {
        fallback: "Cập nhật miễn giảm?",
      }),
      content: t("profile.verifyUpdateEntitlementConfirmBody", {
        fallback:
          "Bạn có chắc muốn cập nhật hồ sơ miễn giảm? Hồ sơ mới sẽ chờ nhân viên duyệt lại. Bản đã duyệt trước đó vẫn được lưu trên hệ thống.",
      }),
      okText: t("entitlement.updateAction", { fallback: "Cập nhật miễn giảm / ưu tiên" }),
      cancelText: t("common.cancel", { fallback: "Hủy" }),
      onOk: () => {
        setRestartMode(false)
        setShowManualEntitlementForm(true)
        setActiveStep(2)
        setEntitlementUpdateKey((k) => k + 1)
      },
    })
  }

  const onStepChange = (index: number) => {
    // Steps 2 & 4 (indexes 1 & 3) — staff-owned, toast only
    if (index === 1 || index === 3) {
      toastStaffStep(index)
      return
    }

    // Step 1 (index 0) — only after full completion, or while still on identity phase
    if (index === 0) {
      if (restartMode) {
        setActiveStep(0)
        return
      }
      if (allDone) {
        confirmIdentityUpdate()
        return
      }
      if (activeStep >= 2) {
        toast.warning(
          t("profile.verifyCannotBackIdentity", {
            fallback: "Hoàn tất duyệt miễn giảm (bước 4) rồi mới được cập nhật danh tính.",
          }),
        )
        return
      }
      setActiveStep(0)
      return
    }

    // Step 3 (index 2) — nộp miễn giảm
    if (index === 2) {
      if (!identityDone || restartMode) {
        toast.warning(
          t("profile.verifyStepLocked", { fallback: "Cần xác thực danh tính trước" }),
        )
        return
      }
      if (allDone) {
        confirmEntitlementUpdate()
        return
      }
      setActiveStep(2)
    }
  }

  const stepItems = useMemo(() => {
    const visualRestart = restartMode && !identityPending

    const s0: StepStatus = visualRestart
      ? "process"
      : identityDone || identityPending
        ? "finish"
        : identityRejected
          ? "error"
          : activeStep === 0
            ? "process"
            : "wait"

    const s1: StepStatus = visualRestart
      ? "wait"
      : identityDone
        ? "finish"
        : identityPending
          ? "process"
          : identityRejected
            ? "error"
            : "wait"

    const s2: StepStatus = visualRestart
      ? "wait"
      : !identityDone
        ? "wait"
        : entitlementDone || entitlementPending || autoElderlyActive
          ? "finish"
          : entitlementRejected
            ? "error"
            : activeStep === 2
              ? "process"
              : "wait"

    const s3: StepStatus = visualRestart
      ? "wait"
      : entitlementDone || autoElderlyActive
        ? "finish"
        : entitlementPending
          ? "process"
          : entitlementRejected
            ? "error"
            : "wait"

    return [
      {
        title: t("profile.verifyStep1", { fallback: "Nộp danh tính" }),
        description: t("profile.verifyStep1Desc", { fallback: "CCCD / giấy tờ" }),
        status: s0,
        disabled: !allDone && !restartMode && activeStep >= 2,
      },
      {
        title: t("profile.verifyStep2", { fallback: "Duyệt danh tính" }),
        description: identityDone
          ? t("profile.verifyStatusApproved", { fallback: "Đã duyệt" })
          : identityPending
            ? t("profile.verifyStatusPending", { fallback: "Đang chờ duyệt" })
            : identityRejected
              ? t("profile.verifyStatusRejected", { fallback: "Bị từ chối" })
              : t("profile.verifyStatusWaiting", { fallback: "Chưa nộp" }),
        status: s1,
      },
      {
        title: autoElderlyActive
          ? t("profile.verifyStep3AutoElderly", { fallback: "Đối tượng miễn phí" })
          : t("profile.verifyStep3", { fallback: "Nộp miễn giảm" }),
        description:
          identityDone && !restartMode
            ? autoElderlyActive
              ? t("profile.verifyStep3AutoElderlyDesc", { fallback: "Người cao tuổi (từ CCCD)" })
              : t("profile.verifyStep3Desc", { fallback: "Ưu tiên / miễn phí" })
            : t("profile.verifyStepLocked", { fallback: "Cần xác thực danh tính trước" }),
        status: s2,
        disabled: !identityDone || restartMode,
      },
      {
        title: autoElderlyActive
          ? t("profile.verifyStep4AutoElderly", { fallback: "Áp dụng miễn phí" })
          : t("profile.verifyStep4", { fallback: "Duyệt miễn giảm" }),
        description: autoElderlyActive
          ? t("profile.verifyStep4AutoElderlyDesc", { fallback: "Miễn 100% giá vé — tự động" })
          : entitlementDone
            ? t("profile.verifyStatusApproved", { fallback: "Đã duyệt" })
            : entitlementPending
              ? t("profile.verifyStatusPending", { fallback: "Đang chờ duyệt" })
              : entitlementRejected
                ? t("profile.verifyStatusRejected", { fallback: "Bị từ chối" })
                : t("profile.verifyStatusWaiting", { fallback: "Chưa nộp" }),
        status: s3,
      },
    ]
  }, [
    t,
    activeStep,
    restartMode,
    allDone,
    identityDone,
    identityPending,
    identityRejected,
    entitlementDone,
    entitlementPending,
    entitlementRejected,
    autoElderlyActive,
  ])

  const showIdentityPanel = activeStep <= 1 || restartMode
  const identityReviewLabel = identityStatus?.reviewStatus ?? (identityDone ? "APPROVED" : null)
  const entitlementReviewLabel = entitlementDone
    ? "APPROVED"
    : entitlementPending
      ? "PENDING"
      : entitlementRejected
        ? "REJECTED"
        : null

  return (
    <div className="space-y-4 w-full">
      <Card className="rounded-lg border-border bg-surface w-full">
        <div className="space-y-4">
          <Typography.Text className="font-semibold text-text">
            {t("profile.verifyProgressTitle", { fallback: "Tiến độ hồ sơ hành khách" })}
          </Typography.Text>

          <Steps current={activeStep} onChange={onStepChange} items={stepItems} responsive size="small" />

          <div className="flex flex-wrap gap-x-6 gap-y-2 rounded-md border border-border bg-surface-muted px-3 py-2 text-sm">
            <div className="flex items-center gap-2">
              <IdcardOutlined className="text-primary" />
              <span className="text-text-muted">
                {t("profile.verifyStatusIdentity", { fallback: "Danh tính" })}:
              </span>
              <ReviewStatusTag status={identityReviewLabel} />
            </div>
            <div className="flex items-center gap-2">
              <SafetyCertificateOutlined className="text-primary" />
              <span className="text-text-muted">
                {t("profile.verifyStatusEntitlement", { fallback: "Miễn giảm" })}:
              </span>
              <ReviewStatusTag status={entitlementReviewLabel} />
            </div>
          </div>

          {identityPending ? (
            <Alert
              type="info"
              showIcon
              message={t("profile.verifyIdentityPendingHint", {
                fallback:
                  "Hồ sơ danh tính đang chờ nhân viên duyệt. Sau khi được duyệt, bước miễn giảm sẽ mở tự động.",
              })}
            />
          ) : null}
          {identityRejected ? (
            <Alert
              type="error"
              showIcon
              message={t("profile.verifyIdentityRejectedHint", {
                fallback: "Hồ sơ căn cước bị từ chối. Bạn nộp lại được ngay.",
              })}
              description={identityStatus?.rejectReason ?? undefined}
            />
          ) : null}
          {entitlementRejected && !entitlementPending ? (
            <Alert
              type="error"
              showIcon
              message={t("profile.verifyEntitlementRejectedHint", {
                fallback: "Hồ sơ miễn giảm bị từ chối. Bạn nộp lại được ngay.",
              })}
              description={entitlementRejectReason ?? undefined}
            />
          ) : null}
          {identityDone && entitlementPending && !restartMode ? (
            <Alert
              type="info"
              showIcon
              message={t("profile.verifyEntitlementPendingHint", {
                fallback: "Hồ sơ miễn giảm đang chờ duyệt.",
              })}
            />
          ) : null}
          {allDone && !restartMode ? (
            <Alert
              type="success"
              showIcon
              message={
                autoElderlyActive
                  ? t("profile.verifyAllDoneAutoElderlyHint", {
                      fallback: "Đã xác thực danh tính và áp dụng miễn phí người cao tuổi.",
                    })
                  : t("profile.verifyAllDoneHint", {
                      fallback: "Đã hoàn tất danh tính và miễn giảm.",
                    })
              }
            />
          ) : null}

          <Typography.Paragraph type="secondary" className="!mb-0 text-xs">
            {t("profile.verifyProgressHint", {
              fallback:
                "Chỉ bấm được bước 1 và 3. Bước 2 và 4 do nhân viên xử lý. Cập nhật danh tính chỉ sau khi hoàn tất bước 4.",
            })}
          </Typography.Paragraph>
        </div>
      </Card>

      {allDone && !restartMode ? (
        <Card
          size="small"
          className="rounded-lg border-border bg-surface w-full"
          title={
            <span className="font-semibold text-text">
              {t("profile.verifyChangeSection", { fallback: "Thay đổi hồ sơ" })}
            </span>
          }
        >
          <div className="flex flex-wrap items-center gap-3">
            <Button onClick={confirmIdentityUpdate}>
              {t("profile.verifyUpdateIdentity", { fallback: "Cập nhật danh tính" })}
            </Button>
            <Button onClick={confirmEntitlementUpdate}>
              {t("entitlement.updateAction", { fallback: "Cập nhật miễn giảm / ưu tiên" })}
            </Button>
          </div>
          <Typography.Paragraph type="secondary" className="!mb-0 !mt-2 text-xs">
            {t("profile.verifyChangeSectionHint", {
              fallback:
                "Cập nhật sẽ tạo hồ sơ mới và chờ duyệt lại. Bản đã duyệt trước đó vẫn được lưu.",
            })}
          </Typography.Paragraph>
        </Card>
      ) : null}

      {showIdentityPanel ? (
        <Card
          title={
            <Space size={8}>
              <IdcardOutlined className="text-primary text-base" />
              <span className="font-semibold text-text">
                {t("identity.applyTitle", { fallback: "Xác thực danh tính" })}
              </span>
            </Space>
          }
          className="rounded-lg border-border bg-surface w-full"
        >
          <IdentityVerifySection
            onStatusChange={onIdentityStatus}
            forceResubmit={restartMode}
            refreshKey={liveRefreshKey}
          />
          {restartMode ? (
            <Typography.Paragraph type="secondary" className="!mb-0 !mt-3 text-xs">
              {t("profile.verifyUpdateIdentityHint", {
                fallback:
                  "Nộp hồ sơ danh tính mới. Hồ sơ danh tính và miễn giảm đã duyệt trước đó vẫn được lưu trên hệ thống.",
              })}
            </Typography.Paragraph>
          ) : null}
        </Card>
      ) : autoElderlyActive && !showManualEntitlementForm && !restartMode ? (
        <AutoElderlyConcessionPanel
          onRequestOtherBenefit={() => {
            setShowManualEntitlementForm(true)
            setActiveStep(2)
            setEntitlementUpdateKey((k) => k + 1)
          }}
        />
      ) : (
        <EntitlementApplyForm
          verificationUnlocked={identityDone && !restartMode}
          onApplicationsChange={onApplicationsChange}
          openUpdateRequestKey={entitlementUpdateKey}
          refreshKey={liveRefreshKey}
        />
      )}

      <PassengerVerifyHistory refreshKey={historyRefreshKey} />
    </div>
  )
}
