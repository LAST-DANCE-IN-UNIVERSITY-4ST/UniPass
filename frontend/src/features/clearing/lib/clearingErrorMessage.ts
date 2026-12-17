/**
 * Extracts human-readable error messages from clearing API calls (UNI-69 B5, docs/specs/kien/man-hinh-ky-duyet-sao-ke.md dòng 16).
 */

export function extractErrorMessage(error: unknown, fallbackMessage = "Đã xảy ra lỗi. Vui lòng thử lại."): string {
  if (!error) return fallbackMessage

  if (typeof error === "string") return error

  if (typeof error === "object") {
    const err = error as Record<string, unknown>
    if (typeof err.message === "string" && err.message.trim().length > 0) {
      return err.message
    }
    if (err.data && typeof (err.data as Record<string, unknown>).message === "string") {
      return (err.data as Record<string, unknown>).message as string
    }
  }

  return fallbackMessage
}

