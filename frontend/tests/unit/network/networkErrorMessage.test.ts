import { describe, expect, it } from "vitest"
import { ApiError } from "../../../src/lib/api/apiClient"
import { networkErrorMessage } from "../../../src/features/network/lib/networkErrorMessage"
import type { Translate } from "../../../src/lib/i18n/i18nContext"

const t: Translate = (key, opts) => (opts?.fallback as string) ?? key

describe("networkErrorMessage", () => {
  it("U5 status 0 uses network i18n fallback", () => {
    // Given — UNI-50 Q4 a
    const error = new ApiError(0, "")

    // When / Then
    expect(networkErrorMessage(error, t)).toBe("Không kết nối được máy chủ. Vui lòng thử lại sau.")
  })

  it("U6 server message is shown as written", () => {
    // Given — UNI-50 Q4 a
    const error = new ApiError(404, "Không tìm thấy tuyến")

    // When / Then
    expect(networkErrorMessage(error, t)).toBe("Không tìm thấy tuyến")
  })
})
