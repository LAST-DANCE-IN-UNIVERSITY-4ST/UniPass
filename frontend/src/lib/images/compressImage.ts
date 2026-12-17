/**
 * Downscale and re-encode a JPEG or PNG as JPEG so every photo upload stays under a few hundred KB (UNI-86 Q6). Other files
 * (PDF, DOCX, XLSX, CSV) and photos the browser cannot decode (for example HEIC) are returned unchanged, never an error.
 */

import { mimeFromExtension } from "./sniffImageMime"

const MAX_EDGE = 1600
const JPEG_QUALITY = 0.82

function shouldRasterEncode(file: File): boolean {
  const type = file.type.toLowerCase()
  if (type === "application/pdf") return false
  if (type === "image/jpeg" || type === "image/jpg" || type === "image/png" || type === "image/pjpeg" || type === "image/webp" || type === "image/x-webp") {
    return true
  }
  const fromName = mimeFromExtension(file.name)
  if (fromName) return true
  if (
    !type ||
    type === "application/octet-stream" ||
    type === "binary/octet-stream" ||
    type === "application/download"
  ) {
    return fromName != null
  }
  return /\.(jpe?g|png|webp)$/i.test(file.name)
}

export async function compressImageForUpload(file: File): Promise<File> {
  if (!shouldRasterEncode(file)) return file
  const type = file.type.toLowerCase()
  // Already small enough — keep original.
  if (file.size <= 400_000 && (type === "image/jpeg" || type === "image/jpg" || type === "image/pjpeg")) {
    return file
  }

  let bitmap: ImageBitmap
  try {
    bitmap = await createImageBitmap(file)
  } catch {
    return file
  }
  try {
    const scale = Math.min(1, MAX_EDGE / Math.max(bitmap.width, bitmap.height))
    const width = Math.max(1, Math.round(bitmap.width * scale))
    const height = Math.max(1, Math.round(bitmap.height * scale))
    const canvas = document.createElement("canvas")
    canvas.width = width
    canvas.height = height
    const ctx = canvas.getContext("2d")
    if (!ctx) return file
    // A PNG with a transparent background would turn black as a JPEG, so the page is painted white first (review F11).
    ctx.fillStyle = "white"
    ctx.fillRect(0, 0, width, height)
    ctx.drawImage(bitmap, 0, 0, width, height)

    const blob = await new Promise<Blob | null>((resolve) => {
      canvas.toBlob((b) => resolve(b), "image/jpeg", JPEG_QUALITY)
    })
    if (!blob || blob.size >= file.size) return file

    const baseName = file.name.replace(/\.[^.]+$/, "") || "image"
    return new File([blob], `${baseName}.jpg`, { type: "image/jpeg", lastModified: Date.now() })
  } finally {
    bitmap.close()
  }
}
