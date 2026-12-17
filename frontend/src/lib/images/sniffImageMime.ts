/** Image signature sniffing for gallery downloads (Messenger/Zalo often use a generic MIME with real JPEG/PNG bytes). */
export type SniffedImageMime = "image/jpeg" | "image/png" | "image/webp"

export async function sniffImageMime(file: File): Promise<SniffedImageMime | null> {
  const buf = new Uint8Array(await file.slice(0, 16).arrayBuffer())
  if (buf.length >= 3 && buf[0] === 0xff && buf[1] === 0xd8 && buf[2] === 0xff) {
    return "image/jpeg"
  }
  if (buf.length >= 8 && buf[0] === 0x89 && buf[1] === 0x50 && buf[2] === 0x4e && buf[3] === 0x47) {
    return "image/png"
  }
  if (buf.length >= 12 && buf[0] === 0x52 && buf[1] === 0x49 && buf[2] === 0x46 && buf[3] === 0x46) {
    const tag = String.fromCharCode(buf[8] ?? 0, buf[9] ?? 0, buf[10] ?? 0, buf[11] ?? 0)
    if (tag === "WEBP") return "image/webp"
  }
  return null
}

export function mimeFromExtension(name: string): SniffedImageMime | null {
  const lower = name.toLowerCase()
  if (/\.jpe?g$/i.test(lower)) return "image/jpeg"
  if (/\.png$/i.test(lower)) return "image/png"
  if (/\.webp$/i.test(lower)) return "image/webp"
  return null
}

/** MIME types Spring Boot accepts on identity and entitlement photo uploads. */
export function normalizeUploadImageMime(file: File, sniffed?: SniffedImageMime | null): File {
  const type = file.type.toLowerCase()
  if (type === "image/jpg") {
    return new File([file], file.name, { type: "image/jpeg", lastModified: file.lastModified })
  }
  if (type === "image/jpeg" || type === "image/png" || type === "image/webp") {
    return file
  }
  const resolved = sniffed ?? mimeFromExtension(file.name)
  if (!resolved) return file
  const base = file.name.replace(/\.[^.]+$/, "") || "image"
  const ext = resolved === "image/jpeg" ? ".jpg" : resolved === "image/png" ? ".png" : ".webp"
  const name = /\.(jpe?g|png|webp)$/i.test(file.name) ? file.name : `${base}${ext}`
  return new File([file], name, { type: resolved, lastModified: file.lastModified })
}