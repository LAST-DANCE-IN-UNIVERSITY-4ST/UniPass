package vn.unipass.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

@Getter
public enum ErrorCode {
    SUCCESS(HttpStatus.OK, "Thành công"),
    UNCATEGORIZED_EXCEPTION(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi hệ thống không xác định"),
    AI_MODEL_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ mô hình AI chưa sẵn sàng hoặc chưa huấn luyện"),
    AI_MODEL_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy tập dữ liệu hoặc phiên bản mô hình AI"),
    AI_MODEL_CONFLICT(HttpStatus.CONFLICT, "Thao tác mô hình AI xung đột: đang huấn luyện, đã đạt giới hạn hoặc trùng tên"),
    AI_MODEL_DATASET_INVALID(HttpStatus.UNPROCESSABLE_ENTITY, "Bộ dữ liệu huấn luyện không hợp lệ"),
    JOURNEY_RESULT_TOKEN_INVALID(HttpStatus.BAD_REQUEST, "Kết quả gợi ý hành trình không hợp lệ hoặc đã bị sửa"),
    HTTP_METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "Phương thức HTTP không được hỗ trợ cho đường dẫn này"),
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
    ACTIVE_FREE_ENTITLEMENT_EXISTS(HttpStatus.CONFLICT, "Bạn đang được miễn tiền vé nên không cần mua vé. Chỉ cần quẹt thẻ"),
    ENTITLEMENT_REVIEW_PENDING(HttpStatus.CONFLICT, "Hồ sơ đang chờ duyệt (tối đa 03 ngày làm việc), tạm thời chưa thể mua vé tháng."),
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
    INVALID_PHOTO_FORMAT(HttpStatus.BAD_REQUEST, "Ảnh phải là JPEG, PNG hoặc WEBP"),

    // --- UNI-75: HỦY VÉ & PIN VÍ ---
    PASSENGER_TICKET_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy vé"),
    TICKET_NOT_CANCELLABLE(HttpStatus.CONFLICT, "Vé không ở trạng thái được phép hủy"),
    TICKET_ALLOCATION_LOCKED(HttpStatus.CONFLICT, "Vé đã vào vòng phân bổ doanh thu, không thể hủy"),
    WALLET_PIN_NOT_SET(HttpStatus.CONFLICT, "Chưa thiết lập mã PIN cho ví, vui lòng thiết lập trước khi nạp tiền"),
    WALLET_PIN_INCORRECT(HttpStatus.BAD_REQUEST, "Mã PIN không đúng"),
    // --- NẠP VÍ QUA CỔNG THANH TOÁN (UNI-79) ---
    PAYMENT_GATEWAY_DISABLED(HttpStatus.SERVICE_UNAVAILABLE, "Cổng thanh toán đang tắt hoặc chưa được cấu hình"),
    PAYMENT_ORDER_REJECTED(HttpStatus.BAD_GATEWAY, "Cổng ZaloPay không tạo được đơn nạp"),
    DIRECT_TOPUP_DISABLED(HttpStatus.FORBIDDEN, "Nạp ví trực tiếp không còn bật, hãy nạp qua cổng thanh toán"),
    TOPUP_REQUEST_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu nạp tiền"),
    PAYMENT_SIGNATURE_INVALID(HttpStatus.BAD_REQUEST, "Chữ ký của cổng thanh toán không hợp lệ"),
    WALLET_PIN_LOCKED(HttpStatus.CONFLICT, "Mã PIN đã bị khóa tạm thời do nhập sai nhiều lần, vui lòng thử lại sau"),
    CURRENT_PIN_INCORRECT(HttpStatus.BAD_REQUEST, "Mã PIN hiện tại không đúng"),
    PIN_FORMAT_INVALID(HttpStatus.BAD_REQUEST, "Mã PIN phải gồm đúng 6 chữ số"),

