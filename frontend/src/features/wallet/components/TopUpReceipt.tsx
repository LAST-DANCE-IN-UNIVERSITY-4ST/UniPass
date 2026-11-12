"use client"

import { CheckCircleFilled, DownloadOutlined } from "@ant-design/icons"
import { useState } from "react"
import { Button, Modal } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { WalletBalanceDto } from "../../../types/wallet"
import { createPdfReportBlob, savePdfBlob } from "../../clearing/lib/pdfReport"
import { formatVnd } from "../lib/ledgerLabel"
import { buildTopUpReceiptDocument } from "../lib/topUpReceiptPdf"

export interface TopUpReceiptProps {
  posted: WalletBalanceDto
  onClose: () => void
  /** True when the money moved through the gateway sandbox: the slip says it is simulated (UNI-79 Q13). */
  sandbox?: boolean
  /** True for the demo credit that has no gateway; the slip says so. */
  direct?: boolean
  /** Order code printed as the transaction code; the ledger line id is used when absent. */
  reference?: string
  /** When the wallet was credited. The balance call's update time is used when absent (direct credit). */
  paidAt?: string | null
  /** True when the balance shown is the balance now, not the balance right after this credit (gateway result page). */
  balanceIsCurrent?: boolean
}

function paidAtLabel(iso: string): string {
  const parsed = new Date(iso)
  if (Number.isNaN(parsed.getTime())) return "—"
  return parsed.toLocaleString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh", hour12: false })
}

function ReceiptRow({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex items-start justify-between gap-4 border-b border-border py-2.5 text-sm">
      <dt className="text-text-muted">{label}</dt>
      <dd className="m-0 max-w-[60%] text-right font-medium text-text">{value}</dd>
    </div>
  )
}

