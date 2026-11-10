"use client"

import { useEffect, useState } from "react"
import { Alert, DatePicker, Descriptions, Empty, Modal, Pagination, Select, Skeleton, Tag } from "antd"
import type { Dayjs } from "dayjs"
import { FormPanel } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { getWalletLedger } from "../../../services/walletService"
import { formatVnd, ledgerEntryLabel, ledgerStory } from "../lib/ledgerLabel"
import type { LedgerEntryDto } from "../../../types/wallet"

const PAGE_SIZE = 10

type StatementFilter = "" | "TOPUP" | "FARE_HOLD" | "FARE_RELEASE" | "FARE_CHARGE" | "TICKET_PURCHASE"

export interface WalletLedgerListProps {
  transitAccountId: string
  /** Bumped by the parent after a successful top-up, to refresh page 1 without prop drilling the whole list. */
  refreshToken: number
}

/** Mobile passenger pattern "card list" + date and type filters. A hold and its release arrive as one card. */
export function WalletLedgerList({ transitAccountId, refreshToken }: WalletLedgerListProps) {
  const { t } = useTranslation()
  const [page, setPage] = useState(0)
  const [range, setRange] = useState<[Dayjs, Dayjs] | null>(null)
  const [entryType, setEntryType] = useState<StatementFilter>("")
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [items, setItems] = useState<LedgerEntryDto[]>([])
  const [total, setTotal] = useState(0)
  const [detail, setDetail] = useState<LedgerEntryDto | null>(null)

  const resetKey = `${refreshToken}|${entryType}|${range ? range.map((d) => d.valueOf()).join(",") : ""}`
  const [prevResetKey, setPrevResetKey] = useState(resetKey)
  if (resetKey !== prevResetKey) {
    setPrevResetKey(resetKey)
    setPage(0)
  }

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const result = await getWalletLedger(transitAccountId, {
          page,
          size: PAGE_SIZE,
          from: range?.[0]?.startOf("day").toISOString(),
          to: range?.[1]?.endOf("day").toISOString(),
          entryType: entryType === "" ? undefined : entryType,
        })
        if (cancelled) return
        setItems(result.items)
        setTotal(result.totalElements)
      } catch (err) {
        if (cancelled) return
        setError(err instanceof ApiError && err.message ? err.message : t("wallet.loadError", { fallback: "Không tải được thông tin ví" }))
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [transitAccountId, page, range, entryType, refreshToken, t])

  const typeOptions: { value: StatementFilter; label: string }[] = [
    { value: "", label: t("wallet.filterAll", { fallback: "Tất cả" }) },
    { value: "TOPUP", label: t("wallet.filterTopup", { fallback: "Nạp tiền" }) },
    { value: "FARE_HOLD", label: t("wallet.filterHold", { fallback: "Tạm giữ" }) },
    { value: "FARE_RELEASE", label: t("wallet.filterRelease", { fallback: "Hoàn" }) },
    { value: "FARE_CHARGE", label: t("wallet.filterCharge", { fallback: "Trừ cước" }) },
    { value: "TICKET_PURCHASE", label: t("wallet.filterTicket", { fallback: "Mua vé" }) },
  ]

  return (
    <FormPanel>
      <div className="flex flex-wrap items-center justify-between gap-3 px-4 py-3.5 sm:px-5" style={{ borderBottom: "1px solid var(--color-border)" }}>
        <h2 className="m-0 text-base font-bold sm:text-lg" style={{ color: "var(--color-text)" }}>
          {t("wallet.ledgerTitle", { fallback: "Lịch sử giao dịch" })}
        </h2>
        <div className="flex flex-wrap items-center gap-2">
          <Select<StatementFilter>
            aria-label={t("wallet.filterType", { fallback: "Loại giao dịch" })}
            value={entryType}
            options={typeOptions}
            onChange={(value) => setEntryType(value)}
            className="min-w-40"
          />
          <DatePicker.RangePicker
            value={range}
            onChange={(value) => setRange(value as [Dayjs, Dayjs] | null)}
            placeholder={[t("wallet.filterFrom", { fallback: "Từ ngày" }), t("wallet.filterTo", { fallback: "Đến ngày" })]}
          />
        </div>
      </div>

      <div className="p-4 sm:p-5">
      {error ? <Alert type="error" showIcon title={error} className="mb-3" /> : null}

      {loading ? (
        <Skeleton active paragraph={{ rows: 4 }} />
      ) : items.length === 0 ? (
        <Empty description={t("wallet.ledgerEmpty", { fallback: "Chưa có giao dịch nào" })} />
      ) : (
        <>
          <ul className="m-0 flex list-none flex-col gap-2 p-0">
            {items.map((entry) => (
              <li key={entry.ledgerEntryId}>
                <StatementRow entry={entry} onOpen={() => setDetail(entry)} />
              </li>
            ))}
          </ul>
          <div className="mt-4 flex justify-end">
            <Pagination
              current={page + 1}
              pageSize={PAGE_SIZE}
              total={total}
              showSizeChanger={false}
              onChange={(nextPage) => setPage(nextPage - 1)}
            />
          </div>
        </>
      )}
      </div>

      <Modal
        title={t("wallet.detailTitle", { fallback: "Chi tiết giao dịch" })}
        open={detail != null}
        onCancel={() => setDetail(null)}
        footer={null}
        centered
        destroyOnHidden
      >
        {detail ? <StatementDetail entry={detail} /> : null}
      </Modal>
    </FormPanel>
  )
}

