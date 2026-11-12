"use client"

import { useState, type ReactNode } from "react"
import { CheckOutlined, CloseOutlined, CopyOutlined, ExclamationOutlined, LoadingOutlined } from "@ant-design/icons"
import { Button } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { formatDateTime } from "../../clearing/lib/clearingFormat"
import { formatVnd } from "../lib/ledgerLabel"
import { shortOrderCode } from "../lib/topUpFlow"

export type OutcomeKind = "paid" | "pending" | "failed" | "expired"

export interface TopUpOutcomeProps {
  kind: OutcomeKind
  amountVnd: number
  /** Full ZaloPay order code; shown short, copied in full. */
  appTransId: string
  paidAt?: string | null
  /** Balance after the credit, when known. */
  balanceVnd?: number | null
  /** True when the money is simulated; the screen says so. */
  sandbox: boolean
  /** "Về ví". */
  onBackToWallet: () => void
  /** "Nạp thêm": back to the amount form. */
  onTopUpMore?: () => void
  /** "Xem biên lai", only when a receipt can be built. */
  onReceipt?: () => void
  /** "Tạo mã mới" for a failed or expired order. */
  onRestart?: () => void
  /** "Kiểm tra lại" while the order is still being confirmed. */
  onCheckAgain?: () => void
  checking?: boolean
}

const TONE = {
  paid: { ring: "bg-success-soft", disc: "bg-success text-text-inverse" },
  pending: { ring: "bg-info-soft", disc: "bg-info text-text-inverse" },
  failed: { ring: "bg-danger-soft", disc: "bg-danger text-text-inverse" },
  expired: { ring: "bg-warning-soft", disc: "bg-warning text-text-inverse" },
} as const

/**
 * The end screen of a top-up, after the layout wallets and gateways use for it: one big status mark, the amount, a few
 * plain lines, then the buttons. No raw code is shown; the order code is short and the full one is behind Copy.
 */
