import { ApiError } from "../../../lib/api/apiClient"
import type { Translate } from "../../../lib/i18n/i18nContext"

/**
 * UI text for a failed network-catalog call: server message when present, else network/generic i18n (UNI-50 Q4 a).
 */
export function networkErrorMessage(error: unknown, t: Translate): string {
  if (error instanceof ApiError && error.message) return error.message
  if (error instanceof ApiError && error.status === 0) {
    return t("network.errors.network", {
      fallback: "Không kết nối được máy chủ. Vui lòng thử lại sau.",
    })
  }
  return t("network.errors.generic", { fallback: "Có lỗi xảy ra. Vui lòng thử lại." })
}
