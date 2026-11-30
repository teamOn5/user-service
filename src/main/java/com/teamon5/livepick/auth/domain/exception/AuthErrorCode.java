package com.teamon5.livepick.auth.domain.exception;

/**
 * 인증 도메인 에러 코드 (대문자 스네이크 케이스)
 */
public enum AuthErrorCode {
    INVALID_CREDENTIALS(401, "아이디 또는 비밀번호가 일치하지 않습니다."),
    INVALID_TOKEN(401, "유효하지 않은 토큰입니다."),
    TOKEN_EXPIRED(401, "만료된 토큰입니다."),
    ACCOUNT_DELETED(403, "탈퇴 처리된 계정입니다."),
    ACCOUNT_SUSPENDED(403, "정지된 계정입니다."),
    USER_NOT_FOUND(404, "사용자를 찾을 수 없습니다."),
    DUPLICATE_LOGIN_ID(409, "이미 사용 중인 로그인 아이디입니다."),
    INVALID_OTP_CODE(400, "인증 번호가 일치하지 않거나 만료되었습니다."),
    INVALID_PASSWORD_POLICY(400, "비밀번호는 공백 없이 영문 대소문자, 숫자, 특수문자 중 3종 이상 조합으로 10~20자여야 합니다.");

    private final int httpStatus;
    private final String message;

    AuthErrorCode(int httpStatus, String message) {
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}
