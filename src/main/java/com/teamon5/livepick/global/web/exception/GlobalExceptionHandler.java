package com.teamon5.livepick.global.web.exception;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.global.web.response.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 전역 예외 처리기.
 * Spring MVC 프레임워크 예외는 원래 HTTP 상태 코드와 헤더를 보존해 ApiResponse로 감싸고,
 * 4xx는 상세 메시지를 노출하며, 5xx는 내부 원인/스택을 응답에서 은닉한다.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final Set<String> SENSITIVE_FIELD_KEYWORDS = Set.of(
        "password", "token", "secret", "otp", "code", "credential"
    );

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

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
        MethodArgumentNotValidException ex,
        HttpHeaders headers,
        HttpStatusCode status,
        WebRequest request
    ) {
        List<ApiResponse.FieldError> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
            .map(err -> new ApiResponse.FieldError(
                err.getField(),
                maskIfSensitive(err.getField(), err.getRejectedValue()),
                err.getDefaultMessage() == null ? "유효하지 않은 값입니다." : err.getDefaultMessage()
            ))
            .toList();

        AuthErrorCode errorCode = AuthErrorCode.VALIDATION_ERROR;
        return ResponseEntity
            .status(errorCode.getHttpStatus())
            .headers(headers)
            .body(ApiResponse.error(errorCode, errorCode.getMessage(), fieldErrors));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
        Exception ex,
        Object body,
        HttpHeaders headers,
        HttpStatusCode statusCode,
        WebRequest request
    ) {
        if (statusCode.is5xxServerError()) {
            log.error("Framework 5xx error", ex);
            AuthErrorCode errorCode = AuthErrorCode.INTERNAL_SERVER_ERROR;
            return ResponseEntity
                .status(statusCode)
                .headers(headers)
                .body(ApiResponse.error(statusCode.value(), errorCode.name(), errorCode.getMessage(), List.of()));
        }
        String code = statusCode.value() == 400 ? AuthErrorCode.VALIDATION_ERROR.name() : "HTTP_" + statusCode.value();
        String message = ex.getMessage() == null ? "잘못된 요청입니다." : ex.getMessage();
        return ResponseEntity
            .status(statusCode)
            .headers(headers)
            .body(ApiResponse.error(statusCode.value(), code, message, List.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnhandledException(Exception ex) {
        log.error("Unhandled internal exception", ex);
        AuthErrorCode errorCode = AuthErrorCode.INTERNAL_SERVER_ERROR;
        return ResponseEntity
            .status(errorCode.getHttpStatus())
            .body(ApiResponse.error(errorCode, errorCode.getMessage(), List.of()));
    }

    private static String maskIfSensitive(String fieldName, Object rejectedValue) {
        if (rejectedValue == null) {
            return "";
        }
        String lower = fieldName.toLowerCase(Locale.ROOT);
        for (String keyword : SENSITIVE_FIELD_KEYWORDS) {
            if (lower.contains(keyword)) {
                return "***";
            }
        }
        return rejectedValue.toString();
    }
}