export function TopUpOutcome(props: TopUpOutcomeProps) {
  const { t } = useTranslation()
  const { kind, amountVnd, appTransId, paidAt, balanceVnd, sandbox } = props
  const [copied, setCopied] = useState<"ok" | "fail" | null>(null)
  const tone = TONE[kind]

  const title = {
    paid: t("wallet.outcome.paidTitle", { fallback: "Nạp tiền thành công" }),
    pending: t("wallet.outcome.pendingTitle", { fallback: "Đang xác nhận thanh toán" }),
    failed: t("wallet.outcome.failedTitle", { fallback: "Nạp tiền không thành công" }),
    expired: t("wallet.outcome.expiredTitle", { fallback: "Mã QR đã hết hạn" }),
  }[kind]
  const note = {
    paid: t("wallet.outcome.paidNote", { fallback: "Số tiền đã được cộng vào ví UniPass của bạn." }),
    pending: t("wallet.outcome.pendingNote", {
      fallback: "Nếu bạn đã thanh toán, số dư sẽ tự cập nhật khi ZaloPay xác nhận. Bạn có thể kiểm tra lại hoặc về ví.",
    }),
    failed: t("wallet.outcome.failedNote", {
      fallback: "Ví của bạn chưa được cộng tiền. Nếu đã bị trừ tiền ở ZaloPay, số dư sẽ tự cập nhật khi ZaloPay xác nhận.",
    }),
    expired: t("wallet.outcome.expiredNote", {
      fallback: "Ví của bạn chưa được cộng tiền. Tạo mã mới để nạp tiếp; bạn sẽ nhập lại mã PIN.",
    }),
  }[kind]

  const copyCode = () => {
    void navigator.clipboard.writeText(appTransId).then(
      () => setCopied("ok"),
      () => setCopied("fail"),
    )
  }

  return (
    <div className="mx-auto flex w-full max-w-md flex-col items-center px-2 py-6 text-center sm:py-8">
      <span className={`relative flex h-24 w-24 items-center justify-center rounded-full ${tone.ring}`} aria-hidden>
        <span className={`flex h-16 w-16 items-center justify-center rounded-full text-3xl ${tone.disc}`}>
          {kind === "paid" ? <CheckOutlined /> : null}
          {kind === "pending" ? <LoadingOutlined spin /> : null}
          {kind === "failed" ? <CloseOutlined /> : null}
          {kind === "expired" ? <ExclamationOutlined /> : null}
        </span>
      </span>

      <h2 className="m-0 mt-5 text-xl font-bold text-text sm:text-2xl">{title}</h2>
      <p className={`m-0 mt-2 text-4xl font-bold tabular-nums ${kind === "paid" ? "text-success" : "text-text"}`}>
        {kind === "paid" ? "+" : ""}
        {formatVnd(amountVnd)}
      </p>
      <p className="m-0 mt-2 max-w-sm text-sm leading-relaxed text-text-muted">{note}</p>

      {sandbox ? (
        <span className="mt-3 rounded-full bg-warning-soft px-3 py-0.5 text-xs font-semibold text-warning">
          {t("wallet.outcome.sandboxBadge", { fallback: "Giao dịch thử nghiệm · tiền giả lập" })}
        </span>
      ) : null}

      <dl className="m-0 mt-6 w-full divide-y divide-border rounded-xl border border-border bg-surface px-4 text-left">
        <Row label={t("wallet.outcome.method", { fallback: "Nguồn tiền" })} value="ZaloPay" />
        {kind === "paid" && paidAt ? (
          <Row label={t("wallet.outcome.time", { fallback: "Thời gian" })} value={formatDateTime(paidAt)} />
        ) : null}
        {kind === "paid" && balanceVnd != null ? (
          <Row label={t("wallet.outcome.balance", { fallback: "Số dư ví hiện tại" })} value={formatVnd(balanceVnd)} strong />
        ) : null}
        <Row
          label={t("wallet.outcome.code", { fallback: "Mã giao dịch" })}
          value={
            <span className="inline-flex items-center gap-1">
              <span className="font-mono text-sm">{shortOrderCode(appTransId)}</span>
              <Button
                size="small"
                type="text"
                aria-label={t("wallet.scan.copyCode", { fallback: "Sao chép mã giao dịch" })}
                icon={<CopyOutlined />}
                onClick={copyCode}
              />
              {copied === "ok" ? <span className="text-xs text-success">{t("wallet.scan.copied", { fallback: "Đã sao chép" })}</span> : null}
              {copied === "fail" ? <span className="text-xs text-danger">{t("wallet.scan.copyFailed", { fallback: "Không sao chép được" })}</span> : null}
            </span>
          }
        />
      </dl>

      <div className="mt-6 flex w-full flex-col gap-2">
        {kind === "pending" && props.onCheckAgain ? (
          <Button type="primary" size="large" block loading={props.checking} onClick={props.onCheckAgain}>
            {t("wallet.result.checkAgain", { fallback: "Kiểm tra lại" })}
          </Button>
        ) : null}
        {(kind === "failed" || kind === "expired") && props.onRestart ? (
          <Button type="primary" size="large" block onClick={props.onRestart}>
            {t("wallet.scan.restart", { fallback: "Tạo mã mới" })}
          </Button>
        ) : null}
        {kind === "paid" ? (
          <Button type="primary" size="large" block onClick={props.onBackToWallet}>
            {t("wallet.scan.backToWallet", { fallback: "Về ví" })}
          </Button>
        ) : (
          <Button size="large" block onClick={props.onBackToWallet}>
            {t("wallet.scan.backToWallet", { fallback: "Về ví" })}
          </Button>
        )}
        {kind === "paid" && props.onReceipt ? (
          <Button size="large" block onClick={props.onReceipt}>
            {t("wallet.result.viewReceipt", { fallback: "Xem biên lai" })}
          </Button>
        ) : null}
        {kind === "paid" && props.onTopUpMore ? (
          <Button type="link" onClick={props.onTopUpMore}>
            {t("wallet.outcome.topUpMore", { fallback: "Nạp thêm" })}
          </Button>
        ) : null}
      </div>
    </div>
  )
}

function Row({ label, value, strong = false }: { label: string; value: ReactNode; strong?: boolean }) {
  return (
    <div className="flex items-center justify-between gap-4 py-3">
      <dt className="text-sm text-text-muted">{label}</dt>
      <dd className={`m-0 text-right text-sm ${strong ? "font-bold text-text" : "font-medium text-text"}`}>{value}</dd>
    </div>
  )
}