    // --- TRANSIT & TAP ---
    ROUTE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy tuyến giao thông"),
    RIDE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy chuyến đi"),
    STOP_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy điểm dừng / ga giao thông"),
    ROUTE_VARIANT_STOP_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy điểm trên biến thể lộ trình"),
    ROUTE_OPERATOR_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy nhà vận hành của tuyến tại ngày hỏi"),
    INVALID_STOP_SEQUENCE(HttpStatus.UNPROCESSABLE_ENTITY, "Thứ tự điểm dừng không hợp lệ (điểm đến trước điểm đi)"),
    DEVICE_NOT_OPERATIONAL(HttpStatus.UNPROCESSABLE_ENTITY, "Thiết bị soát vé tại ga/trạm này đang tạm ngưng hoạt động"),
    STOP_NOT_OPERATIONAL(HttpStatus.UNPROCESSABLE_ENTITY, "Ga / điểm dừng này hiện đang đóng cửa, chưa phục vụ hành khách"),
    ROUTE_NOT_OPERATIONAL(HttpStatus.UNPROCESSABLE_ENTITY, "Tuyến hiện đã ngưng hoạt động hoặc chưa có chuyến phục vụ"),
    NO_VALID_DESTINATION(HttpStatus.UNPROCESSABLE_ENTITY, "Ga / điểm dừng này hiện không có điểm đến hợp lệ trên chiều tuyến đang vận hành"),
    SAME_ORIGIN_DESTINATION(HttpStatus.UNPROCESSABLE_ENTITY, "Điểm quẹt ra trùng với điểm quẹt vào — vui lòng chọn ga/trạm đến trên hành trình"),
    WRONG_EXIT_ROUTE(HttpStatus.UNPROCESSABLE_ENTITY, "Hành khách đang có chuyến mở trên tuyến khác — vui lòng quẹt ra đúng tuyến đã lên"),
    TAP_FIELDS_REQUIRED(HttpStatus.BAD_REQUEST, "Cổng ở ga cần routeId và stopId; đầu đọc trên xe cần toạ độ lat và lng"),
    DEVICE_NO_ACTIVE_SHIFT(HttpStatus.UNPROCESSABLE_ENTITY, "Xe chưa mở ca: tài xế cần đăng nhập ca (tuyến, chiều, lượt xuất bến) trước khi quẹt"),
    STOP_NOT_FOUND_BY_GPS(HttpStatus.UNPROCESSABLE_ENTITY, "Không có điểm dừng nào của tuyến trong bán kính định vị quanh vị trí quẹt"),
    INVALID_TAP_OUT_LOCATION(HttpStatus.UNPROCESSABLE_ENTITY, "Thiết bị quẹt ra không thuộc chuyến đang mở của hành khách"),
    WRONG_DOOR(HttpStatus.UNPROCESSABLE_ENTITY, "Quẹt sai cửa: quẹt lên ở cửa lên, quẹt xuống ở cửa xuống"),
    VEHICLE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy xe"),
    VEHICLE_SHIFT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy ca của xe"),
    VEHICLE_SHIFT_ALREADY_ENDED(HttpStatus.CONFLICT, "Ca của xe đã đóng"),
    DEPARTURE_NOT_FOUND(HttpStatus.UNPROCESSABLE_ENTITY, "Lượt xuất bến không có trong bảng giờ đã công bố của tuyến và chiều này"),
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

    // --- AI GUARD (UNI-97) ---
    FRAUD_ALERT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy cảnh báo gian lận"),
    FRAUD_ALERT_STATUS_INVALID(HttpStatus.UNPROCESSABLE_ENTITY, "Cảnh báo không thể chuyển sang trạng thái này"),
    AI_MODEL_NOT_SHADOW(HttpStatus.UNPROCESSABLE_ENTITY, "Chỉ phiên bản đang chạy thử song song (SHADOW) mới được thăng cấp"),
    AI_MODEL_NOT_RETIRED(HttpStatus.UNPROCESSABLE_ENTITY, "Chỉ phiên bản đã ngừng (RETIRED) mới quay lui (rollback) được"),
    AI_MODEL_SAME_PERSON(HttpStatus.FORBIDDEN, "Người huấn luyện không được tự duyệt model của chính mình"),
    AI_MODEL_GATE_FAILED(HttpStatus.UNPROCESSABLE_ENTITY, "Phiên bản chưa đạt cổng chất lượng để thăng cấp"),
    AI_MODEL_ARTIFACT_MISMATCH(HttpStatus.UNPROCESSABLE_ENTITY, "Tệp model không khớp mã băm đã ghi, từ chối nạp"),
    AI_GUARD_NO_ACTIVE_MODEL(HttpStatus.CONFLICT, "Chưa có model AI Guard nào đang hoạt động"),
    AI_GUARD_NO_TRAINING_DATA(HttpStatus.UNPROCESSABLE_ENTITY, "Chưa có dữ liệu có nhãn để huấn luyện, hãy tạo dữ liệu mô phỏng hoặc gắn nhãn trước"),
    AI_GUARD_INVALID_BATCH(HttpStatus.BAD_REQUEST, "Số thẻ chấm điểm phải lớn hơn 0"),
    AI_SCORER_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ chấm điểm AI hiện không phản hồi"),
    AI_GUARD_NO_NETWORK(HttpStatus.CONFLICT, "Chưa có mạng lưới tuyến và điểm dừng để tạo dữ liệu mô phỏng"),
    AI_LABEL_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy mẫu cần gắn nhãn"),
    AI_GUARD_MODE_INVALID(HttpStatus.BAD_REQUEST, "Phương tiện phải là BUS hoặc METRO"),
    FRAUD_ALERT_OUT_OF_SCOPE(HttpStatus.FORBIDDEN, "Cảnh báo này thuộc đơn vị khác, bạn không có quyền xem hoặc xử lý"),

