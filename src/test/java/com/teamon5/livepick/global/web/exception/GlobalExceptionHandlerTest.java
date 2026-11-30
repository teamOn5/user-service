package com.teamon5.livepick.global.web.exception;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.global.web.response.ApiResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.ServletWebRequest;

import java.util.Set;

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
    @DisplayName("Spring MVC 405 Method Not Supported 등 프레임워크 예외는 원래 상태코드와 Allow 헤더를 보존한다")
    void handleFrameworkException_preservesStatusAndHeaders() {
        HttpRequestMethodNotSupportedException ex =
            new HttpRequestMethodNotSupportedException("GET", Set.of("POST"));
        HttpHeaders headers = new HttpHeaders();
        headers.setAllow(Set.of(HttpMethod.POST));
        ServletWebRequest request = new ServletWebRequest(new MockHttpServletRequest("GET", "/api/v1/auth/login"));

        ResponseEntity<Object> response =
            handler.handleExceptionInternal(ex, null, headers, HttpStatus.METHOD_NOT_ALLOWED, request);

        assertNotNull(response);
        assertEquals(405, response.getStatusCode().value());
        assertEquals(Set.of(HttpMethod.POST), response.getHeaders().getAllow());
        assertInstanceOf(ApiResponse.class, response.getBody());
        ApiResponse<?> body = (ApiResponse<?>) response.getBody();
        assertEquals(405, body.status());
    }

    @Test
    @DisplayName("유효성 검증 실패 시 password 등 민감 필드 값은 ***로 마스킹된다")
    void handleMethodArgumentNotValid_redactsSensitiveFields() throws NoSuchMethodException {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "signupRequest");
        bindingResult.addError(new FieldError("signupRequest", "password", "MySecret123!", false, null, null, "비밀번호 규칙 오류"));
        bindingResult.addError(new FieldError("signupRequest", "email", "bad-email", false, null, null, "이메일 형식 오류"));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, bindingResult);
        ServletWebRequest request = new ServletWebRequest(new MockHttpServletRequest());

        ResponseEntity<Object> response =
            handler.handleMethodArgumentNotValid(ex, new HttpHeaders(), HttpStatus.BAD_REQUEST, request);

        assertNotNull(response);
        assertEquals(400, response.getStatusCode().value());
        ApiResponse<?> body = (ApiResponse<?>) response.getBody();
        assertNotNull(body);
        assertEquals("***", body.errors().get(0).value());
        assertEquals("bad-email", body.errors().get(1).value());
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
