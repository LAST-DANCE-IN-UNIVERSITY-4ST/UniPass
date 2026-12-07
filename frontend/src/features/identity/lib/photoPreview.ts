import type { UploadFile } from "antd/es/upload/interface"
import { preparePhotoForUpload } from "../../../lib/images/preparePhotoForUpload"
import { sniffImageMime } from "../../../lib/images/sniffImageMime"
import { PHOTO_MAX_BYTES } from "../../../lib/policy/privacyPolicy"

/** Types the citizen ID photos may have (browser MIME + empty type with extension). */
export const CCCD_PHOTO_TYPES = ["image/jpeg", "image/jpg", "image/png", "image/webp", "image/x-webp", "image/pjpeg"] as const

const CCCD_EXT_RE = /\.(jpe?g|png|webp)$/i

/** Android/iOS downloads from chat apps often ship as application/octet-stream with a .jpg name. */
const GENERIC_DOWNLOAD_MIME = new Set(["application/octet-stream", "binary/octet-stream", "application/download"])

export function isCccdPhotoFile(file: File): boolean {
  const name = file.name.toLowerCase()
  if (name.endsWith(".pdf") || name.endsWith(".heic") || name.endsWith(".heif")) return false
  const type = file.type.toLowerCase()
  if ((CCCD_PHOTO_TYPES as readonly string[]).includes(type)) return true
  if (type === "image/heic" || type === "image/heif") return false
  if (CCCD_EXT_RE.test(file.name)) return true
  if ((!type || GENERIC_DOWNLOAD_MIME.has(type)) && CCCD_EXT_RE.test(file.name)) return true
  return false
}

/** True when the file looks like a photo by name, MIME, or JPEG/PNG/WebP magic bytes. */
export async function isAcceptableCccdPhoto(file: File): Promise<boolean> {
  if (isCccdPhotoFile(file)) return true
  return (await sniffImageMime(file)) != null
}

/** True when a photo is within the 5 MB limit (WEBP is not shrunk in the browser, so its size is checked here). */
export function isPhotoWithinLimit(file: File): boolean {
  return file.size <= PHOTO_MAX_BYTES
}

/** Shrinks a chosen photo under the upload limit and gives it a blob preview URL, as the one-item list the form keeps. */
export async function previewFromFile(file: File): Promise<UploadFile[]> {
  const compressed = await preparePhotoForUpload(file)
  const url = URL.createObjectURL(compressed)
  return [
    {
      uid: `${compressed.name}-${compressed.lastModified}`,
      name: compressed.name,
      type: compressed.type,
      size: compressed.size,
      originFileObj: compressed as UploadFile["originFileObj"],
      preview: url,
      thumbUrl: url,
    },
  ]
}

/** Releases the blob URLs of a list that is replaced or dropped. */
export function revokePreviews(files: UploadFile[]): void {
  for (const file of files) {
    const url = typeof file.preview === "string" ? file.preview : file.thumbUrl
    if (typeof url === "string" && url.startsWith("blob:")) {
      URL.revokeObjectURL(url)
    }
  }
}
