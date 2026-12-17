package vn.unipass.exception;

import lombok.Getter;

@Getter
public class AppException extends RuntimeException {

    private final ErrorCode errorCode;
    /** Optional payload for the client (e.g. balance + required hold on INSUFFICIENT_BALANCE). */
    private final Object data;

    public AppException(ErrorCode errorCode) {
        this(errorCode, errorCode.getMessage(), null);
    }

    public AppException(ErrorCode errorCode, String customMessage) {
        this(errorCode, customMessage, null);
    }

    public AppException(ErrorCode errorCode, String customMessage, Object data) {
        super(customMessage);
        this.errorCode = errorCode;
        this.data = data;
    }
}
