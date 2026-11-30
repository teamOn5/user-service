package com.teamon5.livepick.global.web.exception;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.global.web.response.ApiResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("4xx BusinessException은 커스텀 상세 메시지를 그대로 반환한다")
    void handleBusinessException_4xxExposesDetailMessage() {
        BusinessException ex = new BusinessException(AuthErrorCode.VALIDATION_ERROR, "이메일 형식이 잘못되었습니다.");

        ResponseEntity<ApiResponse<Void>> response = handler.handleBusinessException(ex);

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("VALIDATION_ERROR", response.getBody().code());
        assertEquals("이메일 형식이 잘못되었습니다.", response.getBody().message());
    }

    @Test
    @DisplayName("5xx BusinessException은 내부 원인 메시지를 숨기고 ErrorCode 기본 문구만 반환한다")
    void handleBusinessException_5xxHidesInternalMessage() {
        BusinessException ex = new BusinessException(AuthErrorCode.SIGNUP_RETRYABLE, "JDBC connection refused at 172.31.39.86");

        ResponseEntity<ApiResponse<Void>> response = handler.handleBusinessException(ex);

        assertEquals(503, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("SIGNUP_RETRYABLE", response.getBody().code());
        assertEquals(AuthErrorCode.SIGNUP_RETRYABLE.getMessage(), response.getBody().message());
        assertFalse(response.getBody().message().contains("172.31.39.86"));
    }

    @Test
    @DisplayName("처리되지 않은 RuntimeException은 500 고정 메시지로 은닉한다")
    void handleUnhandledException_returnsGeneric500() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleUnhandledException(
            new IllegalStateException("secret sql stack")
        );

        assertEquals(500, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("INTERNAL_SERVER_ERROR", response.getBody().code());
        assertEquals(AuthErrorCode.INTERNAL_SERVER_ERROR.getMessage(), response.getBody().message());
    }
}
