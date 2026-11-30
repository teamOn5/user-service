package com.teamon5.livepick.global.web.response;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;

import java.time.Instant;
import java.util.List;

/**
 * AGENTS.md 공통 응답 규격 (status, code, message, data, errors, timestamp)
 */
public record ApiResponse<T>(
    int status,
    String code,
    String message,
    T data,
    List<FieldError> errors,
    Instant timestamp
) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(200, "SUCCESS", "요청이 성공했습니다.", data, List.of(), Instant.now());
    }

    public static <T> ApiResponse<T> created(T data) {
        return new ApiResponse<>(201, "CREATED", "생성이 완료되었습니다.", data, List.of(), Instant.now());
    }

    public static ApiResponse<Void> error(AuthErrorCode errorCode, String message, List<FieldError> errors) {
        return error(errorCode.getHttpStatus(), errorCode.name(), message, errors);
    }

    public static ApiResponse<Void> error(int status, String code, String message, List<FieldError> errors) {
        return new ApiResponse<>(
            status,
            code,
            message,
            null,
            errors == null ? List.of() : errors,
            Instant.now()
        );
    }

    public record FieldError(
        String field,
        String value,
        String reason
    ) {
    }
}
