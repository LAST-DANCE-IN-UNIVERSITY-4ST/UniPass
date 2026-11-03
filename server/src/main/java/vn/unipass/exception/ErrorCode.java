package vn.unipass.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

@Getter
public enum ErrorCode {
    SUCCESS(HttpStatus.OK, "Thành công"),
    UNCATEGORIZED_EXCEPTION(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi hệ thống không xác định"),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập hoặc phiên đã hết hạn"),
    UNAUTHORIZED(HttpStatus.FORBIDDEN, "Không có quyền thực hiện thao tác"),
    INVALID_KEY(HttpStatus.BAD_REQUEST, "Khóa định danh hoặc tham số dữ liệu không hợp lệ"),

    // --- AUTH & USER ---
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"),
    USER_ALREADY_EXISTS(HttpStatus.CONFLICT, "Tài khoản hoặc tên đăng nhập đã tồn tại"),
    // One message for unknown email and wrong password (UNI-13 Q68).
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không chính xác"),
    ACCOUNT_LOCKED(HttpStatus.FORBIDDEN, "Tài khoản đang tạm khóa, vui lòng thử lại sau"),
    ACCOUNT_DISABLED(HttpStatus.FORBIDDEN, "Tài khoản đã bị vô hiệu hóa"),
    ACCOUNT_PENDING_VERIFICATION(HttpStatus.FORBIDDEN, "Tài khoản chưa xác minh email"),
    PASSWORD_CHANGE_REQUIRED(HttpStatus.FORBIDDEN, "Bạn cần đổi mật khẩu trước khi dùng chức năng khác"),
    OTP_INVALID(HttpStatus.BAD_REQUEST, "Mã OTP không đúng"),
    OTP_EXPIRED(HttpStatus.BAD_REQUEST, "Mã OTP đã hết hạn"),
    OTP_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "Không có mã OTP đang chờ, vui lòng yêu cầu mã mới"),
    OTP_RESEND_TOO_SOON(HttpStatus.BAD_REQUEST, "Vui lòng chờ trước khi yêu cầu mã OTP mới"),
    OTP_SEND_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "Đã vượt số lần gửi mã OTP, vui lòng thử lại sau"),
    PASSWORD_POLICY_VIOLATION(HttpStatus.BAD_REQUEST,
            "Mật khẩu phải có 8–64 ký tự, gồm chữ hoa, chữ thường, chữ số và ký tự đặc biệt"),
    PASSWORD_TOO_LONG(HttpStatus.BAD_REQUEST, "Mật khẩu quá dài"),
    EMAIL_ALREADY_REGISTERED(HttpStatus.CONFLICT, "Email đã được đăng ký"),
    CURRENT_PASSWORD_INCORRECT(HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không đúng"),
    NEW_PASSWORD_SAME_AS_CURRENT(HttpStatus.BAD_REQUEST, "Mật khẩu mới phải khác mật khẩu hiện tại"),
    NO_PENDING_REGISTRATION(HttpStatus.BAD_REQUEST, "Không có đăng ký nào đang chờ xác minh cho email này"),
    EMAIL_REQUIRED(HttpStatus.BAD_REQUEST, "Email là bắt buộc"),
    EMAIL_INVALID(HttpStatus.BAD_REQUEST, "Email không hợp lệ"),
    EMAIL_TOO_LONG(HttpStatus.BAD_REQUEST, "Email tối đa 150 ký tự"),
    PASSWORD_REQUIRED(HttpStatus.BAD_REQUEST, "Mật khẩu là bắt buộc"),
    OTP_CODE_REQUIRED(HttpStatus.BAD_REQUEST, "Mã OTP là bắt buộc"),
    OTP_CODE_FORMAT(HttpStatus.BAD_REQUEST, "Mã OTP gồm 6 chữ số"),
    FULL_NAME_REQUIRED(HttpStatus.BAD_REQUEST, "Họ tên là bắt buộc"),
    FULL_NAME_TOO_LONG(HttpStatus.BAD_REQUEST, "Họ tên tối đa 150 ký tự"),

    // --- FARE & WALLET ---
    WALLET_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy ví của hành khách"),
    INSUFFICIENT_BALANCE(HttpStatus.UNPROCESSABLE_ENTITY, "Số dư ví không đủ để giữ tiền/thanh toán cước"),
    WALLET_NOT_ACTIVE(HttpStatus.UNPROCESSABLE_ENTITY, "Ví không ở trạng thái hoạt động"),
    FARE_HOLD_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy khoản tạm giữ cước của chuyến đi"),
    FARE_EXCEEDS_HOLD(HttpStatus.UNPROCESSABLE_ENTITY, "Cước thực lớn hơn khoản đã tạm giữ"),
    LEDGER_ENTRY_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy dòng sổ cái"),
    LEDGER_ENTRY_ALREADY_REVERSED(HttpStatus.CONFLICT, "Dòng sổ cái này đã được đảo"),
    LEDGER_ENTRY_NOT_REVERSIBLE(HttpStatus.UNPROCESSABLE_ENTITY, "Không thể đảo dòng sổ cái loại đảo"),
    INVALID_MONEY_AMOUNT(HttpStatus.BAD_REQUEST, "Số tiền không hợp lệ (phải là số nguyên VND)"),
    IDEMPOTENCY_CONFLICT(HttpStatus.CONFLICT, "Giao dịch đang được xử lý hoặc bị trùng lặp idempotency key"),
    IDEMPOTENCY_KEY_INVALID(HttpStatus.BAD_REQUEST, "Khóa idempotency là bắt buộc và tối đa 70 ký tự"),
    TICKET_ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy đơn mua vé"),
    TICKET_ORDER_NOT_PAYABLE(HttpStatus.CONFLICT, "Đơn mua vé không còn ở trạng thái chờ thanh toán"),
    PAYMENT_METHOD_NOT_SUPPORTED(HttpStatus.BAD_REQUEST, "Cách thanh toán này chưa được hỗ trợ, chỉ thanh toán bằng ví"),
    TICKET_PRODUCT_NOT_SELLABLE(HttpStatus.UNPROCESSABLE_ENTITY, "Sản phẩm vé này chưa được bán trong đợt này"),
    FARE_RULE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy dòng giá còn hiệu lực"),
    FARE_RULE_CONFLICT(HttpStatus.CONFLICT, "Các dòng giá của cùng phương thức không khớp nhau"),
    FARE_ROUNDING_UNSUPPORTED(HttpStatus.UNPROCESSABLE_ENTITY, "Cách làm tròn của dòng giá chưa được hỗ trợ"),
    TICKET_PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm vé đang bán"),
    TICKET_PRICE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy giá vé còn hiệu lực"),
    PRIORITY_PRICE_NOT_ALLOWED(HttpStatus.UNPROCESSABLE_ENTITY, "Không được hưởng giá ưu tiên: sản phẩm không áp dụng hoặc chưa xác nhận đối tượng"),
    PASSENGER_TICKET_NOT_USABLE(HttpStatus.UNPROCESSABLE_ENTITY, "Không có vé thời gian dùng được để kích hoạt"),
    CONCURRENT_UPDATE_CONFLICT(HttpStatus.CONFLICT, "Vé đang được một lần quẹt khác xử lý, thử lại"),
    DELIVERY_ADDRESS_REQUIRED(HttpStatus.BAD_REQUEST, "Giao tận nơi phải có địa chỉ"),
    INVALID_PHOTO_FORMAT(HttpStatus.BAD_REQUEST, "Ảnh phải là JPEG hoặc PNG"),

    // --- TRANSIT & TAP ---
    ROUTE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy tuyến giao thông"),
    STOP_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy điểm dừng / ga giao thông"),
    ROUTE_VARIANT_STOP_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy điểm trên biến thể lộ trình"),
    ROUTE_OPERATOR_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy nhà vận hành của tuyến tại ngày hỏi"),
    INVALID_STOP_SEQUENCE(HttpStatus.UNPROCESSABLE_ENTITY, "Thứ tự điểm dừng không hợp lệ (điểm đến trước điểm đi)"),
    ACTIVE_CARD_ALREADY_EXISTS(HttpStatus.CONFLICT, "Tài khoản đã có một thẻ APP_QR hoặc NFC_CARD đang ACTIVE"),
    FARE_MEDIUM_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy thẻ"),
    FARE_MEDIUM_NOT_ACTIVE(HttpStatus.UNPROCESSABLE_ENTITY, "Thẻ đã bị khóa, báo mất, hết hạn hoặc chưa gắn tài khoản"),
    QR_CODE_INVALID(HttpStatus.BAD_REQUEST, "Mã QR không hợp lệ"),
    QR_CODE_EXPIRED(HttpStatus.UNPROCESSABLE_ENTITY, "Mã QR đã hết hạn, vui lòng làm mới mã"),
    FARE_MEDIUM_ALREADY_BOUND(HttpStatus.CONFLICT, "Thẻ này đã được đăng ký trong hệ thống"),
    BLOCK_REASON_REQUIRED(HttpStatus.BAD_REQUEST, "Lý do khóa thẻ là bắt buộc"),
    CARD_NOT_ACTIVE(HttpStatus.BAD_REQUEST, "Thẻ không trong trạng thái hoạt động"),
    TAP_ALREADY_IN(HttpStatus.BAD_REQUEST, "Hành khách đang có chuyến đi chưa tap-out"),
    TAP_OUT_WITHOUT_IN(HttpStatus.BAD_REQUEST, "Không tìm thấy lượt tap-in tương ứng để tap-out"),
    DATE_OF_BIRTH_LOCKED(HttpStatus.CONFLICT, "Ngày sinh đã khóa; sửa qua quầy hoặc eKYC sau khi xác minh"),
    DATE_OF_BIRTH_INVALID(HttpStatus.BAD_REQUEST, "Ngày sinh không hợp lệ"),

    // --- CLEARING & SETTLEMENT ---
    SETTLEMENT_RUN_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy đợt quyết toán"),
    MAKER_CANNOT_APPROVE(HttpStatus.UNPROCESSABLE_ENTITY, "Người tạo đợt quyết toán không được tự phê duyệt"),
    INVALID_APPROVAL_LEVEL(HttpStatus.BAD_REQUEST, "Cấp độ duyệt không hợp lệ"),
    SETTLEMENT_ALREADY_APPROVED(HttpStatus.CONFLICT, "Đợt quyết toán đã được phê duyệt"),

    // --- AI ---
    RECOMMENDATION_MODEL_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy model gợi ý vé đang ACTIVE trong tblAiModelRegistry");

    private final int code;
    private final String message;
    private final HttpStatusCode statusCode;

    ErrorCode(HttpStatus httpStatus, String message) {
        this.code = httpStatus.value();
        this.message = message;
        this.statusCode = httpStatus;
    }
}
