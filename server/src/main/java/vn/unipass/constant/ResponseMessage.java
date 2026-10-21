package vn.unipass.constant;

import lombok.Getter;

/**
 * Enum quản lý tập trung toàn bộ thông điệp phản hồi (Response Messages) của hệ thống UniPass.
 * Đảm bảo tính nhất quán, dễ bảo trì và hỗ trợ đa ngôn ngữ/chuẩn hóa mã phản hồi API.
 */
@Getter
public enum ResponseMessage {

    // --- CHUNG ---
    SUCCESS("Thành công"),
    FAILED("Thất bại"),

    // --- AUTH & NGƯỜI DÙNG ---
    LOGIN_SUCCESS("Đăng nhập thành công"),
    REGISTER_SUCCESS("Đăng ký tài khoản thành công"),
    INTROSPECT_SUCCESS("Xác thực token thành công"),
    LOGOUT_SUCCESS("Đăng xuất thành công"),
    REFRESH_TOKEN_SUCCESS("Làm mới token thành công"),
    GET_PROFILE_SUCCESS("Lấy thông tin tài khoản thành công"),
    UPDATE_PROFILE_SUCCESS("Cập nhật thông tin tài khoản thành công"),

    // --- TÍNH CƯỚC & CHUYẾN ĐI (FARE & TRANSIT) ---
    FARE_QUOTE_SUCCESS("Tính cước chuyến đi thành công"),
    FARE_HOLD_SUCCESS("Giữ cước tạm thời thành công"),
    FARE_RELEASE_SUCCESS("Quyết toán cước và giải phóng số tiền giữ thành công"),
    TAP_IN_SUCCESS("Quẹt thẻ vào ga / lên xe thành công"),
    TAP_OUT_SUCCESS("Quẹt thẻ ra ga / xuống xe thành công"),

    // --- VÍ ĐIỆN TỬ & THẺ (WALLET & CARDS) ---
    GET_WALLET_SUCCESS("Lấy thông tin ví điện tử thành công"),
    TOPUP_WALLET_SUCCESS("Nạp tiền vào ví điện tử thành công"),
    DEBIT_WALLET_SUCCESS("Trừ tiền ví điện tử thành công"),
    CARD_ISSUANCE_SUCCESS("Phát hành thẻ thành công"),

    // --- QUYẾT TOÁN & PHÂN BỔ DOANH THU (CLEARING & SETTLEMENT) ---
    SETTLEMENT_CREATED_SUCCESS("Tạo đợt quyết toán thành công"),
    SETTLEMENT_APPROVED_SUCCESS("Phê duyệt đợt quyết toán thành công"),
    SETTLEMENT_DETAIL_SUCCESS("Lấy chi tiết đợt quyết toán thành công");

    private final String message;

    ResponseMessage(String message) {
        this.message = message;
    }
}