function StatementRow({ entry, onOpen }: { entry: LedgerEntryDto; onOpen: () => void }) {
  const { t } = useTranslation()
  const story = ledgerStory(t, entry.summaryCode)
  const title = entry.cardKind === "TRIP"
    ? (entry.routeName ?? t("wallet.tripTitle", { fallback: "Một chuyến" }))
    : ledgerEntryLabel(t, entry.entryType)

  return (
    <div
      role="button"
      tabIndex={0}
      onClick={onOpen}
      onKeyDown={(e) => {
        if (e.key === "Enter" || e.key === " ") onOpen()
      }}
      className="flex cursor-pointer items-start justify-between gap-3 rounded-lg border border-border bg-surface-muted px-3 py-2.5 transition-colors hover:border-primary"
    >
      <div className="min-w-0">
        <div className="font-medium text-text">{title}</div>
        <PlaceLine entry={entry} />
        {story ? <p className="m-0 mt-1 text-xs leading-snug text-text-muted">{story}</p> : null}
        <div className="mt-1 text-xs text-text-muted">{new Date(entry.postedAt).toLocaleString("vi-VN")}</div>
      </div>
      <AmountColumn entry={entry} />
    </div>
  )
}

function AmountColumn({ entry }: { entry: LedgerEntryDto }) {
  const { t } = useTranslation()
  if (entry.cardKind === "TRIP" && entry.heldVnd != null) {
    return (
      <div className="shrink-0 text-right text-xs">
        <div className="text-text-muted">
          {t("wallet.heldLabel", { fallback: "Đã giữ" })}: {formatVnd(entry.heldVnd)}
        </div>
        <div className="text-text-muted">
          {t("wallet.releasedLabel", { fallback: "Đã hoàn" })}: {entry.releasedVnd != null ? formatVnd(entry.releasedVnd) : "—"}
        </div>
        <div className="mt-1 font-semibold text-text">
          {t("wallet.paidLabel", { fallback: "Thực trả" })}: {entry.paidVnd != null ? formatVnd(entry.paidVnd) : "—"}
        </div>
        <div className="mt-1 text-text-muted">
          {t("wallet.balanceAfterLabel", { fallback: "Số dư sau giao dịch" })}: {formatVnd(entry.balanceAfterVnd)}
        </div>
      </div>
    )
  }
  return (
    <div className="shrink-0 text-right">
      <Tag color={entry.direction === "CR" ? "success" : "error"} className="m-0">
        {entry.direction === "CR" ? "+" : "-"}
        {formatVnd(entry.amountVnd)}
      </Tag>
      <div className="mt-1 text-xs text-text-muted">
        {t("wallet.balanceAfterLabel", { fallback: "Số dư sau giao dịch" })}: {formatVnd(entry.balanceAfterVnd)}
      </div>
    </div>
  )
}

