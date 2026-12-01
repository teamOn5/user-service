package com.teamon5.livepick.auth.adapter.out.mail;

import com.teamon5.livepick.auth.application.port.out.MailSenderPort;
import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.OtpCode;
import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Spring JavaMailSender 기반 실제 SMTP 6자리 OTP 메일 발송 어댑터
 */
@Component
public class SmtpMailSenderAdapter implements MailSenderPort {

    private static final Logger log = LoggerFactory.getLogger(SmtpMailSenderAdapter.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public SmtpMailSenderAdapter(
        JavaMailSender mailSender,
        @Value("${spring.mail.username:}") String fromAddress
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    @Override
    public void sendOtp(EmailAddress email, VerificationPurpose purpose, OtpCode otpCode) {
        SimpleMailMessage message = new SimpleMailMessage();
        if (fromAddress != null && !fromAddress.isBlank()) {
            message.setFrom(fromAddress);
        }
        message.setTo(email.value());
        message.setSubject(resolveSubject(purpose));
        message.setText(resolveBody(purpose, otpCode));
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            log.warn("SMTP OTP dispatch failed [{}]: {}", purpose.name(), ex.getClass().getSimpleName());
            throw new BusinessException(AuthErrorCode.VERIFICATION_UNAVAILABLE);
        }
    }

    private static String resolveSubject(VerificationPurpose purpose) {
        return switch (purpose) {
            case SIGNUP -> "[LivePick] 회원가입 이메일 인증번호 안내";
            case FIND_ID -> "[LivePick] 아이디 찾기 이메일 인증번호 안내";
            case RESET_PASSWORD -> "[LivePick] 비밀번호 재설정 이메일 인증번호 안내";
        };
    }

    private static String resolveBody(VerificationPurpose purpose, OtpCode otpCode) {
        String action = switch (purpose) {
            case SIGNUP -> "회원가입";
            case FIND_ID -> "아이디 찾기";
            case RESET_PASSWORD -> "비밀번호 재설정";
        };
        return """
            안녕하세요, LivePick입니다.

            %s 진행을 위한 인증번호는 [%s] 입니다.
            인증번호는 3분간 유효합니다. 타인에게 절대 공유하지 마세요.
            """.formatted(action, otpCode.value());
    }
}
