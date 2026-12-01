package com.teamon5.livepick.auth.application.service;

import com.teamon5.livepick.auth.application.port.in.SignUpUseCase;
import com.teamon5.livepick.auth.application.port.out.AuthOutboxPort;
import com.teamon5.livepick.auth.application.port.out.EmailVerificationPort;
import com.teamon5.livepick.auth.application.port.out.LoadUserPort;
import com.teamon5.livepick.auth.application.port.out.PasswordEncoderPort;
import com.teamon5.livepick.auth.application.port.out.SaveUserPort;
import com.teamon5.livepick.auth.domain.event.UserSignedUpEvent;
import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.model.User;
import com.teamon5.livepick.auth.domain.model.UserRole;
import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class SignUpService implements SignUpUseCase {

    private static final Logger log = LoggerFactory.getLogger(SignUpService.class);
    private static final Duration DELETED_EMAIL_COOLDOWN = Duration.ofDays(30);

    private final LoadUserPort loadUserPort;
    private final SaveUserPort saveUserPort;
    private final PasswordEncoderPort passwordEncoderPort;
    private final EmailVerificationPort emailVerificationPort;
    private final AuthOutboxPort authOutboxPort;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public SignUpService(
        LoadUserPort loadUserPort,
        SaveUserPort saveUserPort,
        PasswordEncoderPort passwordEncoderPort,
        EmailVerificationPort emailVerificationPort,
        AuthOutboxPort authOutboxPort,
        PlatformTransactionManager transactionManager
    ) {
        this.loadUserPort = loadUserPort;
        this.saveUserPort = saveUserPort;
        this.passwordEncoderPort = passwordEncoderPort;
        this.emailVerificationPort = emailVerificationPort;
        this.authOutboxPort = authOutboxPort;
        this.clock = Clock.systemUTC();
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public Result signUp(Command command) {
        if (command.role() == UserRole.MANAGER) {
            throw new BusinessException(AuthErrorCode.VALIDATION_ERROR);
        }
        try {
            return transactionTemplate.execute(status -> signUpInTransaction(command));
        } catch (BusinessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new BusinessException(AuthErrorCode.SIGNUP_RETRYABLE);
        }
    }

    private Result signUpInTransaction(Command command) {
        Instant now = clock.instant();
        try {
            if (loadUserPort.existsActiveByEmail(command.email())) {
                throw new BusinessException(AuthErrorCode.DUPLICATE_LOGIN_ID);
            }
            if (loadUserPort.existsDeletedByEmailSince(command.email(), now.minus(DELETED_EMAIL_COOLDOWN))) {
                throw new BusinessException(AuthErrorCode.ACCOUNT_DELETED);
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new BusinessException(AuthErrorCode.SIGNUP_RETRYABLE);
        }

        Instant proofExpiresAt;
        try {
            proofExpiresAt = emailVerificationPort.consumeProofAndGetExpiresAt(
                command.email(), VerificationPurpose.SIGNUP, command.signupProofToken()
            );
        } catch (RuntimeException ex) {
            throw new BusinessException(AuthErrorCode.SIGNUP_RETRYABLE);
        }
        if (proofExpiresAt == null) {
            throw new BusinessException(AuthErrorCode.INVALID_SIGNUP_PROOF);
        }
        registerProofRestore(command, proofExpiresAt);

        try {
            if (loadUserPort.existsByActiveLoginId(command.loginId().trim())) {
                throw new BusinessException(AuthErrorCode.DUPLICATE_LOGIN_ID);
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new BusinessException(AuthErrorCode.SIGNUP_RETRYABLE);
        }

        try {
            String passwordHash = passwordEncoderPort.encode(command.password());
            User user = User.registerGeneral(
                UUID.randomUUID().toString(),
                command.loginId(),
                command.email(),
                passwordHash,
                command.nickname(),
                command.role(),
                now
            );
            User saved = saveUserPort.save(user);
            authOutboxPort.saveSignedUp(new UserSignedUpEvent(
                UUID.randomUUID().toString(),
                saved.getUserUuid(),
                saved.getEmail().value(),
                saved.getRole().name(),
                saved.getStatus().name(),
                saved.getCreatedAt()
            ));
            return new Result(
                saved.getUserUuid(),
                saved.getLoginId(),
                saved.getEmail().value(),
                saved.getRole()
            );
        } catch (BusinessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new BusinessException(AuthErrorCode.SIGNUP_RETRYABLE);
        }
    }

    private void registerProofRestore(Command command, Instant proofExpiresAt) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            restoreProof(command, proofExpiresAt);
            throw new BusinessException(AuthErrorCode.SIGNUP_RETRYABLE);
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_ROLLED_BACK) {
                    return;
                }
                restoreProof(command, proofExpiresAt);
            }
        });
    }

    private void restoreProof(Command command, Instant proofExpiresAt) {
        try {
            emailVerificationPort.restoreProofUntil(
                command.email(), VerificationPurpose.SIGNUP, command.signupProofToken(), proofExpiresAt
            );
        } catch (RuntimeException ex) {
            log.error("Failed to restore signup proof after transaction rollback");
        }
    }
}
