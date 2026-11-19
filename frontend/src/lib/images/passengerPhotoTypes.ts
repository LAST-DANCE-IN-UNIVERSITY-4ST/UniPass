/**
 * Passenger identity and concession proof photos. Matches server {@code PassengerPhotoFormats} and Cloudinary image upload
 * (https://cloudinary.com/documentation/image_format_support).
 */

export const PASSENGER_PHOTO_MIME_TYPES = [
  "image/jpeg",
  "image/jpg",
  "image/png",
  "image/gif",
  "image/webp",
  "image/avif",
  "image/heic",
  "image/heif",
  "image/bmp",
  "image/x-ms-bmp",
  "image/tiff",
  "image/x-icon",
  "image/vnd.microsoft.icon",
  "image/svg+xml",
  "image/jp2",
  "image/jxl",
  "image/vnd.adobe.photoshop",
  "image/x-photoshop",
  "image/flif",
  "image/x-adobe-dng",
  "image/dng",
] as const

const PASSENGER_PHOTO_EXTENSIONS = [
  ".jpg",
  ".jpeg",
  ".jpe",
  ".png",
  ".gif",
  ".webp",
  ".avif",
  ".heic",
  ".heif",
  ".bmp",
  ".tif",
  ".tiff",
  ".ico",
  ".svg",
  ".jp2",
  ".jxl",
  ".psd",
  ".flif",
  ".dng",
] as const

/** Value for HTML {@code accept} on file inputs (MIME types + extensions). */
export const PASSENGER_PHOTO_ACCEPT = [...PASSENGER_PHOTO_MIME_TYPES, ...PASSENGER_PHOTO_EXTENSIONS].join(",")

export function isPassengerPhotoMime(mime: string | undefined): boolean {
  if (!mime) return false
  const normalized = mime.toLowerCase() === "image/jpg" ? "image/jpeg" : mime.toLowerCase()
  return (PASSENGER_PHOTO_MIME_TYPES as readonly string[]).some(
    (allowed) => (allowed === "image/jpg" ? "image/jpeg" : allowed) === normalized,
  )
}