package com.teamon5.livepick.global.web.exception;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.global.web.response.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

/**
 * 전역 예외 처리기.
 * 4xx는 예외 메시지를 그대로 노출하고, 5xx는 내부 원인/스택을 응답에서 은닉한다.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException ex) {
        AuthErrorCode errorCode = ex.getErrorCode();
        String clientMessage;
        if (errorCode.is5xx()) {
            log.error("Internal business error [{}]: {}", errorCode.name(), ex.getMessage(), ex);
            clientMessage = errorCode.getMessage();
        } else {
            clientMessage = ex.getMessage();
        }
        return ResponseEntity
            .status(errorCode.getHttpStatus())
            .body(ApiResponse.error(errorCode, clientMessage, List.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(MethodArgumentNotValidException ex) {
        List<ApiResponse.FieldError> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
            .map(err -> new ApiResponse.FieldError(
                err.getField(),
                err.getRejectedValue() == null ? "" : err.getRejectedValue().toString(),
                err.getDefaultMessage() == null ? "유효하지 않은 값입니다." : err.getDefaultMessage()
            ))
            .toList();

        AuthErrorCode errorCode = AuthErrorCode.VALIDATION_ERROR;
        return ResponseEntity
            .status(errorCode.getHttpStatus())
            .body(ApiResponse.error(errorCode, errorCode.getMessage(), fieldErrors));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnhandledException(Exception ex) {
        log.error("Unhandled internal exception", ex);
        AuthErrorCode errorCode = AuthErrorCode.INTERNAL_SERVER_ERROR;
        return ResponseEntity
            .status(errorCode.getHttpStatus())
            .body(ApiResponse.error(errorCode, errorCode.getMessage(), List.of()));
    }
}
