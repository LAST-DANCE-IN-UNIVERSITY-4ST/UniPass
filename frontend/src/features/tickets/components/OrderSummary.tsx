"use client"

import { useCallback, useEffect, useState } from "react"
import { Alert, Button, Descriptions, Input, Modal, Tag } from "antd"
import { CheckCircleOutlined } from "@ant-design/icons"
import Link from "next/link"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ConcessionRefundPolicyNote } from "./ConcessionRefundPolicyNote"
import { PurchaseStepShell } from "./PurchaseStepShell"
import { PurchaseSuccess } from "./PurchaseSuccess"
import { productLabel } from "../lib/productLabel"
import { listLegalBasis } from "../../../services/ticketOrderService"
import { getWalletPinStatus } from "../../../services/walletService"
import type { LegalDocumentDto, PayTicketOrderResult, TicketOrder } from "../../../types/ticket"
import type { WalletPinStatusDto } from "../../../types/wallet"
import { formatDateTime } from "../../clearing/lib/clearingFormat"
import { WalletSetupRequiredModal } from "../../wallet/components/WalletSetupRequiredModal"

export interface OrderSummaryProps {
  order: TicketOrder
  /** Standard catalog price of the chosen product, when the server sent one and it is higher than the amount due. */
  listPriceVnd?: number
  /** The account that pays; its wallet PIN is read here so a missing PIN can be set without leaving the step (UNI-91 Q25). */
  transitAccountId: string
  paying: boolean
  payResult: PayTicketOrderResult | null
  errorMessage: string | null
  isInsufficientBalance: boolean
  onPay: (pin: string) => void
  onChangeSelection: () => void
  onBuyAnother: () => void
}

const RIDER_CLASS_LABEL: Record<string, { key: string; fallback: string }> = {
  STANDARD: { key: "ticket.riderClassStandard", fallback: "Phổ thông" },
  PRIORITY: { key: "ticket.riderClassPriority", fallback: "Ưu tiên" },
}

