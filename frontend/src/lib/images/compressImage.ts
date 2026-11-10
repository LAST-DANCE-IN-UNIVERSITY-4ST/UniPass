/** Downscale and re-encode as JPEG so CCCD uploads stay under a few hundred KB. */

const MAX_EDGE = 1600
const JPEG_QUALITY = 0.82

export async function compressImageForUpload(file: File): Promise<File> {
  if (!file.type.startsWith("image/")) return file
  // Already small enough — keep original.
  if (file.size <= 400_000 && (file.type === "image/jpeg" || file.type === "image/jpg")) {
    return file
  }

  const bitmap = await createImageBitmap(file)
  try {
    const scale = Math.min(1, MAX_EDGE / Math.max(bitmap.width, bitmap.height))
    const width = Math.max(1, Math.round(bitmap.width * scale))
    const height = Math.max(1, Math.round(bitmap.height * scale))
    const canvas = document.createElement("canvas")
    canvas.width = width
    canvas.height = height
    const ctx = canvas.getContext("2d")
    if (!ctx) return file
    ctx.drawImage(bitmap, 0, 0, width, height)

    const blob = await new Promise<Blob | null>((resolve) => {
      canvas.toBlob((b) => resolve(b), "image/jpeg", JPEG_QUALITY)
    })
    if (!blob || blob.size >= file.size) return file

    const baseName = file.name.replace(/\.[^.]+$/, "") || "cccd"
    return new File([blob], `${baseName}.jpg`, { type: "image/jpeg", lastModified: Date.now() })
  } finally {
    bitmap.close()
  }
}
