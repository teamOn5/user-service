package com.teamon5.livepick.auth.domain.vo;

/**
 * 이메일 인증 목적 스코프 (토큰 교차 악용 방지)
 */
public enum VerificationPurpose {
    SIGNUP,
    FIND_ID,
    RESET_PASSWORD
}
