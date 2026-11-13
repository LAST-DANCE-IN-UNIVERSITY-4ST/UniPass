"use client"

import { useEffect, useState } from "react"
import Link from "next/link"
import { useParams, useRouter } from "next/navigation"
import { Alert, App, Button, Skeleton } from "antd"
import { ArrowLeftOutlined, CheckCircleFilled, ClockCircleFilled, CopyOutlined, DownloadOutlined, ShareAltOutlined } from "@ant-design/icons"
import { useTranslation, type Translate } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { getWalletLedger } from "../../../services/walletService"
import { downloadReceiptPng } from "../../card/lib/downloadReceiptPng"
import { formatDateTime } from "../../clearing/lib/clearingFormat"
import { recallLedgerEntry } from "../lib/ledgerBillCache"
import { formatVnd, ledgerEntryLabel, ledgerStory } from "../lib/ledgerLabel"
import { ledgerDisplayAmount, ledgerStatus, type LedgerStatus } from "../lib/ledgerPresentation"
import type { LedgerEntryDto } from "../../../types/wallet"

const SEARCH_PAGE_SIZE = 100
const SEARCH_MAX_PAGES = 10

export function statusLabel(t: Translate, status: LedgerStatus): string {
  if (status === "holding") return t("wallet.statusHolding", { fallback: "Đang tạm giữ" })
  if (status === "settled") return t("wallet.statusSettled", { fallback: "Đã chốt" })
  return t("wallet.statusSuccess", { fallback: "Thành công" })
}

function billHeadline(t: Translate, status: LedgerStatus): string {
  if (status === "holding") return t("wallet.billHolding", { fallback: "Đang tạm giữ" })
  if (status === "settled") return t("wallet.billSettled", { fallback: "Giao dịch đã chốt" })
  return t("wallet.billSuccess", { fallback: "Giao dịch thành công" })
}

function Row({ label, children, strong }: { label: string; children: React.ReactNode; strong?: boolean }) {
  return (
    <div className="flex items-start justify-between gap-4 py-3" style={{ borderBottom: "1px solid var(--color-border)" }}>
      <span className="text-sm text-text-muted">{label}</span>
      <span className={`text-right text-sm tabular-nums ${strong ? "font-bold text-text" : "font-medium text-text"}`}>{children}</span>
    </div>
  )
}

// The statement has no "get one line" call, so a bill opened by link looks for the line in the statement pages.
async function findEntry(ledgerEntryId: number): Promise<LedgerEntryDto | null> {
  const account = await fetchMyTransitAccount()
  for (let page = 0; page < SEARCH_MAX_PAGES; page += 1) {
    const result = await getWalletLedger(account.transitAccountId, { page, size: SEARCH_PAGE_SIZE })
    const hit = result.items.find((item) => item.ledgerEntryId === ledgerEntryId)
    if (hit) return hit
    if ((page + 1) * SEARCH_PAGE_SIZE >= result.totalElements) break
  }
  return null
}

/**
 * One statement line as a bill on its own page, the way the wallet apps show a finished payment (UNI-89 S3): a big status
 * and amount on top, the lines of detail under it, and the actions at the bottom. Every amount is a number the API sent.
 */
