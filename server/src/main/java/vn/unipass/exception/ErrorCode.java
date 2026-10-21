package vn.unipass.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

@Getter
public enum ErrorCode {
    SUCCESS(HttpStatus.OK, "Thành công"),
    UNCATEGORIZED_EXCEPTION(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi hệ thống không xác định"),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "Chưa xác thực hoặc token không hợp lệ"),
    UNAUTHORIZED(HttpStatus.FORBIDDEN, "Không có quyền thực hiện thao tác"),
    INVALID_KEY(HttpStatus.BAD_REQUEST, "Khóa định danh hoặc tham số dữ liệu không hợp lệ"),

    // --- AUTH & USER ---
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"),
    USER_ALREADY_EXISTS(HttpStatus.CONFLICT, "Tài khoản hoặc tên đăng nhập đã tồn tại"),
    LOGIN_FAILED(HttpStatus.BAD_REQUEST, "Tài khoản hoặc mật khẩu không chính xác"),
    ACCOUNT_LOCKED(HttpStatus.FORBIDDEN, "Tài khoản hiện đang bị khóa"),

    // --- FARE & WALLET ---
    WALLET_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy ví của hành khách"),
    INSUFFICIENT_BALANCE(HttpStatus.UNPROCESSABLE_ENTITY, "Số dư ví không đủ để giữ tiền/thanh toán cước"),
    INVALID_MONEY_AMOUNT(HttpStatus.BAD_REQUEST, "Số tiền không hợp lệ (phải là số nguyên VND)"),
    IDEMPOTENCY_CONFLICT(HttpStatus.CONFLICT, "Giao dịch đang được xử lý hoặc bị trùng lặp idempotency key"),

    // --- TRANSIT & TAP ---
    ROUTE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy tuyến giao thông"),
    STOP_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy điểm dừng / ga giao thông"),
    ACTIVE_CARD_ALREADY_EXISTS(HttpStatus.CONFLICT, "Tài khoản đã có một thẻ APP_QR hoặc NFC_CARD đang ACTIVE"),
    CARD_NOT_ACTIVE(HttpStatus.BAD_REQUEST, "Thẻ không trong trạng thái hoạt động"),
    TAP_ALREADY_IN(HttpStatus.BAD_REQUEST, "Hành khách đang có chuyến đi chưa tap-out"),
    TAP_OUT_WITHOUT_IN(HttpStatus.BAD_REQUEST, "Không tìm thấy lượt tap-in tương ứng để tap-out"),

    // --- CLEARING & SETTLEMENT ---
    SETTLEMENT_RUN_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy đợt quyết toán"),
    MAKER_CANNOT_APPROVE(HttpStatus.UNPROCESSABLE_ENTITY, "Người tạo đợt quyết toán không được tự phê duyệt"),
    INVALID_APPROVAL_LEVEL(HttpStatus.BAD_REQUEST, "Cấp độ duyệt không hợp lệ"),
    SETTLEMENT_ALREADY_APPROVED(HttpStatus.CONFLICT, "Đợt quyết toán đã được phê duyệt");

    private final int code;
    private final String message;
    private final HttpStatusCode statusCode;

    ErrorCode(HttpStatus httpStatus, String message) {
        this.code = httpStatus.value();
        this.message = message;
        this.statusCode = httpStatus;
    }
}
