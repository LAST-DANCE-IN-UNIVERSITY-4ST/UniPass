package vn.unipass.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.exception.ErrorCode;

/**
 * Chuẩn hóa cấu trúc phản hồi API theo chuẩn HTTP RESTful enterprise.
 * Trường code luôn là mã HTTP status code (200, 400, 401, 403, 404, 409, 422, 500...).
 * Trường message được quản lý tập trung qua enum ResponseMessage hoặc ErrorCode.
 *
 * @param <T> kiểu dữ liệu trả về
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ApiResponse<T> {

    @Builder.Default
    int code = HttpStatus.OK.value();

    String message;

    T data;

    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
                .code(HttpStatus.OK.value())
                .message(ResponseMessage.SUCCESS.getMessage())
                .data(data)
                .build();
    }

    public static <T> ApiResponse<T> success(ResponseMessage responseMessage, T data) {
        return ApiResponse.<T>builder()
                .code(HttpStatus.OK.value())
                .message(responseMessage.getMessage())
                .data(data)
                .build();
    }

    public static <T> ApiResponse<T> success(String message, T data) {
        return ApiResponse.<T>builder()
                .code(HttpStatus.OK.value())
                .message(message)
                .data(data)
                .build();
    }

    public static <T> ApiResponse<T> failure(ErrorCode errorCode) {
        return ApiResponse.<T>builder()
                .code(errorCode.getCode())
                .message(errorCode.getMessage())
                .build();
    }

    public static <T> ApiResponse<T> failure(ErrorCode errorCode, String customMessage) {
        return ApiResponse.<T>builder()
                .code(errorCode.getCode())
                .message(customMessage)
                .build();
    }

    public static <T> ApiResponse<T> failure(ErrorCode errorCode, String customMessage, T data) {
        return ApiResponse.<T>builder()
                .code(errorCode.getCode())
                .message(customMessage)
                .data(data)
                .build();
    }
}
