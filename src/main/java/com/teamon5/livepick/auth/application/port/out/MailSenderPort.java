package com.teamon5.livepick.auth.application.port.out;

import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.OtpCode;
import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;

/**
 * 인증 메일 발송 아웃바운드 포트
 */
public interface MailSenderPort {

    void sendOtp(EmailAddress email, VerificationPurpose purpose, OtpCode otpCode);
}