export function StatementBillScreen() {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const router = useRouter()
  const params = useParams<{ id: string }>()
  const ledgerEntryId = Number(params.id)
  const [entry, setEntry] = useState<LedgerEntryDto | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      if (!Number.isInteger(ledgerEntryId)) {
        setLoading(false)
        return
      }
      const remembered = recallLedgerEntry(ledgerEntryId)
      if (remembered) {
        setEntry(remembered)
        setLoading(false)
        return
      }
      try {
        const found = await findEntry(ledgerEntryId)
        if (!cancelled) setEntry(found)
      } catch (err) {
        if (!cancelled) setError(err instanceof ApiError && err.message ? err.message : t("wallet.loadError", { fallback: "Không tải được thông tin ví" }))
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [ledgerEntryId, t])

  const back = () => router.push("/wallet")

  if (loading) {
    return (
      <div className="mx-auto w-full max-w-lg p-4">
        <Skeleton active paragraph={{ rows: 8 }} />
      </div>
    )
  }
  if (error || !entry) {
    return (
      <div className="mx-auto flex w-full max-w-lg flex-col gap-3 p-4">
        <Alert type={error ? "error" : "warning"} showIcon title={error ?? t("wallet.billNotFound", { fallback: "Không tìm thấy giao dịch này" })} />
        <Button onClick={back}>{t("wallet.backToStatement", { fallback: "Về lịch sử giao dịch" })}</Button>
      </div>
    )
  }

  const shown = ledgerDisplayAmount(entry)
  const status = ledgerStatus(entry)
  const story = ledgerStory(t, entry.summaryCode)
  const title =
    entry.cardKind === "TRIP" ? (entry.routeName ?? t("wallet.tripTitle", { fallback: "Một chuyến" })) : ledgerEntryLabel(t, entry.entryType)
  const trip = entry.cardKind === "TRIP" && entry.heldVnd != null
  const reference = String(entry.ledgerEntryId)
  const amountText = `${shown.sign}${formatVnd(shown.amountVnd)}`
  const walletName = t("wallet.billSource", { fallback: "Ví UniPass" })

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(reference)
      void message.success(t("wallet.copied", { fallback: "Đã sao chép mã giao dịch" }))
    } catch {
      void message.error(t("wallet.copyError", { fallback: "Không sao chép được" }))
    }
  }

  const receiptRows = [
    { label: t("wallet.detailEntryId", { fallback: "Mã giao dịch" }), value: `#${reference}` },
    { label: t("wallet.detailPostedAt", { fallback: "Thời điểm ghi nhận" }), value: formatDateTime(entry.postedAt) },
    { label: t("wallet.detailEntryType", { fallback: "Loại giao dịch" }), value: ledgerEntryLabel(t, entry.entryType) },
    ...(entry.routeName ? [{ label: t("wallet.routeLabel", { fallback: "Tuyến" }), value: entry.routeName }] : []),
    ...(trip
      ? [
          { label: t("wallet.heldLabel", { fallback: "Đã giữ" }), value: formatVnd(entry.heldVnd ?? 0) },
          { label: t("wallet.releasedLabel", { fallback: "Đã hoàn" }), value: entry.releasedVnd != null ? formatVnd(entry.releasedVnd) : "—" },
        ]
      : []),
    { label: t("wallet.billSourceLabel", { fallback: "Nguồn tiền" }), value: walletName },
    { label: t("wallet.detailBalanceAfter", { fallback: "Số dư sau giao dịch" }), value: formatVnd(entry.balanceAfterVnd) },
  ]

  const saveReceipt = async () => {
    setSaving(true)
    try {
      await downloadReceiptPng({
        brand: "UniPass",
        title: t("wallet.billReceiptTitle", { fallback: "Biên lai giao dịch" }),
        subtitle: title,
        amountLabel: t("wallet.detailAmount", { fallback: "Số tiền" }),
        amountText,
        statusText: statusLabel(t, status),
        rows: receiptRows,
        footer: t("card.receiptFooter", { fallback: "Cảm ơn bạn đã đi cùng UniPass" }),
        fileName: `unipass-giao-dich-${reference}.png`,
      })
    } catch {
      void message.error(t("card.receiptSaveError", { fallback: "Không lưu được biên lai. Hãy thử lại." }))
    } finally {
      setSaving(false)
    }
  }

  const share = async () => {
    const text = `${title}: ${amountText} · ${formatDateTime(entry.postedAt)} · #${reference}`
    try {
      if (typeof navigator.share === "function") await navigator.share({ title: "UniPass", text })
      else await navigator.clipboard.writeText(text)
    } catch {
      // The person closed the share sheet; nothing to report.
    }
  }

  return (
    <div className="mx-auto flex w-full max-w-lg flex-col gap-3 pb-6">
      <div className="flex items-center gap-2">
        <Button type="text" icon={<ArrowLeftOutlined aria-hidden />} onClick={back} aria-label={t("wallet.backToStatement", { fallback: "Về lịch sử giao dịch" })} />
        <h1 className="m-0 text-base font-bold text-text">{t("wallet.detailTitle", { fallback: "Chi tiết giao dịch" })}</h1>
      </div>

      <section className="rounded-xl border border-border bg-surface p-5 text-center" aria-label={billHeadline(t, status)}>
        <span className={`text-5xl ${status === "holding" ? "text-warning" : "text-success"}`} aria-hidden>
          {status === "holding" ? <ClockCircleFilled /> : <CheckCircleFilled />}
        </span>
        <p className={`m-0 mt-2 text-sm font-semibold ${status === "holding" ? "text-warning" : "text-success"}`}>{billHeadline(t, status)}</p>
        <p className={`m-0 mt-2 text-3xl font-bold tabular-nums ${shown.tone === "in" ? "text-primary" : "text-text"}`}>{amountText}</p>
        <p className="m-0 mt-1 text-sm text-text">{title}</p>
        <p className="m-0 mt-0.5 text-xs text-text-muted">{formatDateTime(entry.postedAt)}</p>
      </section>

      {story ? <p className="m-0 rounded-xl bg-surface-muted p-3 text-sm leading-snug text-text">{story}</p> : null}

      <section className="rounded-xl border border-border bg-surface px-4" aria-label={t("wallet.infoSection", { fallback: "Thông tin giao dịch" })}>
        <Row label={t("wallet.billStatusLabel", { fallback: "Trạng thái" })}>{statusLabel(t, status)}</Row>
        <Row label={t("wallet.detailPostedAt", { fallback: "Thời điểm ghi nhận" })}>{formatDateTime(entry.postedAt)}</Row>
        <Row label={t("wallet.detailEntryId", { fallback: "Mã giao dịch" })}>
          <span className="inline-flex items-center gap-1.5">
            <code className="font-mono text-xs">#{reference}</code>
            <Button size="small" type="text" icon={<CopyOutlined aria-hidden />} onClick={() => void copy()} aria-label={t("wallet.copyId", { fallback: "Sao chép mã" })} />
          </span>
        </Row>
        <Row label={t("wallet.detailEntryType", { fallback: "Loại giao dịch" })}>{ledgerEntryLabel(t, entry.entryType)}</Row>
        <Row label={t("wallet.billSourceLabel", { fallback: "Nguồn tiền" })}>{walletName}</Row>
        {entry.routeName ? <Row label={t("wallet.routeLabel", { fallback: "Tuyến" })}>{entry.routeName}</Row> : null}
        {entry.boardingStopName ? <Row label={t("wallet.boardingLabel", { fallback: "Điểm lên" })}>{entry.boardingStopName}</Row> : null}
        {entry.routeName || entry.alightingStopName ? (
          <Row label={t("wallet.alightingLabel", { fallback: "Điểm xuống" })}>
            {entry.alightingStopName ?? t("wallet.notYetAlighted", { fallback: "Chưa quẹt xuống" })}
          </Row>
        ) : null}
        {trip ? (
          <>
            <Row label={t("wallet.heldLabel", { fallback: "Đã giữ" })}>{formatVnd(entry.heldVnd ?? 0)}</Row>
            <Row label={t("wallet.releasedLabel", { fallback: "Đã hoàn" })}>{entry.releasedVnd != null ? formatVnd(entry.releasedVnd) : "—"}</Row>
            <Row label={t("wallet.paidLabel", { fallback: "Thực trả" })} strong>
              {entry.paidVnd != null ? formatVnd(entry.paidVnd) : "—"}
            </Row>
          </>
        ) : (
          <Row label={t("wallet.detailAmount", { fallback: "Số tiền" })} strong>
            {amountText}
          </Row>
        )}
        <Row label={t("wallet.detailBalanceAfter", { fallback: "Số dư sau giao dịch" })}>{formatVnd(entry.balanceAfterVnd)}</Row>
        <div className="py-3 text-xs text-text-muted">
          {t("wallet.detailBusinessDate", { fallback: "Ngày nghiệp vụ" })}: {entry.businessDate}
        </div>
      </section>

      <div className="grid grid-cols-2 gap-2">
        <Button size="large" icon={<ShareAltOutlined aria-hidden />} onClick={() => void share()}>
          {t("wallet.share", { fallback: "Chia sẻ" })}
        </Button>
        <Button size="large" type="primary" icon={<DownloadOutlined aria-hidden />} loading={saving} onClick={() => void saveReceipt()}>
          {t("wallet.downloadReceipt", { fallback: "Tải biên lai" })}
        </Button>
      </div>
      {entry.cardKind === "TRIP" ? (
        <Link href="/history" className="text-center text-sm font-semibold text-primary">
          {t("wallet.viewTrips", { fallback: "Xem lịch sử chuyến" })}
        </Link>
      ) : null}
    </div>
  )
}
