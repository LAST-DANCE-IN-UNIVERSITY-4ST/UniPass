"use client"

import { useEffect, useMemo, useState } from "react"
import { ClockCircleOutlined, CopyOutlined, EyeInvisibleOutlined, EyeOutlined, IdcardOutlined } from "@ant-design/icons"
import { Alert, Button, Card, QRCode, Spin, Typography } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { activateAppQr, fetchCurrentQr, listMyFareMedia } from "../../../services/fareMediumService"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { getWalletBalance } from "../../../services/walletService"
import type { FareMediumDto, QrCodeDto } from "../../../types/fareMedium"

const QR_REFRESH_MS = 28_000

function formatVnd(amount: number): string {
  return `${amount.toLocaleString("vi-VN")} ₫`
}

export function MyCardPanel() {
  const { t } = useTranslation()
  const [cards, setCards] = useState<FareMediumDto[]>([])
  const [transitAccountId, setTransitAccountId] = useState<string | null>(null)
  const [qr, setQr] = useState<QrCodeDto | null>(null)
  const [loading, setLoading] = useState(true)
  const [activating, setActivating] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [cardsVersion, setCardsVersion] = useState(0)
  const [balanceVnd, setBalanceVnd] = useState<number | null>(null)
  const [balanceVisible, setBalanceVisible] = useState(false)
  const [balanceError, setBalanceError] = useState<string | null>(null)
  const [copyFeedback, setCopyFeedback] = useState<{ type: "success" | "error"; text: string } | null>(null)
  const [secondsToRefresh, setSecondsToRefresh] = useState(QR_REFRESH_MS / 1000)

  const activeAppQr = useMemo(
    () => cards.find((c) => c.mediumType === "APP_QR" && c.status === "ACTIVE"),
    [cards],
  )
  const activeMediumId = activeAppQr?.fareMediumId

  // The account resolves through its own "mine" endpoint (same as BuyTicketFlow/WalletPanel), not from the card
  // list: a passenger who already has a wallet/tickets but has never had a card issued must still see "Kích hoạt
  // thẻ ảo", not "Chưa có tài khoản liên thông" (bug found during UNI-72 UI review — `cards[0]?.transitAccountId`
  // was empty for exactly that passenger, so the activate button never rendered).
  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const [account, list] = await Promise.all([fetchMyTransitAccount(), listMyFareMedia()])
        if (!cancelled) {
          setTransitAccountId(account.transitAccountId)
          setCards(list)
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof ApiError
              ? err.message || t("card.loadError", { fallback: "Không tải được danh sách thẻ." })
              : t("card.loadError", { fallback: "Không tải được danh sách thẻ." }),
          )
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [t, cardsVersion])

  useEffect(() => {
    if (!transitAccountId) return
    let cancelled = false
    const loadBalance = async () => {
      setBalanceError(null)
      try {
        const wallet = await getWalletBalance(transitAccountId)
        if (!cancelled) setBalanceVnd(wallet.balanceVnd)
      } catch (err) {
        if (!cancelled) {
          setBalanceVnd(null)
          setBalanceError(
            err instanceof ApiError
              ? err.message || t("card.balanceError", { fallback: "Không tải được số dư ví." })
              : t("card.balanceError", { fallback: "Không tải được số dư ví." }),
          )
        }
      }
    }
    void loadBalance()
    return () => {
      cancelled = true
    }
  }, [t, transitAccountId, cardsVersion])

  useEffect(() => {
    if (!activeMediumId) return
    let cancelled = false
    const refresh = async () => {
      try {
        const next = await fetchCurrentQr(activeMediumId)
        if (!cancelled) {
          setQr(next)
          setSecondsToRefresh(QR_REFRESH_MS / 1000)
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof ApiError
              ? err.message
              : t("card.qrError", { fallback: "Không lấy được mã QR." }),
          )
        }
      }
    }
    void refresh()
    const timer = window.setInterval(() => void refresh(), QR_REFRESH_MS)
    const ticker = window.setInterval(() => setSecondsToRefresh((s) => (s > 0 ? s - 1 : 0)), 1000)
    return () => {
      cancelled = true
      window.clearInterval(timer)
      window.clearInterval(ticker)
    }
  }, [activeMediumId, t])

  const onActivate = async () => {
    if (!transitAccountId) return
    setActivating(true)
    setError(null)
    try {
      await activateAppQr(transitAccountId)
      setCardsVersion((v) => v + 1)
    } catch (err) {
      setError(
        err instanceof ApiError
          ? err.message
          : t("card.activateError", { fallback: "Không kích hoạt được thẻ ảo." }),
      )
    } finally {
      setActivating(false)
    }
  }

  const balanceRow =
    transitAccountId != null ? (
      <div className="flex w-full max-w-xs items-center justify-between gap-2 rounded-md border border-border bg-surface-muted px-3 py-2">
        <div className="min-w-0">
          <Typography.Text type="secondary" className="block text-xs">
            {t("card.balanceLabel", { fallback: "Số dư ví" })}
          </Typography.Text>
          <Typography.Text className="font-medium tabular-nums text-text">
            {balanceError
              ? "—"
              : balanceVnd == null
                ? "…"
                : balanceVisible
                  ? formatVnd(balanceVnd)
                  : "•••••• ₫"}
          </Typography.Text>
        </div>
        <Button
          type="text"
          aria-label={
            balanceVisible
              ? t("card.hideBalance", { fallback: "Ẩn số dư" })
              : t("card.showBalance", { fallback: "Hiện số dư" })
          }
          icon={balanceVisible ? <EyeInvisibleOutlined /> : <EyeOutlined />}
          onClick={() => setBalanceVisible((v) => !v)}
          disabled={balanceVnd == null && !balanceError}
        />
      </div>
    ) : null

  return (
    <div className="mx-auto flex w-full max-w-lg flex-col gap-4 px-3 py-4 sm:px-0">
      <PageHero
        title={t("card.title", { fallback: "Thẻ ảo & mã QR" })}
        subtitle={t("card.subtitle", {
          fallback: "Mã QR đổi mỗi 30 giây. Dùng tại cổng soát vé (nhân viên quẹt hộ).",
        })}
        icon={IdcardOutlined}
      />

      {error ? <Alert type="error" showIcon message={error} /> : null}
      {balanceError ? <Alert type="warning" showIcon message={balanceError} /> : null}

      <Spin spinning={loading}>
        <Card className="border-border shadow-card">
          {!activeAppQr ? (
            <div className="flex flex-col items-center gap-3 text-center">
              {balanceRow}
              <Typography.Text type="secondary">
                {transitAccountId
                  ? t("card.noAppQr", { fallback: "Chưa có thẻ ảo ACTIVE. Kích hoạt để nhận QR." })
                  : t("card.noAccount", {
                      fallback: "Chưa có tài khoản liên thông. Nạp ví hoặc mua vé trước.",
                    })}
              </Typography.Text>
              {transitAccountId ? (
                <Button type="primary" loading={activating} onClick={() => void onActivate()}>
                  {t("card.activate", { fallback: "Kích hoạt thẻ ảo" })}
                </Button>
              ) : null}
            </div>
          ) : (
            <div className="flex flex-col items-center gap-4">
              {balanceRow}
              <Typography.Text>
                {t("card.tokenLast4", { fallback: "Thẻ" })} •••• {activeAppQr.tokenLast4}
              </Typography.Text>
              {qr && activeMediumId ? (
                <>
                  <div
                    className="rounded-2xl p-4"
                    style={{ border: "2px dashed var(--color-primary-border)", backgroundColor: "var(--color-surface)" }}
                  >
                    <QRCode key={activeMediumId} value={qr.qrCode} size={220} bordered={false} />
                  </div>
                  <div
                    className="flex items-center gap-2 rounded-full px-3 py-1"
                    style={{ backgroundColor: "var(--color-primary-soft)", color: "var(--color-primary)" }}
                  >
                    <ClockCircleOutlined aria-hidden />
                    <span className="font-mono text-lg font-bold tabular-nums">
                      00:{secondsToRefresh.toString().padStart(2, "0")}
                    </span>
                  </div>
                  <Typography.Text type="secondary" className="text-center text-xs">
                    {t("card.qrHint", { fallback: "QR tự làm mới; hết hạn sau 30 giây." })}
                  </Typography.Text>
                  {copyFeedback ? (
                    <Alert type={copyFeedback.type} showIcon title={copyFeedback.text} className="w-full max-w-xs" />
                  ) : null}
                  <Button
                    type="default"
                    icon={<CopyOutlined />}
                    className="w-full max-w-xs"
                    onClick={() => {
                      void navigator.clipboard.writeText(qr.qrCode).then(
                        () => setCopyFeedback({ type: "success", text: t("card.copyQrOk", { fallback: "Đã sao chép mã QR." }) }),
                        () => setCopyFeedback({ type: "error", text: t("card.copyQrFail", { fallback: "Không sao chép được." }) }),
                      )
                    }}
                  >
                    {t("card.copyQr", { fallback: "Sao chép mã cho cổng" })}
                  </Button>
                  <Typography.Paragraph
                    copyable={{ text: qr.qrCode, tooltips: false }}
                    className="!mb-0 max-w-full break-all text-center font-mono text-[10px] text-text-muted"
                  >
                    {t("card.qrPayloadLabel", { fallback: "Chuỗi UP1" })}
                  </Typography.Paragraph>
                </>
              ) : (
                <Spin tip={t("card.loadingQr", { fallback: "Đang tạo QR..." })} />
              )}
            </div>
          )}
        </Card>
      </Spin>
    </div>
  )
}
