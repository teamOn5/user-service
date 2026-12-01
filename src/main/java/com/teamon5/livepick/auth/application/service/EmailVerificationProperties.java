package com.teamon5.livepick.auth.application.service;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 이메일 OTP 인증 정책 설정 (기본값: OTP 3분, 1분당 3회 제한, Proof 2분)
 */
@ConfigurationProperties(prefix = "auth.verification")
public record EmailVerificationProperties(
    Duration otpTtl,
    Duration rateLimitWindow,
    int maxRequestsPerWindow,
    Duration proofTtl
) {
}