/** Bank-style slip for one successful top-up. Amounts are the numbers the API returned. */
export function TopUpReceipt({ posted, onClose, sandbox = false, direct = false, reference: referenceOverride, paidAt, balanceIsCurrent = false }: TopUpReceiptProps) {
  const { t } = useTranslation()
  const [saving, setSaving] = useState(false)
  const [saveError, setSaveError] = useState(false)
  const amount = posted.postedAmountVnd
  const balance = formatVnd(posted.balanceVnd)
  const payer = posted.payerName?.trim()
    || t("wallet.receiptPayerUnknown", { fallback: "Hành khách" })
  const summary = amount == null
    ? t("wallet.topUpBalance", { balance, fallback: "Số dư mới {{balance}}." })
    : t("wallet.topUpReceipt", {
        amount: formatVnd(amount),
        balance,
        fallback: "Đã nạp {{amount}}. Số dư mới {{balance}}.",
      })

  const saveReceipt = async () => {
    if (amount == null) return
    setSaving(true)
    setSaveError(false)
    try {
      const reference = referenceOverride ?? (posted.ledgerEntryId == null ? "—" : String(posted.ledgerEntryId))
      const blob = await createPdfReportBlob(
        buildTopUpReceiptDocument(
          { amountVnd: amount, reference, paidAt: paidAt ?? posted.updatedAt, balanceVnd: posted.balanceVnd, balanceIsCurrent, sandbox, direct },
          t,
        ),
      )
      savePdfBlob(blob, `unipass-nap-vi-${reference}`)
    } catch {
      setSaveError(true)
    } finally {
      setSaving(false)
    }
  }

  return (
    <Modal
      title={t("wallet.receiptTitle", { fallback: "Giao dịch thành công" })}
      open
      onCancel={onClose}
      footer={null}
      centered
      width={440}
      destroyOnHidden
    >
      <div className="flex flex-col items-center gap-1 pb-3 text-center">
        <span className="flex h-14 w-14 items-center justify-center rounded-full bg-success-soft text-3xl text-success">
          <CheckCircleFilled aria-hidden />
        </span>
        <p className="m-0 text-xs text-text-muted">{t("wallet.receiptBrand", { fallback: "UniPass · Vé liên thông" })}</p>
        <p className="m-0 text-3xl font-bold text-primary">{amount == null ? balance : formatVnd(amount)}</p>
        <p className="m-0 text-sm text-text">{summary}</p>
        {sandbox ? (
          <p className="m-0 mt-1 rounded-full bg-warning-soft px-3 py-0.5 text-xs font-semibold text-warning">
            {t("wallet.receiptSandbox", { fallback: "SANDBOX · TIỀN GIẢ LẬP" })}
          </p>
        ) : null}
        {direct ? (
          <p className="m-0 mt-1 rounded-full bg-warning-soft px-3 py-0.5 text-xs font-semibold text-warning">
            {t("wallet.receiptDirectDemo", { fallback: "Nạp trực tiếp (chế độ demo)" })}
          </p>
        ) : null}
      </div>
      <dl className="m-0 border-t border-border">
        <ReceiptRow label={t("wallet.receiptTime", { fallback: "Thời gian" })} value={paidAtLabel(paidAt ?? posted.updatedAt)} />
        <ReceiptRow
          label={t("wallet.receiptCode", { fallback: "Mã giao dịch" })}
          value={referenceOverride ?? (posted.ledgerEntryId == null ? "—" : String(posted.ledgerEntryId))}
        />
        <ReceiptRow label={t("wallet.receiptType", { fallback: "Loại giao dịch" })} value={t("wallet.receiptTypeTopup", { fallback: "Nạp tiền vào ví" })} />
        <ReceiptRow label={t("wallet.receiptPayer", { fallback: "Người chuyển" })} value={payer} />
        <ReceiptRow label={t("wallet.receiptAccount", { fallback: "Tài khoản ví" })} value={posted.transitAccountId} />
        <ReceiptRow
          label={t("wallet.receiptContent", { fallback: "Nội dung" })}
          value={t("wallet.receiptContentValue", { fallback: "Nạp tiền vào ví điện tử UniPass" })}
        />
        <ReceiptRow label={t("wallet.receiptChannel", { fallback: "Kênh giao dịch" })} value={t("wallet.receiptChannelApp", { fallback: "Ứng dụng UniPass" })} />
        <ReceiptRow
          label={
            balanceIsCurrent
              ? t("wallet.receiptBalanceNow", { fallback: "Số dư hiện tại" })
              : t("wallet.receiptBalance", { fallback: "Số dư sau giao dịch" })
          }
          value={balance}
        />
        {posted.openHoldVnd != null ? (
          <ReceiptRow label={t("wallet.openHoldLabel", { fallback: "Đang tạm giữ" })} value={formatVnd(posted.openHoldVnd)} />
        ) : null}
      </dl>
      {posted.receiptEmailed === true && posted.receiptEmail ? (
        <p className="mb-3 mt-3 text-sm text-text">{t("wallet.receiptEmailed", { email: posted.receiptEmail, fallback: "Đã gửi biên lai tới {{email}}." })}</p>
      ) : null}
      {posted.receiptEmailed === false ? (
        <p className="mb-3 mt-3 text-sm text-text-muted">{t("wallet.receiptEmailFailed", { fallback: "Chưa gửi được biên lai qua email. Giao dịch vẫn thành công." })}</p>
      ) : null}
      {amount != null ? (
        <Button block icon={<DownloadOutlined />} loading={saving} onClick={() => void saveReceipt()} className="mt-3">
          {t("wallet.receiptDownload", { fallback: "Tải biên lai PDF" })}
        </Button>
      ) : null}
      {saveError ? (
        <p className="m-0 mt-2 text-sm text-danger">{t("wallet.receiptDownloadError", { fallback: "Không tạo được biên lai PDF. Vui lòng thử lại." })}</p>
      ) : null}
      <Button type="primary" size="large" block onClick={onClose} className="mt-3">
        {t("wallet.receiptDone", { fallback: "Hoàn tất" })}
      </Button>
    </Modal>
  )
}
