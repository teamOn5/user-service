package com.teamon5.livepick.auth.adapter.in.web.dto;

/**
 * 이메일 OTP 검증 완료 후 반환하는 1회용 증명 토큰 응답 DTO
 */
public record VerifyEmailOtpResponse(
    String proofToken,
    long expiresInSeconds
) {
}
