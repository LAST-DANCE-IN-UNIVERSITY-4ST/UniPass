import type { UploadFile } from "antd/es/upload/interface"
import { compressImageForUpload } from "../../../lib/images/compressImage"

/** Types the citizen ID photos may have. */
export const CCCD_PHOTO_TYPES = ["image/jpeg", "image/png"] as const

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
