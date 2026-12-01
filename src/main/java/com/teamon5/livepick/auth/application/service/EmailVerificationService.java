package com.teamon5.livepick.auth.application.service;

import com.teamon5.livepick.auth.application.port.in.EmailVerificationUseCase;
import com.teamon5.livepick.auth.application.port.out.EmailVerificationPort;
import com.teamon5.livepick.auth.application.port.out.LoadUserPort;
import com.teamon5.livepick.auth.application.port.out.MailSenderPort;
import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.OtpCode;
import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 이메일 6자리 OTP 발송·검증 애플리케이션 서비스
 */
@Service
@RequiredArgsConstructor
public class EmailVerificationService implements EmailVerificationUseCase {

    private static final long RE_SIGNUP_LOCK_DAYS = 30L;
    private static final int OTP_BOUND = 1_000_000;

    private final LoadUserPort loadUserPort;
    private final EmailVerificationPort emailVerificationPort;
    private final MailSenderPort mailSenderPort;
    private final EmailVerificationProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public void sendOtp(SendOtpCommand command) {
        EmailAddress email = command.email();
        VerificationPurpose purpose = command.purpose();
        validateEligibility(email, purpose);

        OtpCode otpCode = OtpCode.of(String.format(Locale.ROOT, "%06d", secureRandom.nextInt(OTP_BOUND)));
        String otpCodeHash = sha256(otpCode.value());
        emailVerificationPort.issueOtpChallenge(
            email,
            purpose,
            otpCodeHash,
            properties.otpTtl(),
            properties.rateLimitWindow(),
            properties.maxRequestsPerWindow()
        );

        try {
            mailSenderPort.sendOtp(email, purpose, otpCode);
        } catch (RuntimeException ex) {
            emailVerificationPort.cancelUnsentChallenge(email, purpose, otpCodeHash);
            throw ex;
        }
    }

    @Override
    public VerifyOtpResult verifyOtp(VerifyOtpCommand command) {
        String proofToken = emailVerificationPort.verifyOtpAndIssueProof(
            command.email(),
            command.purpose(),
            command.otpCode(),
            properties.proofTtl()
        );
        return new VerifyOtpResult(proofToken, properties.proofTtl().toSeconds());
    }

    private void validateEligibility(EmailAddress email, VerificationPurpose purpose) {
        if (purpose == VerificationPurpose.SIGNUP) {
            Instant thirtyDaysAgo = Instant.now().minus(RE_SIGNUP_LOCK_DAYS, ChronoUnit.DAYS);
            if (loadUserPort.existsRecentlyDeletedByEmail(email, thirtyDaysAgo)) {
                throw new BusinessException(AuthErrorCode.ACCOUNT_DELETED);
            }
            if (loadUserPort.existsNonDeletedByEmail(email)) {
                throw new BusinessException(AuthErrorCode.DUPLICATE_LOGIN_ID);
            }
            return;
        }
        if (!loadUserPort.existsNonDeletedByEmail(email)) {
            throw new BusinessException(AuthErrorCode.USER_NOT_FOUND);
        }
    }

    private static String sha256(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", ex);
        }
    }
}
