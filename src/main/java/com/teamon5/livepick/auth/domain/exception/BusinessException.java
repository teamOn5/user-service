package com.teamon5.livepick.auth.domain.exception;

/**
 * 순수 도메인/비즈니스 예외 (프레임워크 비의존)
 */
public class BusinessException extends RuntimeException {

    private final AuthErrorCode errorCode;

    public BusinessException(AuthErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public BusinessException(AuthErrorCode errorCode, String detailMessage) {
        super(detailMessage);
        this.errorCode = errorCode;
    }

    public AuthErrorCode getErrorCode() {
        return errorCode;
    }
}
