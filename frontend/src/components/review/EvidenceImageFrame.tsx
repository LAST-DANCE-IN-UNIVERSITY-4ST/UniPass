"use client"

import { Spin, Typography } from "antd"
import { useTranslation } from "../../lib/i18n/i18nContext"
import type { EvidenceImageSource } from "./useEvidenceImageSources"

type EvidenceImageFrameProps = {
  source: EvidenceImageSource
  alt: string
  /** Size classes of the picture once it is shown. */
  imageClassName: string
  onLoad: (key: string) => void
  onError: (key: string) => void
}

/** One evidence image: its frame and label show at once, with a spinner while it loads, the picture when it is ready, or the error. */
export function EvidenceImageFrame({ source, alt, imageClassName, onLoad, onError }: EvidenceImageFrameProps) {
  const { t } = useTranslation()
  return (
    <div className="space-y-1">
      {source.label ? (
        <Typography.Text type="secondary" className="text-sm">
          {source.label}
        </Typography.Text>
      ) : null}
      <div className="relative overflow-hidden rounded border border-border bg-surface">
        {source.status === "loading" && source.src === null ? (
          <div className="flex min-h-[10rem] flex-col items-center justify-center gap-2 p-4" role="status">
            <Spin />
            <span className="text-xs text-text-muted">{t("common.loading", { fallback: "Đang tải..." })}</span>
          </div>
        ) : null}
        {source.status === "loading" && source.src !== null ? (
          <div className="absolute inset-0 z-10 flex min-h-[10rem] flex-col items-center justify-center gap-2 p-4" role="status">
            <Spin />
            <span className="text-xs text-text-muted">{t("common.loading", { fallback: "Đang tải..." })}</span>
          </div>
        ) : null}
        {source.status === "failed" ? (
          <div className="flex min-h-[10rem] items-center justify-center p-4 text-center" role="alert">
            <Typography.Text type="danger">
              {t("common.imageLoadError", { fallback: "Không tải được ảnh. Thử lại sau." })}
            </Typography.Text>
          </div>
        ) : null}
        {source.src !== null && source.status !== "failed" ? (
          /* eslint-disable-next-line @next/next/no-img-element */
          <img
            src={source.src}
            alt={alt}
            onLoad={() => onLoad(source.key)}
            onError={() => onError(source.key)}
            className={source.status === "loaded" ? imageClassName : `${imageClassName} invisible`}
          />
        ) : null}
      </div>
    </div>
  )
}
