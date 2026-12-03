import type { UploadFile } from "antd/es/upload/interface"
import { compressImageForUpload } from "../../../lib/images/compressImage"

/** Types the citizen ID photos may have (browser MIME + empty type with extension). */
export const CCCD_PHOTO_TYPES = ["image/jpeg", "image/jpg", "image/png"] as const

const CCCD_EXT_RE = /\.(jpe?g|png)$/i

export function isCccdPhotoFile(file: File): boolean {
  const type = file.type.toLowerCase()
  if ((CCCD_PHOTO_TYPES as readonly string[]).includes(type)) return true
  if (!type) return CCCD_EXT_RE.test(file.name)
  return false
}

/** Shrinks a chosen photo under the upload limit and gives it a blob preview URL, as the one-item list the form keeps. */
export async function previewFromFile(file: File): Promise<UploadFile[]> {
  const compressed = await compressImageForUpload(file)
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
