import { compressImageForUpload } from "./compressImage"
import { normalizeUploadImageMime, sniffImageMime } from "./sniffImageMime"

/**
 * Sniff bytes, fix chat-download MIME (octet-stream + .webp), re-encode, then set multipart type the server expects.
 * Use on every photo upload path, not only the CCCD picker preview.
 */
export async function preparePhotoForUpload(file: File): Promise<File> {
  const sniffed = await sniffImageMime(file)
  let work = normalizeUploadImageMime(file, sniffed)
  if (/\.webp$/i.test(work.name) && sniffed != null && sniffed !== "image/webp") {
    work = normalizeUploadImageMime(work, sniffed)
  }
  const compressed = await compressImageForUpload(work)
  const outSniff = await sniffImageMime(compressed)
  return normalizeUploadImageMime(compressed, outSniff ?? sniffed)
}