    // --- CLEARING & SETTLEMENT ---
    SETTLEMENT_RUN_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy đợt quyết toán"),
    MAKER_CANNOT_APPROVE(HttpStatus.UNPROCESSABLE_ENTITY, "Người tạo đợt quyết toán không được tự phê duyệt"),
    INVALID_APPROVAL_LEVEL(HttpStatus.BAD_REQUEST, "Cấp độ duyệt không hợp lệ"),
    SETTLEMENT_ALREADY_APPROVED(HttpStatus.CONFLICT, "Đợt quyết toán đã được phê duyệt"),
    // UNI-66: create and calculate a monthly run (srs-08 UP-CLR-17, 24; Q1, Q6, Q7, Q9, Q10).
    SETTLEMENT_PERIOD_INVALID(HttpStatus.BAD_REQUEST, "Tháng của kỳ phải có dạng yyyy-MM"),
    SETTLEMENT_PERIOD_IN_FUTURE(HttpStatus.UNPROCESSABLE_ENTITY, "Không được tạo kỳ cho tháng chưa tới"),
    SETTLEMENT_RUN_ALREADY_EXISTS(HttpStatus.CONFLICT, "Tháng này đã có kỳ quyết toán"),
    SETTLEMENT_RUN_NOT_DRAFT(HttpStatus.CONFLICT, "Kỳ quyết toán không còn ở trạng thái nháp, không tính được"),
    SETTLEMENT_RUN_NOT_MAKER(HttpStatus.FORBIDDEN, "Chỉ người tạo kỳ được tính kỳ"),
    SETTLEMENT_ALLOCATION_BUCKET_UNSUPPORTED(HttpStatus.UNPROCESSABLE_ENTITY, "Có phân bổ vé tuyến cố định, loại này chưa được quyết toán"),
    SETTLEMENT_PARTY_MISSING(HttpStatus.UNPROCESSABLE_ENTITY, "Có doanh thu của tổ chức không tham gia quyết toán"),
    SETTLEMENT_ALLOCATION_CHANGED(HttpStatus.CONFLICT, "Dữ liệu phân bổ vừa thay đổi, vui lòng tính lại"),
    SETTLEMENT_ALLOCATION_JOB_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "Job phân bổ doanh thu vé tháng thất bại"),
    // UNI-88: void a run (SPECS Q1, Q6, Q10, Q11, Q12).
    SETTLEMENT_RUN_VOID_DISABLED(HttpStatus.FORBIDDEN, "Chức năng hủy kỳ quyết toán đang tắt"),
    SETTLEMENT_RUN_VOIDED(HttpStatus.UNPROCESSABLE_ENTITY, "Kỳ quyết toán đã bị hủy, không thao tác được"),
    SETTLEMENT_RUN_HAS_ADJUSTMENT(HttpStatus.UNPROCESSABLE_ENTITY, "Còn kỳ điều chỉnh trỏ về kỳ này, hãy hủy kỳ điều chỉnh trước"),

    // --- UNI-67: STATEMENTS & EVIDENCE ---
    STATEMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy sao kê"),
    STATEMENT_NOT_DRAFT(HttpStatus.CONFLICT, "Sao kê không ở trạng thái nháp, không thể thao tác"),
    STATEMENT_DISPUTE_REASON_REQUIRED(HttpStatus.BAD_REQUEST, "Lý do từ chối sao kê là bắt buộc và tối đa 500 ký tự"),
    SETTLEMENT_RUN_NOT_RECALCULABLE(HttpStatus.CONFLICT, "Kỳ quyết toán chỉ được tính lại khi ở trạng thái CALCULATED hoặc REJECTED"),
    EVIDENCE_FILE_EMPTY(HttpStatus.BAD_REQUEST, "Tệp bằng chứng không được để trống"),
    EVIDENCE_FILE_SIZE_EXCEEDED(HttpStatus.BAD_REQUEST, "Dung lượng tệp vượt quá giới hạn 5 MB"),
    EVIDENCE_FILE_TYPE_UNSUPPORTED(HttpStatus.BAD_REQUEST, "Loại tệp không được hỗ trợ, chỉ chấp nhận PDF, DOCX, XLSX, CSV, PNG, JPG"),
    EVIDENCE_FILE_COUNT_EXCEEDED(HttpStatus.BAD_REQUEST, "Mỗi lần chỉ được đính kèm tối đa 5 tệp bằng chứng"),
    EVIDENCE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy tệp bằng chứng"),
    EVIDENCE_STORAGE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Không lưu được ảnh (kho lưu trữ quá chậm hoặc không phản hồi). Thử ảnh nhỏ hơn hoặc thử lại."),
    EVIDENCE_LOCKED_AFTER_DISPUTE(HttpStatus.CONFLICT, "Không thể xóa hoặc thay đổi tệp bằng chứng sau khi đã gửi quyết định"),

    // --- UNI-68: APPROVALS ---
    SETTLEMENT_RUN_NOT_CALCULATED(HttpStatus.CONFLICT, "Kỳ quyết toán không ở trạng thái CALCULATED, không thể trình duyệt"),
    SETTLEMENT_STATEMENTS_NOT_CONFIRMED(HttpStatus.CONFLICT, "Còn sao kê chưa được xác nhận, không thể trình duyệt"),
    SETTLEMENT_INPUT_DATA_CHANGED(HttpStatus.CONFLICT, "Dữ liệu đầu vào đã thay đổi so với lúc tính toán, vui lòng tính lại"),
    SETTLEMENT_RUN_NOT_AWAITING_APPROVAL(HttpStatus.CONFLICT, "Kỳ quyết toán không ở trạng thái chờ duyệt"),
    APPROVAL_REJECT_REASON_REQUIRED(HttpStatus.BAD_REQUEST, "Lý do từ chối phê duyệt là bắt buộc và tối đa 500 ký tự"),
    APPROVAL_POLICY_NOT_MATCHED(HttpStatus.FORBIDDEN, "Người duyệt không đúng vai trò hoặc tổ chức theo quy định"),
    APPROVER_ALREADY_DECIDED(HttpStatus.CONFLICT, "Người duyệt đã thực hiện phê duyệt trong kỳ này"),
    POLICY_ALREADY_APPROVED(HttpStatus.CONFLICT, "Bước duyệt này đã được phê duyệt trong đợt quyết toán hiện tại"),

    // --- UNI-73: EVIDENCE ON EVERY REJECTION, VERSION COMPARISON ---
    STATEMENT_DISPUTE_EVIDENCE_REQUIRED(HttpStatus.BAD_REQUEST, "Từ chối sao kê phải đính kèm ít nhất 1 tệp bằng chứng"),
    APPROVAL_REJECT_EVIDENCE_REQUIRED(HttpStatus.BAD_REQUEST, "Từ chối kỳ quyết toán phải đính kèm ít nhất 1 tệp bằng chứng"),
    SETTLEMENT_VERSION_NOT_FOUND(HttpStatus.NOT_FOUND, "Kỳ quyết toán không có phiên bản này"),
    CONCURRENT_UPDATE(HttpStatus.CONFLICT, "Dữ liệu vừa được thay đổi bởi người hoặc hệ thống khác, vui lòng tải lại"),

    // --- AI ---
    RECOMMENDATION_MODEL_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy model gợi ý vé đang ACTIVE trong tblAiModelRegistry"),

    // --- UNI-102: ENTITLEMENT APPLICATION ---
    ENTITLEMENT_TYPE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy loại đối tượng ưu tiên/miễn phí"),
    ENTITLEMENT_TYPE_NOT_APPLYABLE(HttpStatus.UNPROCESSABLE_ENTITY, "Đối tượng này không đăng ký qua app (tự sinh theo tuổi hoặc không cần minh chứng)"),
    ENTITLEMENT_SENIOR_ONLY(HttpStatus.UNPROCESSABLE_ENTITY, "Chỉ người từ đủ 60 tuổi, căn cước đang chờ duyệt, mới nộp hồ sơ bằng ảnh khuôn mặt"),
    ENTITLEMENT_SENIOR_UNDER_AGE(HttpStatus.UNPROCESSABLE_ENTITY, "Người này chưa đủ 60 tuổi tính đến hôm nay. Hãy sửa lại ngày sinh nếu hệ thống đọc sai, hoặc từ chối hồ sơ"),
    ENTITLEMENT_VERIFICATION_REQUIRED(HttpStatus.UNPROCESSABLE_ENTITY, "Cần xác thực CCCD (eKYC) hoặc quầy trước khi nộp hồ sơ miễn giảm"),
    ENTITLEMENT_PENDING_EXISTS(HttpStatus.CONFLICT, "Bạn đang có một hồ sơ ưu đãi chờ duyệt. Vui lòng đợi xử lý xong trước khi gửi hồ sơ mới."),
    ENTITLEMENT_ACTIVE_EXISTS(HttpStatus.CONFLICT, "Đã có đối tượng này còn hiệu lực — không nộp hồ sơ mới cho đến khi hết hạn hoặc bị thu hồi"),
    ENTITLEMENT_APPLICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ miễn giảm"),
    ENTITLEMENT_FACE_PHOTO_REQUIRED(HttpStatus.UNPROCESSABLE_ENTITY, "Hồ sơ chưa có ảnh khuôn mặt của khách nên chưa thể duyệt"),
    ENTITLEMENT_NOT_PENDING(HttpStatus.CONFLICT, "Hồ sơ không còn ở trạng thái chờ duyệt"),
    ENTITLEMENT_REJECT_REASON_REQUIRED(HttpStatus.BAD_REQUEST, "Lý do từ chối là bắt buộc (tối đa 300 ký tự)"),
    ENTITLEMENT_ISSUER_REQUIRED(HttpStatus.BAD_REQUEST, "Cần nhập nơi cấp / trường / đơn vị cấp minh chứng"),
    ENTITLEMENT_EVIDENCE_IMAGE_ONLY(HttpStatus.UNPROCESSABLE_ENTITY, "Minh chứng chỉ chấp nhận ảnh JPEG, PNG hoặc WEBP"),
    POLICY_CONSENT_REQUIRED(HttpStatus.BAD_REQUEST, "Bạn cần đồng ý chính sách bảo mật dữ liệu cá nhân trước khi gửi hồ sơ"),
    PROFILE_NOTHING_TO_UPDATE(HttpStatus.BAD_REQUEST, "Chưa có thông tin nào để cập nhật"),
    PHONE_NUMBER_REQUIRED(HttpStatus.BAD_REQUEST, "Số điện thoại liên hệ là bắt buộc"),

    // --- UNI-103: IDENTITY COUNTER VERIFICATION ---
    IDENTITY_REQUIRED_FOR_CARD(HttpStatus.UNPROCESSABLE_ENTITY, "Cần xác thực căn cước trước khi nhận mã QR đi xe"),
    PERIOD_PASS_IDENTITY_REQUIRED(HttpStatus.UNPROCESSABLE_ENTITY, "Vé ngày, vé tuần và vé tháng cần căn cước đã xác thực và ảnh khuôn mặt"),
    IDENTITY_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ xác thực danh tính"),
    IDENTITY_PENDING_EXISTS(HttpStatus.CONFLICT, "Đã có hồ sơ xác thực đang chờ duyệt"),
    IDENTITY_ALREADY_VERIFIED(HttpStatus.CONFLICT, "Danh tính đã được xác thực (eKYC hoặc quầy)"),
    IDENTITY_NOT_PENDING(HttpStatus.CONFLICT, "Hồ sơ xác thực không còn ở trạng thái chờ duyệt"),
    IDENTITY_REJECT_REASON_REQUIRED(HttpStatus.BAD_REQUEST, "Lý do từ chối là bắt buộc (tối đa 300 ký tự)"),
    IDENTITY_PHOTO_INVALID(HttpStatus.UNPROCESSABLE_ENTITY, "Ảnh giấy tờ phải là JPEG, PNG hoặc WEBP, tối đa 5 MB"),
    IDENTITY_ID_NUMBER_REQUIRED(HttpStatus.BAD_REQUEST, "Số CCCD/CMND là bắt buộc"),
    IDENTITY_ID_NUMBER_INVALID(HttpStatus.BAD_REQUEST, "Số CCCD phải gồm 9 hoặc 12 chữ số"),
    IDENTITY_TYPE_NOT_ALLOWED(HttpStatus.UNPROCESSABLE_ENTITY, "Demo chỉ chấp nhận loại giấy tờ CCCD"),
    IDENTITY_ID_NUMBER_TAKEN(HttpStatus.CONFLICT, "Số căn cước này đã được dùng cho một tài khoản khác. Mỗi căn cước chỉ gắn với một tài khoản"),
    IDENTITY_NOT_MATCHED(HttpStatus.UNPROCESSABLE_ENTITY, "Số căn cước không khớp với ảnh. Vui lòng chụp lại ảnh rõ nét hoặc kiểm tra lại số"),
    IDENTITY_CARD_EXPIRED(HttpStatus.UNPROCESSABLE_ENTITY, "Căn cước đã hết hạn. Vui lòng dùng căn cước còn hiệu lực"),
    ENTITLEMENT_DOC_EXPIRED(HttpStatus.UNPROCESSABLE_ENTITY, "Giấy tờ đã hết hạn. Vui lòng dùng giấy tờ còn hiệu lực"),
    ENTITLEMENT_DOC_UNREADABLE(HttpStatus.UNPROCESSABLE_ENTITY, "Chưa đọc được giấy tờ. Vui lòng chụp lại ảnh rõ nét, đủ sáng"),
    IDENTITY_OCR_NOT_CONFIGURED(HttpStatus.SERVICE_UNAVAILABLE, "Chưa cấu hình GEMINI_API_KEY để đọc CCCD"),
    IDENTITY_OCR_FAILED(HttpStatus.UNPROCESSABLE_ENTITY, "Không đọc được thông tin trên ảnh CCCD"),
    IDENTITY_OCR_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ OCR CCCD tạm thời không khả dụng"),
    IDENTITY_OCR_NOT_CCCD(HttpStatus.UNPROCESSABLE_ENTITY,
            "Ảnh không phải thẻ CCCD Việt Nam — hãy tải đúng ảnh căn cước công dân"),
    IDENTITY_OCR_WRONG_SIDE(HttpStatus.UNPROCESSABLE_ENTITY,
            "Sai mặt CCCD: ô mặt trước phải là mặt trước, ô mặt sau phải là mặt sau (không đổi chỗ, không tải hai mặt giống nhau)"),
    ENTITLEMENT_OCR_WRONG_DOCUMENT(HttpStatus.UNPROCESSABLE_ENTITY,
            "Ảnh minh chứng không đúng loại giấy tờ của đối tượng đã chọn"),

    // Published terminal timetable. Display only; not used by the fare formula.
    TIMETABLE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy biểu đồ giờ xuất bến của tuyến này"),
    METRO_TIMETABLE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy giờ tàu đã công bố của ga này"),
    METRO_DAY_TYPE_INVALID(HttpStatus.BAD_REQUEST, "Loại ngày phải là weekday hoặc weekend"),
    // --- UNI-81: NOTIFICATION ---
    NOTIFICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy thông báo"),
    NOTIFICATION_CHANNEL_NOT_CONFIGURABLE(HttpStatus.UNPROCESSABLE_ENTITY, "Kênh này không thể bật hoặc tắt"),
    NOTIFICATION_PREFERENCE_FOR_PASSENGER_ONLY(HttpStatus.FORBIDDEN, "Chỉ hành khách mới có cài đặt kênh thông báo"),
    NOTIFICATION_TEMPLATE_VARIABLE_MISSING(HttpStatus.UNPROCESSABLE_ENTITY, "Mẫu thông báo thiếu giá trị cho một biến"),

    // --- JOURNEY (UNI-91) ---
    JOURNEY_SAME_POINT(HttpStatus.BAD_REQUEST, "Điểm đi và điểm đến trùng nhau"),
    JOURNEY_POINT_INVALID(HttpStatus.BAD_REQUEST, "Điểm đi hoặc điểm đến thiếu thông tin cho loại đã chọn"),
    JOURNEY_STOP_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy trạm");

    private final int code;
    private final String message;
    private final HttpStatusCode statusCode;

    ErrorCode(HttpStatus httpStatus, String message) {
        this.code = httpStatus.value();
        this.message = message;
        this.statusCode = httpStatus;
    }
}