function PlaceLine({ entry }: { entry: LedgerEntryDto }) {
  const { t } = useTranslation()
  if (!entry.routeName && !entry.boardingStopName && !entry.alightingStopName) return null
  const boarding = entry.boardingStopName ?? t("wallet.unknownStop", { fallback: "Không rõ điểm" })
  const alighting = entry.alightingStopName ?? t("wallet.notYetAlighted", { fallback: "Chưa quẹt xuống" })
  return (
    <div className="text-xs text-text-muted">
      {entry.routeName ? <span>{entry.routeName}. </span> : null}
      {entry.boardingStopName || entry.alightingStopName ? (
        <span>
          {boarding} → {alighting}
        </span>
      ) : null}
    </div>
  )
}

function StatementDetail({ entry }: { entry: LedgerEntryDto }) {
  const { t } = useTranslation()
  const story = ledgerStory(t, entry.summaryCode)
  return (
    <Descriptions column={1} bordered size="small" styles={{ label: { width: "160px", fontWeight: 500 } }}>
      {story ? (
        <Descriptions.Item label={t("wallet.detailStory", { fallback: "Diễn giải" })}>{story}</Descriptions.Item>
      ) : null}
      {entry.routeName ? (
        <Descriptions.Item label={t("wallet.routeLabel", { fallback: "Tuyến" })}>{entry.routeName}</Descriptions.Item>
      ) : null}
      {entry.boardingStopName ? (
        <Descriptions.Item label={t("wallet.boardingLabel", { fallback: "Điểm lên" })}>{entry.boardingStopName}</Descriptions.Item>
      ) : null}
      {entry.routeName || entry.alightingStopName ? (
        <Descriptions.Item label={t("wallet.alightingLabel", { fallback: "Điểm xuống" })}>
          {entry.alightingStopName ?? t("wallet.notYetAlighted", { fallback: "Chưa quẹt xuống" })}
        </Descriptions.Item>
      ) : null}
      {entry.cardKind === "TRIP" && entry.heldVnd != null ? (
        <>
          <Descriptions.Item label={t("wallet.heldLabel", { fallback: "Đã giữ" })}>{formatVnd(entry.heldVnd)}</Descriptions.Item>
          <Descriptions.Item label={t("wallet.releasedLabel", { fallback: "Đã hoàn" })}>
            {entry.releasedVnd != null ? formatVnd(entry.releasedVnd) : "—"}
          </Descriptions.Item>
          <Descriptions.Item label={t("wallet.paidLabel", { fallback: "Thực trả" })}>
            {entry.paidVnd != null ? formatVnd(entry.paidVnd) : "—"}
          </Descriptions.Item>
        </>
      ) : (
        <>
          <Descriptions.Item label={t("wallet.detailEntryType", { fallback: "Loại giao dịch" })}>
            {ledgerEntryLabel(t, entry.entryType)}
          </Descriptions.Item>
          <Descriptions.Item label={t("wallet.detailAmount", { fallback: "Số tiền" })}>
            <span className="font-semibold text-primary">
              {entry.direction === "CR" ? "+" : "-"}
              {formatVnd(entry.amountVnd)}
            </span>
          </Descriptions.Item>
        </>
      )}
      <Descriptions.Item label={t("wallet.detailBalanceAfter", { fallback: "Số dư sau giao dịch" })}>
        {formatVnd(entry.balanceAfterVnd)}
      </Descriptions.Item>
      <Descriptions.Item label={t("wallet.detailPostedAt", { fallback: "Thời điểm ghi nhận" })}>
        {new Date(entry.postedAt).toLocaleString("vi-VN")}
      </Descriptions.Item>
      <Descriptions.Item label={t("wallet.detailBusinessDate", { fallback: "Ngày nghiệp vụ" })}>
        {entry.businessDate}
      </Descriptions.Item>
      <Descriptions.Item label={t("wallet.detailEntryId", { fallback: "Mã giao dịch" })}>
        <code className="font-mono text-xs">{entry.ledgerEntryId}</code>
      </Descriptions.Item>
    </Descriptions>
  )
}