/** T16a step 2-3: the server-fixed price, pay, and the result — every amount shown is server data, nothing is computed here. */
export function OrderSummary({
  order,
  listPriceVnd,
  transitAccountId,
  paying,
  payResult,
  errorMessage,
  isInsufficientBalance,
  onPay,
  onChangeSelection,
  onBuyAnother,
}: OrderSummaryProps) {
  const { t } = useTranslation()
  const line = order.lines[0]
  const [invoiceOpen, setInvoiceOpen] = useState(false)
  const [pin, setPin] = useState("")
  // The legal documents behind the prices come from tblLegalDocument (UNI-90 Q14); a failed load only hides the lines.
  const [legalBasis, setLegalBasis] = useState<LegalDocumentDto[]>([])
  useEffect(() => {
    let cancelled = false
    void listLegalBasis().then(
      (rows) => {
        if (!cancelled) setLegalBasis(rows)
      },
      () => undefined,
    )
    return () => {
      cancelled = true
    }
  }, [])
  // A free order (0 VND, FREE_POOR) has no payment step and no PIN; the issue call is still made (UNI-90 Q16).
  const needsPin = order.totalAmountVnd > 0
  // Whether the wallet has a PIN yet. Unknown (still loading or the read failed) shows the PIN box as before; the server
  // still refuses a wrong PIN (UNI-91 Q25).
  const [pinStatus, setPinStatus] = useState<WalletPinStatusDto | null>(null)
  const loadPinStatus = useCallback(async () => {
    try {
      setPinStatus(await getWalletPinStatus(transitAccountId))
    } catch {
      setPinStatus(null)
    }
  }, [transitAccountId])
  useEffect(() => {
    if (needsPin) void loadPinStatus()
  }, [needsPin, loadPinStatus])
  const needsPinSetup = needsPin && pinStatus !== null && !pinStatus.pinSet
  // The wallet has no PIN yet: the buyer is asked once to set it up on the wallet page (UNI-91 Q25).
  const [setupModalDismissed, setSetupModalDismissed] = useState(false)
  const setupModalOpen = needsPinSetup && !setupModalDismissed

  if (payResult) {
    const ticket = payResult.tickets[0]
    const paidOrder = payResult.order
    return (
      <>
        <PurchaseSuccess result={payResult} onViewDetail={() => setInvoiceOpen(true)} onBuyAnother={onBuyAnother} />
        <Modal
          title={t("ticket.invoiceTitle", { fallback: "Chi tiết hóa đơn" })}
          open={invoiceOpen}
          onCancel={() => setInvoiceOpen(false)}
          footer={
            <Button type="primary" onClick={onBuyAnother}>
              {t("ticket.buyAnother", { fallback: "Mua vé khác" })}
            </Button>
          }
          centered
          destroyOnHidden
        >
          {ticket ? (
            <Descriptions column={1} bordered size="small" styles={{ label: { width: "160px", fontWeight: 500 } }}>
              <Descriptions.Item label={t("ticket.orderNoLabel", { fallback: "Mã đơn hàng" })}>
                <span className="font-mono font-semibold">{paidOrder.orderNo}</span>
              </Descriptions.Item>
              <Descriptions.Item label={t("ticket.ticketNoLabel", { fallback: "Mã vé" })}>
                <span className="font-mono font-semibold">{ticket.ticketNo}</span>
              </Descriptions.Item>
              <Descriptions.Item label={t("ticket.chooseProduct", { fallback: "Loại vé" })}>
                {productLabel(t, ticket.productCode)}
              </Descriptions.Item>
              <Descriptions.Item label={t("ticket.riderClassLabel", { fallback: "Đối tượng" })}>
                {t(RIDER_CLASS_LABEL[ticket.riderClass]?.key ?? "", {
                  fallback: RIDER_CLASS_LABEL[ticket.riderClass]?.fallback ?? ticket.riderClass,
                })}
              </Descriptions.Item>
              <Descriptions.Item label={t("ticket.pricePaidLabel", { fallback: "Đã thanh toán" })}>
                <span className="font-semibold text-primary">{ticket.pricePaidVnd.toLocaleString("vi-VN")}đ</span>
              </Descriptions.Item>
              <Descriptions.Item label={t("ticket.purchasedAtLabel", { fallback: "Ngày mua" })}>
                {formatDateTime(ticket.purchasedAt)}
              </Descriptions.Item>
            </Descriptions>
          ) : null}
        </Modal>
      </>
    )
  }

  return (
    <PurchaseStepShell
      icon={CheckCircleOutlined}
      title={t("ticket.orderSummaryTitle", { fallback: "Xác nhận đơn hàng" })}
      subtitle={t("ticket.purchase.confirmSubtitle", {
        fallback: "Kiểm tra lại thông tin vé trước khi thanh toán.",
      })}
      footer={
        <>
          <Button onClick={onChangeSelection} className="h-12 min-w-40 rounded-full px-6">
            {t("ticket.changeSelection", { fallback: "Chọn lại" })}
          </Button>
          <Button
            type="primary"
            size="large"
            loading={paying}
            disabled={needsPin && (needsPinSetup || pin.length !== 6)}
            onClick={() => onPay(pin)}
            className="h-12 min-w-56 rounded-full font-semibold"
          >
            {needsPin
              ? t("ticket.payWithWallet", { fallback: "Thanh toán bằng ví" })
              : t("ticket.purchase.issueFree", { fallback: "Phát hành vé" })}
          </Button>
        </>
      }
    >
      {line ? (
        <article className="overflow-hidden rounded-2xl border border-border bg-surface shadow-card">
          <header className="bg-primary px-5 py-5 text-text-inverse">
            <p className="m-0 text-xs font-semibold">{t("ticket.passScope", { fallback: "Buýt + Metro" })}</p>
            {listPriceVnd != null && listPriceVnd > order.totalAmountVnd ? (
              <p className="m-0 mt-2 text-sm line-through opacity-80">{listPriceVnd.toLocaleString("vi-VN")}đ</p>
            ) : null}
            <p className="m-0 mt-2 text-4xl font-bold tabular-nums leading-none">{order.totalAmountVnd.toLocaleString("vi-VN")}đ</p>
            <p className="m-0 mt-2 text-sm">{t("ticket.priceLabel", { fallback: "Số tiền cần trả" })}</p>
          </header>
          <div className="flex items-center justify-between gap-3 border-t border-dashed border-border px-5 py-4">
            <div>
              <p className="m-0 text-xs text-text-muted">{t("ticket.chooseProduct", { fallback: "Loại vé" })}</p>
              <p className="m-0 mt-0.5 text-base font-bold text-text">{productLabel(t, line.productCode)}</p>
            </div>
            <Tag color="success" className="m-0">
              {t(RIDER_CLASS_LABEL[line.riderClass]?.key ?? "", {
                fallback: RIDER_CLASS_LABEL[line.riderClass]?.fallback ?? line.riderClass,
              })}
            </Tag>
          </div>
        </article>
      ) : null}

      <section className="rounded-xl border border-border bg-surface-muted p-4" aria-label="ticket info">
        <h3 className="m-0 text-sm font-bold text-text">{t("ticket.purchase.infoTitle", { fallback: "Thông tin vé" })}</h3>
        <dl className="m-0 mt-2 grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-sm text-text">
          <dt className="text-text-muted">{t("ticket.purchase.activation", { fallback: "Kích hoạt" })}</dt>
          <dd className="m-0">
            {t("ticket.purchase.activationValue", { fallback: "Thời hạn vé được tính từ lần quẹt đầu tiên" })}
          </dd>
          <dt className="text-text-muted">{t("ticket.priceLabel", { fallback: "Số tiền cần trả" })}</dt>
          <dd className="m-0 font-semibold tabular-nums">{order.totalAmountVnd.toLocaleString("vi-VN")}đ</dd>
          <dt className="text-text-muted">{t("ticket.riderClassLabel", { fallback: "Đối tượng" })}</dt>
          <dd className="m-0">
            {line
              ? t(RIDER_CLASS_LABEL[line.riderClass]?.key ?? "", {
                  fallback: RIDER_CLASS_LABEL[line.riderClass]?.fallback ?? line.riderClass,
                })
              : ""}
          </dd>
        </dl>
        <h3 className="m-0 mt-3 text-sm font-bold text-text">{t("ticket.purchase.termsTitle", { fallback: "Điều kiện sử dụng" })}</h3>
        <ul className="m-0 mt-1 list-disc pl-5 text-sm text-text">
          <li>
            {t("ticket.purchase.term1", {
              fallback: "Vé ngày, tuần, tháng có hiệu lực từ lần quẹt đầu tiên. Ngày lễ, Tết không được cộng thêm vào số ngày hiệu lực.",
            })}
          </li>
          <li>
            {t("ticket.purchase.term2", {
              fallback: "Dùng được trên xe buýt có trợ giá và hai tuyến metro 2A, 3.1, bằng thẻ ảo trên điện thoại.",
            })}
          </li>
          <li>
            {t("ticket.purchase.term3", {
              fallback: "Chỉ vé tháng mới có giá ưu tiên, dành cho đối tượng đã được duyệt hồ sơ.",
            })}
          </li>
        </ul>
        {legalBasis.length > 0 ? (
          <div className="mt-2 text-xs text-text-muted">
            <p className="m-0 font-semibold">{t("ticket.purchase.legalBasis", { fallback: "Căn cứ pháp lý" })}</p>
            <ul className="m-0 list-disc pl-5">
              {legalBasis.map((doc) => (
                <li key={doc.documentCode}>{[doc.documentNo, doc.title].filter(Boolean).join(" · ")}</li>
              ))}
            </ul>
          </div>
        ) : null}
      </section>

      <ConcessionRefundPolicyNote />

      {needsPinSetup ? (
        <>
          <Alert
            type="info"
            showIcon
            title={t("ticket.purchase.pinRequired", {
              fallback: "Ví của bạn chưa được khởi tạo. Khởi tạo ví để thanh toán vé.",
            })}
          />
          <WalletSetupRequiredModal open={setupModalOpen} onClose={() => setSetupModalDismissed(true)} />
        </>
      ) : needsPin ? (
        <label className="flex flex-col items-center gap-2 text-sm text-text">
          {t("ticket.purchase.pinLabel", { fallback: "Nhập mã PIN ví để thanh toán" })}
          <Input.OTP length={6} mask value={pin} onChange={setPin} formatter={(value) => value.replace(/\D/g, "")} />
        </label>
      ) : null}

      {errorMessage ? (
        <Alert
          type="error"
          showIcon
          title={isInsufficientBalance ? t("ticket.insufficientBalance", { fallback: errorMessage }) : errorMessage}
          action={
            isInsufficientBalance ? (
              <Link href="/wallet?tab=topup&returnTo=%2Fhome%23buy" className="font-medium text-primary">
                {t("ticket.goToWallet", { fallback: "Nạp tiền vào ví" })}
              </Link>
            ) : undefined
          }
        />
      ) : null}
    </PurchaseStepShell>
  )
}
