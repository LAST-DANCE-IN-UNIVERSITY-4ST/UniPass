import { readFileSync } from "node:fs"
import { resolve } from "node:path"
import { describe, expect, it } from "vitest"
import { SERVER_ERROR_MESSAGES, authErrorMessage } from "../../../src/features/auth/lib/authErrorMessage"
import { ApiError } from "../../../src/lib/api/apiClient"
import { translate } from "../../../src/lib/i18n/i18nContext"

const english = (key: string, options?: { fallback?: string }) => translate("en", key, options)

// U11 oracle: the backend enum itself, `NAME(HttpStatus.X, "message")`. Vitest runs from frontend/.
const ERROR_CODE_JAVA = resolve(process.cwd(), "../server/src/main/java/vn/unipass/exception/ErrorCode.java")
const JAVA_MESSAGES = new Map(
  Array.from(readFileSync(ERROR_CODE_JAVA, "utf8").matchAll(/(\w+)\(HttpStatus\.\w+,\s*"([^"]+)"\)/g), (match) => [
    match[1],
    match[2],
  ]),
)

describe("authErrorMessage", () => {
  it("U8 a known server message is shown in the UI language", () => {
    // Q23; ErrorCode.ACCOUNT_LOCKED; en.json auth.errors.server.ACCOUNT_LOCKED
    const error = new ApiError(403, "Tài khoản đang tạm khóa, vui lòng thử lại sau")

    expect(authErrorMessage(error, english)).toBe("The account is temporarily locked, please try again later")
  })

  it("U8 an unknown server message is shown as the server wrote it", () => {
    // Q23: unknown text is kept
    expect(authErrorMessage(new ApiError(400, "Câu lạ từ máy chủ"), english)).toBe("Câu lạ từ máy chủ")
  })

  it("U8 an error that is not from the API shows the generic text of the chosen language", () => {
    // en.json auth.errors.generic
    expect(authErrorMessage(new Error("boom"), english)).toBe("Something went wrong. Please try again.")
  })

  it.each(Object.entries(SERVER_ERROR_MESSAGES))("U11 %s matches ErrorCode.java", (code, text) => {
    // Q23: the table must follow the backend text, otherwise the message falls back to Vietnamese
    expect(JAVA_MESSAGES.get(code)).toBe(text)
  })
})
