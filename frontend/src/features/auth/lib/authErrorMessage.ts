import { ApiError } from "../../../lib/api/apiClient"
import type { Translate } from "../../../lib/i18n/i18nContext"

/**
 * The Vietnamese `message` of each server error the auth screens can receive, copied from `ErrorCode.java`
 * (shared and AUTH groups). The server sends no error key, so the text is the key (UNI-14 Q23).
 */
export const SERVER_ERROR_MESSAGES = {
  UNCATEGORIZED_EXCEPTION: "Lỗi hệ thống không xác định",
  UNAUTHENTICATED: "Chưa đăng nhập hoặc phiên đã hết hạn",
  UNAUTHORIZED: "Không có quyền thực hiện thao tác",
  INVALID_KEY: "Khóa định danh hoặc tham số dữ liệu không hợp lệ",
  USER_NOT_FOUND: "Không tìm thấy người dùng",
  LOGIN_FAILED: "Email hoặc mật khẩu không chính xác",
  ACCOUNT_LOCKED: "Tài khoản đang tạm khóa, vui lòng thử lại sau",
  ACCOUNT_DISABLED: "Tài khoản đã bị vô hiệu hóa",
  ACCOUNT_PENDING_VERIFICATION: "Tài khoản chưa xác minh email",
  PASSWORD_CHANGE_REQUIRED: "Bạn cần đổi mật khẩu trước khi dùng chức năng khác",
  OTP_INVALID: "Mã OTP không đúng",
  OTP_EXPIRED: "Mã OTP đã hết hạn",
  OTP_NOT_AVAILABLE: "Không có mã OTP đang chờ, vui lòng yêu cầu mã mới",
  OTP_RESEND_TOO_SOON: "Vui lòng chờ trước khi yêu cầu mã OTP mới",
  OTP_SEND_LIMIT_EXCEEDED: "Đã vượt số lần gửi mã OTP, vui lòng thử lại sau",
  PASSWORD_POLICY_VIOLATION: "Mật khẩu phải có 8–64 ký tự, gồm chữ hoa, chữ thường, chữ số và ký tự đặc biệt",
  PASSWORD_TOO_LONG: "Mật khẩu quá dài",
  EMAIL_ALREADY_REGISTERED: "Email đã được đăng ký",
  CURRENT_PASSWORD_INCORRECT: "Mật khẩu hiện tại không đúng",
  NEW_PASSWORD_SAME_AS_CURRENT: "Mật khẩu mới phải khác mật khẩu hiện tại",
  NO_PENDING_REGISTRATION: "Không có đăng ký nào đang chờ xác minh cho email này",
  EMAIL_REQUIRED: "Email là bắt buộc",
  EMAIL_INVALID: "Email không hợp lệ",
  EMAIL_TOO_LONG: "Email tối đa 150 ký tự",
  PASSWORD_REQUIRED: "Mật khẩu là bắt buộc",
  OTP_CODE_REQUIRED: "Mã OTP là bắt buộc",
  OTP_CODE_FORMAT: "Mã OTP gồm 6 chữ số",
  FULL_NAME_REQUIRED: "Họ tên là bắt buộc",
  FULL_NAME_TOO_LONG: "Họ tên tối đa 150 ký tự",
} as const

export type ServerErrorCode = keyof typeof SERVER_ERROR_MESSAGES

const CODE_BY_MESSAGE = new Map<string, ServerErrorCode>(
  Object.entries(SERVER_ERROR_MESSAGES).map(([code, text]) => [text, code as ServerErrorCode]),
)

/** The `ErrorCode` name behind a failed call, when its message is one of the known texts (UNI-14 Q23, Q24). */
export function serverErrorCode(error: unknown): ServerErrorCode | undefined {
  return error instanceof ApiError ? CODE_BY_MESSAGE.get(error.message) : undefined
}

/**
 * The text for a failed auth call in the UI language: a known server message is translated, an unknown one is
 * shown as the server wrote it, a network or unreadable answer gets its own text (UNI-14 SPECS §1.1 mục 2, Q23).
 */
export function authErrorMessage(error: unknown, t: Translate): string {
  const code = serverErrorCode(error)
  if (code) return t(`auth.errors.server.${code}`, { fallback: SERVER_ERROR_MESSAGES[code] })
  if (error instanceof ApiError && error.message) return error.message
  if (error instanceof ApiError && error.status === 0) {
    return t("auth.errors.network", { fallback: "Không kết nối được máy chủ. Vui lòng thử lại sau." })
  }
  return t("auth.errors.generic", { fallback: "Có lỗi xảy ra. Vui lòng thử lại." })
}
