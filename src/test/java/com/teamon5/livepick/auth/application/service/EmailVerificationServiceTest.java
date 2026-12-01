package com.teamon5.livepick.auth.application.service;

import com.teamon5.livepick.auth.application.port.in.EmailVerificationUseCase.SendOtpCommand;
import com.teamon5.livepick.auth.application.port.in.EmailVerificationUseCase.VerifyOtpCommand;
import com.teamon5.livepick.auth.application.port.in.EmailVerificationUseCase.VerifyOtpResult;
import com.teamon5.livepick.auth.application.port.out.EmailVerificationPort;
import com.teamon5.livepick.auth.application.port.out.LoadUserPort;
import com.teamon5.livepick.auth.application.port.out.MailSenderPort;
import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.OtpCode;
import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    @Mock
    private LoadUserPort loadUserPort;

    @Mock
    private EmailVerificationPort emailVerificationPort;

    @Mock
    private MailSenderPort mailSenderPort;

    private EmailVerificationService service;

    @BeforeEach
    void setUp() {
        EmailVerificationProperties properties = new EmailVerificationProperties(
            Duration.ofMinutes(3),
            Duration.ofMinutes(1),
            3,
            Duration.ofMinutes(2)
        );
        service = new EmailVerificationService(loadUserPort, emailVerificationPort, mailSenderPort, properties);
    }

    @Test
    void sendsSignupOtpAfterCheckingWithdrawalAndDuplicate() {
        EmailAddress email = EmailAddress.of("new@example.com");
        given(loadUserPort.existsRecentlyDeletedByEmail(eq(email), any(Instant.class))).willReturn(false);
        given(loadUserPort.existsNonDeletedByEmail(email)).willReturn(false);

        service.sendOtp(new SendOtpCommand(email, VerificationPurpose.SIGNUP));

        verify(emailVerificationPort).issueOtpChallenge(
            eq(email),
            eq(VerificationPurpose.SIGNUP),
            anyString(),
            eq(Duration.ofMinutes(3)),
            eq(Duration.ofMinutes(1)),
            eq(3)
        );
        ArgumentCaptor<OtpCode> otpCaptor = ArgumentCaptor.forClass(OtpCode.class);
        verify(mailSenderPort).sendOtp(eq(email), eq(VerificationPurpose.SIGNUP), otpCaptor.capture());
        assertThat(otpCaptor.getValue().value()).matches("^[0-9]{6}$");
    }

    @Test
    void rejectsSignupOtpWhenDeletedWithin30Days() {
        EmailAddress email = EmailAddress.of("deleted@example.com");
        given(loadUserPort.existsRecentlyDeletedByEmail(eq(email), any(Instant.class))).willReturn(true);

        assertThatThrownBy(() -> service.sendOtp(new SendOtpCommand(email, VerificationPurpose.SIGNUP)))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.ACCOUNT_DELETED);

        verify(mailSenderPort, never()).sendOtp(any(), any(), any());
    }

    @Test
    void rejectsSignupOtpWhenEmailAlreadyRegistered() {
        EmailAddress email = EmailAddress.of("exists@example.com");
        given(loadUserPort.existsRecentlyDeletedByEmail(eq(email), any(Instant.class))).willReturn(false);
        given(loadUserPort.existsNonDeletedByEmail(email)).willReturn(true);

        assertThatThrownBy(() -> service.sendOtp(new SendOtpCommand(email, VerificationPurpose.SIGNUP)))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.DUPLICATE_LOGIN_ID);

        verify(mailSenderPort, never()).sendOtp(any(), any(), any());
    }

    @Test
    void throwsUserNotFoundForFindIdOrResetPasswordWhenEmailMissing() {
        EmailAddress email = EmailAddress.of("missing@example.com");
        given(loadUserPort.existsNonDeletedByEmail(email)).willReturn(false);

        assertThatThrownBy(() -> service.sendOtp(new SendOtpCommand(email, VerificationPurpose.FIND_ID)))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.USER_NOT_FOUND);

        assertThatThrownBy(() -> service.sendOtp(new SendOtpCommand(email, VerificationPurpose.RESET_PASSWORD)))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.USER_NOT_FOUND);
    }

    @Test
    void cancelsOtpChallengeWhenSmtpSendingFails() {
        EmailAddress email = EmailAddress.of("user@example.com");
        given(loadUserPort.existsNonDeletedByEmail(email)).willReturn(true);
        doThrow(new BusinessException(AuthErrorCode.VERIFICATION_UNAVAILABLE))
            .when(mailSenderPort).sendOtp(eq(email), eq(VerificationPurpose.RESET_PASSWORD), any(OtpCode.class));

        assertThatThrownBy(() -> service.sendOtp(new SendOtpCommand(email, VerificationPurpose.RESET_PASSWORD)))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.VERIFICATION_UNAVAILABLE);

        verify(emailVerificationPort).cancelUnsentChallenge(
            eq(email), eq(VerificationPurpose.RESET_PASSWORD), any(String.class)
        );
    }

    @Test
    void verifiesOtpAndReturnsProofWithTwoMinuteExpiry() {
        EmailAddress email = EmailAddress.of("user@example.com");
        OtpCode code = OtpCode.of("123456");
        given(emailVerificationPort.verifyOtpAndIssueProof(
            email, VerificationPurpose.SIGNUP, code, Duration.ofMinutes(2)
        )).willReturn("proof-token-xyz");

        VerifyOtpResult result = service.verifyOtp(new VerifyOtpCommand(email, code, VerificationPurpose.SIGNUP));

        assertThat(result.proofToken()).isEqualTo("proof-token-xyz");
        assertThat(result.expiresInSeconds()).isEqualTo(120L);
    }
}
