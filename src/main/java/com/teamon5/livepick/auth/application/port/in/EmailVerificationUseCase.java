package com.teamon5.livepick.auth.application.port.in;

import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.OtpCode;
import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;

/**
 * 이메일 6자리 OTP 발송 및 검증 유스케이스
 */
public interface EmailVerificationUseCase {

    void sendOtp(SendOtpCommand command);

    VerifyOtpResult verifyOtp(VerifyOtpCommand command);

    record SendOtpCommand(EmailAddress email, VerificationPurpose purpose) {
    }

    record VerifyOtpCommand(EmailAddress email, OtpCode otpCode, VerificationPurpose purpose) {
    }

    record VerifyOtpResult(String proofToken, long expiresInSeconds) {
    }
}
