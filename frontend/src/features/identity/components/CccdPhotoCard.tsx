"use client"

import { useRef, useState } from "react"
import type { UploadFile } from "antd/es/upload/interface"
import { App, Button } from "antd"
import { CheckCircleFilled, DeleteOutlined, PlusOutlined, ReloadOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { isCccdPhotoFile, isPhotoWithinLimit, previewFromFile, revokePreviews } from "../lib/photoPreview"

const CCCD_ACCEPT = "image/jpeg,image/jpg,image/png,image/webp,.jpg,.jpeg,.png,.webp"

type Props = {
  step: 1 | 2
  side: "front" | "back"
  label: string
  hint: string
  fileList: UploadFile[]
  disabled?: boolean
  onChange: (next: UploadFile[]) => void
}

/** A faint drawing of the card side (portrait and lines on the front, barcode on the back) so the rider knows which side to take. */
function CardSketch({ side }: { side: "front" | "back" }) {
  return side === "front" ? (
    <span aria-hidden className="flex w-28 gap-2 opacity-60">
      <span className="h-14 w-10 shrink-0 rounded-md bg-primary-border" />
      <span className="flex flex-1 flex-col justify-center gap-1.5">
        <span className="h-1.5 w-full rounded-full bg-primary-border" />
        <span className="h-1.5 w-4/5 rounded-full bg-primary-border" />
        <span className="h-1.5 w-3/5 rounded-full bg-primary-border" />
      </span>
    </span>
  ) : (
    <span aria-hidden className="flex w-28 flex-col gap-1.5 opacity-60">
      <span className="h-1.5 w-full rounded-full bg-primary-border" />
      <span className="h-1.5 w-3/4 rounded-full bg-primary-border" />
      <span className="mt-1 flex h-8 items-stretch gap-0.5">
        {[2, 1, 3, 1, 2, 1, 1, 3, 1, 2, 1, 3].map((w, i) => (
          <span key={i} className="rounded-sm bg-primary-border" style={{ width: `${w * 2}px` }} />
        ))}
      </span>
    </span>
  )
}

/**
 * One side of the citizen ID: a card-shaped drop zone (click or drag a photo in), then the picked photo with a "chosen" badge and
 * replace/remove buttons. The photo is shrunk under 5 MB before it is kept (UNI-90).
 */
export function CccdPhotoCard({ step, side, label, hint, fileList, disabled = false, onChange }: Props) {
  const { t } = useTranslation()
  const { message: toast } = App.useApp()
  const inputRef = useRef<HTMLInputElement>(null)
  const [over, setOver] = useState(false)
  const preview = fileList[0]?.preview || fileList[0]?.thumbUrl

  const take = async (file: File | undefined) => {
    if (!file) return
    if (!isCccdPhotoFile(file)) {
      toast.warning(
        t("identity.photoUnsupported", {
          fallback: "Chỉ hỗ trợ ảnh JPG, JPEG, PNG hoặc WEBP (tối đa 5 MB). HEIC và PDF không dùng được.",
        }),
      )
      return
    }
    const next = await previewFromFile(file)
    const kept = next[0]?.originFileObj as File | undefined
    if (kept && !isPhotoWithinLimit(kept)) {
      revokePreviews(next)
      toast.warning(t("privacy.photoTooBig", { fallback: "Ảnh lớn hơn 5 MB. Hãy chọn ảnh nhỏ hơn." }))
      return
    }
    revokePreviews(fileList)
    onChange(next)
  }

  return (
    <div className="flex flex-col gap-2">
      <div className="flex items-center gap-2">
        <span className="flex h-6 w-6 items-center justify-center rounded-full bg-primary text-xs font-bold text-text-inverse">{step}</span>
        <span className="text-sm font-bold text-text">{label}</span>
      </div>
      <input
        ref={inputRef}
        type="file"
        accept={CCCD_ACCEPT}
        className="hidden"
        disabled={disabled}
        onChange={(event) => {
          void take(event.target.files?.[0])
          event.target.value = ""
        }}
      />
      {preview ? (
        <div className="group relative aspect-[1.586/1] overflow-hidden rounded-2xl border border-primary-border bg-surface-muted shadow-card">
          {/* eslint-disable-next-line @next/next/no-img-element -- a local blob preview */}
          <img src={preview} alt={fileList[0]?.name || label} className="h-full w-full object-contain" />
          <span className="absolute left-2 top-2 inline-flex items-center gap-1 rounded-full bg-success px-2.5 py-1 text-xs font-bold text-text-inverse shadow-card">
            <CheckCircleFilled aria-hidden />
            {t("identity.flow.picked", { fallback: "Đã chọn" })}
          </span>
          <div className="absolute inset-x-0 bottom-0 flex justify-center gap-2 bg-surface/90 p-2 backdrop-blur-sm">
            <Button size="small" icon={<ReloadOutlined aria-hidden />} disabled={disabled} onClick={() => inputRef.current?.click()}>
              {t("identity.replacePhoto", { fallback: "Đổi ảnh" })}
            </Button>
            <Button
              size="small"
              danger
              icon={<DeleteOutlined aria-hidden />}
              disabled={disabled}
              onClick={() => {
                revokePreviews(fileList)
                onChange([])
              }}
            >
              {t("common.delete", { fallback: "Xóa" })}
            </Button>
          </div>
        </div>
      ) : (
        <button
          type="button"
          disabled={disabled}
          onClick={() => inputRef.current?.click()}
          onDragOver={(event) => {
            event.preventDefault()
            setOver(true)
          }}
          onDragLeave={() => setOver(false)}
          onDrop={(event) => {
            event.preventDefault()
            setOver(false)
            void take(event.dataTransfer.files[0])
          }}
          className={`flex aspect-[1.586/1] w-full cursor-pointer flex-col items-center justify-center gap-3 rounded-2xl border-2 border-dashed p-4 text-center transition-colors disabled:cursor-not-allowed disabled:opacity-60 ${
            over ? "border-primary bg-primary-soft" : "border-primary-border bg-surface-muted hover:border-primary hover:bg-primary-soft"
          }`}
        >
          <CardSketch side={side} />
          <span className="flex h-10 w-10 items-center justify-center rounded-full bg-primary text-lg text-text-inverse shadow-card">
            <PlusOutlined aria-hidden />
          </span>
          <span className="text-sm font-semibold text-text">{t("identity.flow.pick", { fallback: "Bấm để chọn ảnh hoặc kéo thả vào đây" })}</span>
          <span className="text-xs text-text-muted">{hint}</span>
        </button>
      )}
    </div>
  )
}
