package com.teamon5.livepick.auth.application.service;

import com.teamon5.livepick.auth.application.port.in.SignUpUseCase.Command;
import com.teamon5.livepick.auth.application.port.out.AuthOutboxPort;
import com.teamon5.livepick.auth.application.port.out.EmailVerificationPort;
import com.teamon5.livepick.auth.application.port.out.LoadUserPort;
import com.teamon5.livepick.auth.application.port.out.PasswordEncoderPort;
import com.teamon5.livepick.auth.application.port.out.SaveUserPort;
import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.model.UserRole;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.RawPassword;
import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SignUpServiceTest {

    @Mock
    private LoadUserPort loadUserPort;

    @Mock
    private SaveUserPort saveUserPort;

    @Mock
    private PasswordEncoderPort passwordEncoderPort;

    @Mock
    private EmailVerificationPort emailVerificationPort;

    @Mock
    private AuthOutboxPort authOutboxPort;

    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private SignUpService signUpService;

    @Test
    void rejectsManagerRoleBeforeStartingSelfSignup() {
        Command command = new Command(
            "new-user",
            EmailAddress.of("new-user@example.com"),
            RawPassword.of("Valid!Password123"),
            "New User",
            UserRole.MANAGER,
            "proof-token"
        );

        assertThatThrownBy(() -> signUpService.signUp(command))
            .isInstanceOf(BusinessException.class)
            .extracting(ex -> ((BusinessException) ex).getErrorCode())
            .isEqualTo(AuthErrorCode.VALIDATION_ERROR);

        verifyNoInteractions(
            loadUserPort,
            saveUserPort,
            passwordEncoderPort,
            emailVerificationPort,
            authOutboxPort,
            transactionManager
        );
    }

    @Test
    void validatesSignupProofBeforeCheckingEmailState() {
        EmailAddress email = EmailAddress.of("new-user@example.com");
        Command command = new Command(
            "new-user",
            email,
            RawPassword.of("Valid!Password123"),
            "New User",
            UserRole.MEMBER,
            "invalid-proof"
        );
        given(transactionManager.getTransaction(any())).willReturn(new SimpleTransactionStatus());
        given(emailVerificationPort.consumeProofAndGetExpiresAt(
            email, VerificationPurpose.SIGNUP, "invalid-proof"
        )).willReturn(null);

        assertThatThrownBy(() -> signUpService.signUp(command))
            .isInstanceOf(BusinessException.class)
            .extracting(ex -> ((BusinessException) ex).getErrorCode())
            .isEqualTo(AuthErrorCode.INVALID_SIGNUP_PROOF);

        verifyNoInteractions(loadUserPort, saveUserPort, passwordEncoderPort, authOutboxPort);
    }
}
