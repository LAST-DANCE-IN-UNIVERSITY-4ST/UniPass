"use client"

import { useEffect, useMemo, useState } from "react"
import { CopyOutlined } from "@ant-design/icons"
import { Alert, Button, Card, QRCode, Spin, Typography, message } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { activateAppQr, fetchCurrentQr, listMyFareMedia } from "../../../services/fareMediumService"
import type { FareMediumDto, QrCodeDto } from "../../../types/fareMedium"

const QR_REFRESH_MS = 28_000

export function MyCardPanel() {
  const { t } = useTranslation()
  const [cards, setCards] = useState<FareMediumDto[]>([])
  const [qr, setQr] = useState<QrCodeDto | null>(null)
  const [loading, setLoading] = useState(true)
  const [activating, setActivating] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [cardsVersion, setCardsVersion] = useState(0)

  const activeAppQr = useMemo(
    () => cards.find((c) => c.mediumType === "APP_QR" && c.status === "ACTIVE"),
    [cards],
  )
  const transitAccountId = cards[0]?.transitAccountId
  const activeMediumId = activeAppQr?.fareMediumId

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const list = await listMyFareMedia()
        if (!cancelled) setCards(list)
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
    if (!activeMediumId) return
    let cancelled = false
    const refresh = async () => {
      try {
        const next = await fetchCurrentQr(activeMediumId)
        if (!cancelled) setQr(next)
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
    return () => {
      cancelled = true
      window.clearInterval(timer)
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

  return (
    <div className="mx-auto flex w-full max-w-lg flex-col gap-4 px-3 py-4 sm:px-0">
      <div>
        <Typography.Title level={3} className="!mb-1 !text-text">
          {t("card.title", { fallback: "Thẻ ảo & mã QR" })}
        </Typography.Title>
        <Typography.Paragraph type="secondary" className="!mb-0">
          {t("card.subtitle", {
            fallback: "Mã QR đổi mỗi 30 giây. Dùng tại cổng soát vé (nhân viên quẹt hộ).",
          })}
        </Typography.Paragraph>
      </div>

      {error ? <Alert type="error" showIcon message={error} /> : null}

      <Spin spinning={loading}>
        <Card className="border-border shadow-card">
          {!activeAppQr ? (
            <div className="space-y-3 text-center">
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
              <Typography.Text>
                {t("card.tokenLast4", { fallback: "Thẻ" })} •••• {activeAppQr.tokenLast4}
              </Typography.Text>
              {qr && activeMediumId ? (
                <>
                  <QRCode key={activeMediumId} value={qr.qrCode} size={220} bordered={false} />
                  <Typography.Text type="secondary" className="text-center text-xs">
                    {t("card.qrHint", { fallback: "QR tự làm mới; hết hạn sau 30 giây." })}
                  </Typography.Text>
                  <Button
                    type="default"
                    icon={<CopyOutlined />}
                    className="w-full max-w-xs"
                    onClick={() => {
                      void navigator.clipboard.writeText(qr.qrCode).then(
                        () => message.success(t("card.copyQrOk", { fallback: "Đã sao chép mã QR." })),
                        () => message.error(t("card.copyQrFail", { fallback: "Không sao chép được." })),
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
