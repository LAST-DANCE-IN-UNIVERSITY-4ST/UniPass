"use client"

import { useEffect, useState } from "react"
import { Alert, DatePicker, Descriptions, Empty, Modal, Pagination, Skeleton, Tag } from "antd"
import type { Dayjs } from "dayjs"
import { FormPanel } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { getWalletLedger } from "../../../services/walletService"
import { ledgerEntryLabel } from "../lib/ledgerLabel"
import type { LedgerEntryDto } from "../../../types/wallet"

const PAGE_SIZE = 10

export interface WalletLedgerListProps {
  transitAccountId: string
  /** Bumped by the parent after a successful top-up, to refresh page 1 without prop drilling the whole list. */
  refreshToken: number
}

/** Mobile passenger pattern "card list" + date filter, read-only statement of the wallet (UNI-72 Q7). */
export function WalletLedgerList({ transitAccountId, refreshToken }: WalletLedgerListProps) {
  const { t } = useTranslation()
  const [page, setPage] = useState(0)
  const [range, setRange] = useState<[Dayjs, Dayjs] | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [items, setItems] = useState<LedgerEntryDto[]>([])
  const [total, setTotal] = useState(0)
  const [detail, setDetail] = useState<LedgerEntryDto | null>(null)

  // Back to page 1 whenever the filter or a top-up changes the result set — adjusted during render (React's own
  // pattern for this), not inside an Effect, so this is a single render pass rather than a render-then-Effect.
  const resetKey = `${refreshToken}|${range ? range.map((d) => d.valueOf()).join(",") : ""}`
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
  }, [transitAccountId, page, range, refreshToken, t])

  return (
    <FormPanel>
      <div className="flex flex-wrap items-center justify-between gap-3 px-4 py-3.5 sm:px-5" style={{ borderBottom: "1px solid var(--color-border)" }}>
        <h2 className="m-0 text-base font-bold sm:text-lg" style={{ color: "var(--color-text)" }}>
          {t("wallet.ledgerTitle", { fallback: "Lịch sử giao dịch" })}
        </h2>
        <DatePicker.RangePicker
          value={range}
          onChange={(value) => setRange(value as [Dayjs, Dayjs] | null)}
          placeholder={[t("wallet.filterFrom", { fallback: "Từ ngày" }), t("wallet.filterTo", { fallback: "Đến ngày" })]}
        />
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
              <li
                key={entry.ledgerEntryId}
                role="button"
                tabIndex={0}
                onClick={() => setDetail(entry)}
                onKeyDown={(e) => {
                  if (e.key === "Enter" || e.key === " ") setDetail(entry)
                }}
                className="flex cursor-pointer items-center justify-between gap-3 rounded-lg border border-border bg-surface-muted px-3 py-2.5 transition-colors hover:border-primary"
              >
                <div className="min-w-0">
                  <div className="font-medium text-text">{ledgerEntryLabel(t, entry.entryType)}</div>
                  <div className="text-xs text-text-muted">{new Date(entry.postedAt).toLocaleString("vi-VN")}</div>
                </div>
                <div className="shrink-0 text-right">
                  <Tag color={entry.direction === "CR" ? "success" : "error"} className="m-0">
                    {entry.direction === "CR" ? "+" : "-"}
                    {entry.amountVnd.toLocaleString("vi-VN")}đ
                  </Tag>
                  <div className="mt-1 text-xs text-text-muted">
                    {t("wallet.balanceAfterLabel", { fallback: "Số dư sau giao dịch" })}: {entry.balanceAfterVnd.toLocaleString("vi-VN")}đ
                  </div>
                </div>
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
        {detail ? (
          <Descriptions column={1} bordered size="small" styles={{ label: { width: "160px", fontWeight: 500 } }}>
            <Descriptions.Item label={t("wallet.detailEntryId", { fallback: "Mã giao dịch" })}>
              <code className="font-mono text-xs">{detail.ledgerEntryId}</code>
            </Descriptions.Item>
            <Descriptions.Item label={t("wallet.detailEntryType", { fallback: "Loại giao dịch" })}>
              {ledgerEntryLabel(t, detail.entryType)}
            </Descriptions.Item>
            <Descriptions.Item label={t("wallet.detailDirection", { fallback: "Chiều giao dịch" })}>
              <Tag color={detail.direction === "CR" ? "success" : "error"} className="m-0">
                {detail.direction === "CR"
                  ? t("wallet.directionCredit", { fallback: "Cộng vào ví" })
                  : t("wallet.directionDebit", { fallback: "Trừ khỏi ví" })}
              </Tag>
            </Descriptions.Item>
            <Descriptions.Item label={t("wallet.detailAmount", { fallback: "Số tiền" })}>
              <span className="font-semibold text-primary">
                {detail.direction === "CR" ? "+" : "-"}
                {detail.amountVnd.toLocaleString("vi-VN")}đ
              </span>
            </Descriptions.Item>
            <Descriptions.Item label={t("wallet.detailBalanceAfter", { fallback: "Số dư sau giao dịch" })}>
              {detail.balanceAfterVnd.toLocaleString("vi-VN")}đ
            </Descriptions.Item>
            <Descriptions.Item label={t("wallet.detailPostedAt", { fallback: "Thời điểm ghi nhận" })}>
              {new Date(detail.postedAt).toLocaleString("vi-VN")}
            </Descriptions.Item>
            <Descriptions.Item label={t("wallet.detailBusinessDate", { fallback: "Ngày nghiệp vụ" })}>
              {detail.businessDate}
            </Descriptions.Item>
          </Descriptions>
        ) : null}
      </Modal>
    </FormPanel>
  )
}
