/**
 * Downscale and re-encode decodable raster photos as JPEG so uploads stay under a few hundred KB (UNI-86 Q6). Non-images, SVG, and
 * photos the browser cannot decode (for example some HEIC) are returned unchanged, never an error.
 */

import { isPassengerPhotoMime } from "./passengerPhotoTypes"

const MAX_EDGE = 1600
const JPEG_QUALITY = 0.82

export async function compressImageForUpload(file: File): Promise<File> {
  if (!isPassengerPhotoMime(file.type) || file.type === "image/svg+xml") return file
  // Already small enough JPEG — keep original.
  const mime = file.type.toLowerCase() === "image/jpg" ? "image/jpeg" : file.type.toLowerCase()
  if (file.size <= 400_000 && mime === "image/jpeg") {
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
