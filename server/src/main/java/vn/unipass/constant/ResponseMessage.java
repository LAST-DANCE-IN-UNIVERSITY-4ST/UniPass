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
    LOGOUT_SUCCESS("Đăng xuất thành công"),
    GET_PROFILE_SUCCESS("Lấy thông tin tài khoản thành công"),
    LOGIN_OTP_SENT("Đã gửi mã OTP đăng nhập tới email"),
    OTP_RESENT_IF_PENDING("Nếu có yêu cầu đăng nhập đang chờ, mã OTP mới đã được gửi"),
    CSRF_TOKEN_ISSUED("Đã cấp token CSRF"),
    PASSWORD_CHANGED("Đổi mật khẩu thành công"),
    REGISTER_OTP_SENT("Đã gửi mã OTP xác minh tới email"),
    REGISTER_VERIFIED("Xác minh email thành công"),
    RESET_OTP_SENT_IF_EXISTS("Nếu email đã đăng ký, mã OTP đặt lại mật khẩu đã được gửi"),
    RESET_OTP_VALID("Mã OTP hợp lệ"),
    PASSWORD_RESET_SUCCESS("Đặt lại mật khẩu thành công"),
    FACE_PHOTOS_SAVED("Đã lưu ảnh khuôn mặt"),
    UPDATE_PROFILE_SUCCESS("Cập nhật thông tin tài khoản thành công"),

    // --- TÍNH CƯỚC & CHUYẾN ĐI (FARE & TRANSIT) ---
    FARE_QUOTE_SUCCESS("Tính cước chuyến đi thành công"),
    LIST_ROUTES_SUCCESS("Lấy danh sách tuyến thành công"),
    LIST_STOPS_SUCCESS("Lấy danh sách điểm dừng thành công"),
    ROUTE_STOP_SEQUENCE_SUCCESS("Lấy sơ đồ trạm dừng trên tuyến thành công"),
    LIST_AFC_DEVICES_SUCCESS("Lấy danh sách thiết bị AFC thành công"),
    FARE_HOLD_SUCCESS("Giữ cước tạm thời thành công"),
    FARE_RELEASE_SUCCESS("Quyết toán cước và giải phóng số tiền giữ thành công"),
    TAP_IN_SUCCESS("Quẹt thẻ vào ga / lên xe thành công"),
    TAP_OUT_SUCCESS("Quẹt thẻ ra ga / xuống xe thành công"),
    VEHICLE_SHIFT_STARTED("Mở ca cho xe thành công"),
    VEHICLE_SHIFT_ENDED("Đóng ca của xe thành công"),
    VEHICLE_SHIFT_LOADED("Lấy ca đang chạy của xe thành công"),
    LIST_FRAUD_ALERTS_SUCCESS("Lấy danh sách cảnh báo gian lận thành công"),
    FRAUD_ALERT_DETAIL_SUCCESS("Lấy chi tiết cảnh báo gian lận thành công"),
    FRAUD_ALERT_REVIEWED("Cập nhật kết quả xem xét cảnh báo thành công"),
    FRAUD_ALERTS_DISMISSED("Đã bỏ qua các cảnh báo được chọn"),
    AI_GUARD_SCORING_RUN_SUCCESS("Chấm điểm rủi ro thành công"),
    AI_GUARD_SIMULATION_SUCCESS("Tạo dữ liệu mô phỏng cho AI Guard thành công"),
    AI_GUARD_SAMPLE_LIST_SUCCESS("Lấy danh sách mẫu ngẫu nhiên cần gắn nhãn thành công"),
    AI_GUARD_SAMPLE_LABELED("Gắn nhãn mẫu ngẫu nhiên thành công"),
    AI_GUARD_MODEL_LIST_SUCCESS("Lấy danh sách phiên bản AI Guard thành công"),
    AI_GUARD_MODEL_DETAIL_SUCCESS("Lấy chi tiết phiên bản AI Guard thành công"),
    AI_GUARD_MODEL_TRAINED("Huấn luyện phiên bản AI Guard mới thành công, đang chạy thử song song (SHADOW)"),
    AI_GUARD_MODEL_RETRAINED("Huấn luyện lại phiên bản AI Guard thành công, đang chạy thử song song (SHADOW)"),
    AI_GUARD_MODEL_PROMOTED("Thăng cấp phiên bản AI Guard thành công"),
    AI_GUARD_MODEL_ROLLED_BACK("Quay lui phiên bản AI Guard thành công"),
    STAFF_TAP_DASHBOARD_SUCCESS("Lấy thống kê quẹt thẻ / chuyến đi thành công"),
    STAFF_ANALYTICS_OVERVIEW_SUCCESS("Lấy tổng quan thống kê quẹt thẻ thành công"),
    STAFF_JOURNEYS_SUCCESS("Lấy danh sách chuyến đi thành công"),
    STAFF_JOURNEY_DETAIL_SUCCESS("Lấy chi tiết chuyến đi thành công"),
    STAFF_TAP_EVENTS_SUCCESS("Lấy danh sách giao dịch quẹt thành công"),
    STAFF_EXCEPTIONS_SUCCESS("Lấy danh sách mục cần kiểm tra thành công"),
    STAFF_ROUTES_SUCCESS("Lấy thống kê tuyến thành công"),
    STAFF_STOPS_SUCCESS("Lấy thống kê ga thành công"),
    STAFF_STOP_TAP_TREND_SUCCESS("Lấy biểu đồ quẹt tại ga thành công"),

    // --- VÍ ĐIỆN TỬ & THẺ (WALLET & CARDS) ---
    GET_WALLET_SUCCESS("Lấy thông tin ví điện tử thành công"),
    TOPUP_WALLET_SUCCESS("Nạp tiền vào ví điện tử thành công"),
    CREATE_TOPUP_REQUEST_SUCCESS("Tạo yêu cầu nạp tiền thành công, chuyển sang cổng thanh toán"),
    GET_TOPUP_REQUEST_SUCCESS("Lấy trạng thái yêu cầu nạp tiền thành công"),
    LIST_PENDING_TOPUPS_SUCCESS("Lấy danh sách đơn nạp tiền đang chờ thanh toán thành công"),
    CONFIRM_TOPUP_RETURN_SUCCESS("Đã ghi nhận kết quả thanh toán từ cổng"),
    GET_WALLET_LEDGER_SUCCESS("Lấy sao kê ví điện tử thành công"),
    GET_SPENDING_SUMMARY_SUCCESS("Lấy thống kê chi tiêu thành công"),
    DEBIT_WALLET_SUCCESS("Trừ tiền ví điện tử thành công"),
    CARD_ISSUANCE_SUCCESS("Phát hành thẻ thành công"),
    LIST_FARE_MEDIA_SUCCESS("Lấy danh sách thẻ của tôi thành công"),
    ACTIVATE_APP_QR_SUCCESS("Kích hoạt thẻ ảo thành công"),
    BLOCK_FARE_MEDIUM_SUCCESS("Khóa thẻ thành công"),
    ISSUE_QR_SUCCESS("Cấp mã QR thành công"),
    GET_TRANSIT_ACCOUNT_SUCCESS("Lấy tài khoản giao thông của tôi thành công"),

    // --- ĐƠN VÉ (TICKET ORDERS) ---
    LIST_TICKET_SHELF_SUCCESS("Lấy bảng giá vé thành công"),
    CREATE_TICKET_ORDER_SUCCESS("Tạo đơn mua vé thành công"),
    PAY_TICKET_ORDER_SUCCESS("Thanh toán đơn mua vé và phát hành vé thành công"),
    SUBMIT_PHYSICAL_CARD_REQUEST_SUCCESS("Nộp hồ sơ xin thẻ cứng thành công"),
    GET_TICKET_RECOMMENDATION_SUCCESS("Lấy gợi ý vé của tôi thành công"),
    REFRESH_TICKET_RECOMMENDATION_SUCCESS("Tính gợi ý vé của tôi thành công"),
    LIST_PASSENGER_TICKETS_SUCCESS("Lấy danh sách vé đã mua của tôi thành công"),
    TICKET_CANCELLED_SUCCESS("Hủy vé và hoàn tiền thành công"),
    REFUND_RECEIPT_SUCCESS("Lấy hóa đơn hoàn tiền thành công"),
    WALLET_PIN_SET_SUCCESS("Thiết lập mã PIN ví thành công"),
    GET_WALLET_PIN_STATUS_SUCCESS("Lấy trạng thái mã PIN ví thành công"),
    LIST_RIDE_HISTORY_SUCCESS("Lấy lịch sử chuyến đi thành công"),

    // --- QUYẾT TOÁN & PHÂN BỔ DOANH THU (CLEARING & SETTLEMENT) ---
    SETTLEMENT_CREATED_SUCCESS("Tạo đợt quyết toán thành công"),
    SETTLEMENT_ALLOCATION_JOB_SUCCESS("Chạy job phân bổ doanh thu thành công"),
    SETTLEMENT_APPROVED_SUCCESS("Phê duyệt đợt quyết toán thành công"),
    SETTLEMENT_DETAIL_SUCCESS("Lấy chi tiết đợt quyết toán thành công"),
    SETTLEMENT_CALCULATED_SUCCESS("Tính kỳ quyết toán thành công"),
    SETTLEMENT_RECALCULATED_SUCCESS("Tính lại kỳ quyết toán thành công"),
    SETTLEMENT_LIST_SUCCESS("Lấy danh sách kỳ quyết toán thành công"),
    STATEMENT_CONFIRMED_SUCCESS("Xác nhận sao kê thành công"),
    STATEMENT_DISPUTED_SUCCESS("Từ chối sao kê thành công"),
    STATEMENT_DETAIL_SUCCESS("Lấy chi tiết sao kê thành công"),
    STATEMENT_LIST_SUCCESS("Lấy danh sách sao kê thành công"),
    EVIDENCE_UPLOADED_SUCCESS("Tải lên tệp bằng chứng thành công"),
    EVIDENCE_DELETED_SUCCESS("Xóa tệp bằng chứng thành công"),
    EVIDENCE_URL_SUCCESS("Lấy đường dẫn xem tệp thành công"),
    SETTLEMENT_SUBMITTED_SUCCESS("Trình duyệt đợt quyết toán thành công"),
    SETTLEMENT_REJECTED_SUCCESS("Từ chối đợt quyết toán thành công"),
    SETTLEMENT_VOIDED_SUCCESS("Hủy kỳ quyết toán thành công"),
    SETTLEMENT_APPROVAL_LIST_SUCCESS("Lấy danh sách lượt phê duyệt thành công"),
    DECISION_EVIDENCE_UPLOADED_SUCCESS("Tải lên tệp đính kèm quyết định thành công"),
    DECISION_EVIDENCE_DELETED_SUCCESS("Xóa tệp đính kèm quyết định thành công"),
    SETTLEMENT_COMPARISON_SUCCESS("So sánh phiên bản kỳ quyết toán thành công"),
    SETTLEMENT_TASK_LIST_SUCCESS("Lấy danh sách việc chờ thành công"),

    // --- UNI-102: ENTITLEMENT ---
    LEGAL_BASIS_SUCCESS("Lấy căn cứ pháp lý của giá vé thành công"),
    ENTITLEMENT_TYPES_SUCCESS("Lấy danh mục đối tượng ưu tiên/miễn phí thành công"),
    ENTITLEMENT_LIST_SUCCESS("Lấy danh sách hồ sơ miễn giảm thành công"),
    ENTITLEMENT_DETAIL_SUCCESS("Lấy chi tiết hồ sơ miễn giảm thành công"),
    ENTITLEMENT_SUBMIT_SUCCESS("Nộp hồ sơ miễn giảm thành công"),
    ENTITLEMENT_APPROVE_SUCCESS("Duyệt hồ sơ miễn giảm thành công"),
    ENTITLEMENT_REJECT_SUCCESS("Từ chối hồ sơ miễn giảm thành công"),
    ENTITLEMENT_OCR_SUCCESS("Đọc thông tin minh chứng thành công"),
    IDENTITY_STATUS_SUCCESS("Lấy trạng thái xác thực danh tính thành công"),
    IDENTITY_SUBMIT_SUCCESS("Nộp hồ sơ xác thực danh tính thành công"),
    IDENTITY_LIST_SUCCESS("Lấy danh sách hồ sơ xác thực thành công"),
    IDENTITY_DETAIL_SUCCESS("Lấy chi tiết hồ sơ xác thực thành công"),
    IDENTITY_APPROVE_SUCCESS("Duyệt xác thực danh tính thành công"),
    IDENTITY_REJECT_SUCCESS("Từ chối xác thực danh tính thành công"),
    IDENTITY_OCR_SUCCESS("Đọc thông tin CCCD thành công"),
    LIST_SYSTEM_LOGS_SUCCESS("Lấy nhật ký hệ thống thành công"),
    LIST_TIMETABLES_SUCCESS("Lấy danh sách giờ xuất bến thành công"),
    TIMETABLE_DETAIL_SUCCESS("Lấy giờ xuất bến của tuyến thành công"),
    LIST_METRO_TIMETABLES_SUCCESS("Lấy danh sách giờ tàu đã công bố thành công"),
    METRO_STATION_TIMETABLE_SUCCESS("Lấy giờ tàu tại ga thành công"),

    // --- UNI-81: NOTIFICATION ---
    NOTIFICATION_LIST_SUCCESS("Lấy danh sách thông báo thành công"),
    NOTIFICATION_UNREAD_COUNT_SUCCESS("Lấy số thông báo chưa đọc thành công"),
    NOTIFICATION_READ_SUCCESS("Đánh dấu đã đọc thành công"),
    NOTIFICATION_READ_ALL_SUCCESS("Đánh dấu tất cả đã đọc thành công"),
    NOTIFICATION_PREFERENCE_LIST_SUCCESS("Lấy cài đặt thông báo thành công"),
    NOTIFICATION_PREFERENCE_UPDATE_SUCCESS("Cập nhật cài đặt thông báo thành công"),

    // --- UNI-91: JOURNEY ---
    JOURNEY_RECOMMEND_SUCCESS("Gợi ý hành trình thành công"),
    JOURNEY_CHOICE_RECORDED("Đã ghi lựa chọn hành trình"),

    // --- UNI-91 part 3: AI MODEL ---
    AI_MODEL_CARD_SUCCESS("Lấy thẻ mô hình AI thành công"),
    AI_MODEL_VERSION_LIST_SUCCESS("Lấy danh sách phiên bản mô hình AI thành công"),
    AI_MODEL_ACTIVATE_SUCCESS("Đã đưa phiên bản mô hình AI vào phục vụ"),
    AI_MODEL_VERSION_UPDATED("Đã cập nhật phiên bản mô hình AI"),
    AI_MODEL_VERSION_DELETED("Đã xóa phiên bản mô hình AI"),
    AI_MODEL_TRAIN_SUCCESS("Huấn luyện phiên bản mới thành công"),
    AI_MODEL_TRAIN_STATUS_SUCCESS("Lấy trạng thái huấn luyện thành công"),
    AI_MODEL_DATASET_LIST_SUCCESS("Lấy danh sách tập dữ liệu thành công"),
    AI_MODEL_DATASET_SUCCESS("Lấy tập dữ liệu thành công"),
    AI_MODEL_DATASET_CREATED("Đã tạo tập dữ liệu mới"),
    AI_MODEL_DATASET_DELETED("Đã xóa tập dữ liệu"),
    AI_MODEL_DATASET_UPDATED("Đã đổi tên tập dữ liệu"),
    AI_MODEL_QUERY_DELETED("Đã xóa truy vấn khỏi tập dữ liệu");

    private final String message;

    ResponseMessage(String message) {
        this.message = message;
    }
}
