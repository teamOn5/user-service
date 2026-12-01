package com.teamon5.livepick.auth.application.port.out;

import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.OtpCode;
import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;
import java.time.Duration;
import java.time.Instant;

/**
 * 이메일 OTP 도전 및 1회용 증명 토큰 저장 아웃바운드 포트
 */
public interface EmailVerificationPort {

    void issueOtpChallenge(
        EmailAddress email,
        VerificationPurpose purpose,
        String otpCodeHash,
        Duration otpTtl,
        Duration rateLimitWindow,
        int maxRequests
    );

    void cancelUnsentChallenge(EmailAddress email, VerificationPurpose purpose, String otpCodeHash);

    String verifyOtpAndIssueProof(
        EmailAddress email,
        VerificationPurpose purpose,
        OtpCode otpCode,
        Duration proofTtl
    );

    boolean consumeProof(EmailAddress email, VerificationPurpose purpose, String proofToken);

    /** Atomically consumes a proof and returns its original absolute expiry, or null when invalid. */
    Instant consumeProofAndGetExpiresAt(EmailAddress email, VerificationPurpose purpose, String proofToken);

    void restoreProof(EmailAddress email, VerificationPurpose purpose, String proofToken, Duration remainingTtl);

    void restoreProofUntil(EmailAddress email, VerificationPurpose purpose, String proofToken, Instant expiresAt);
}
