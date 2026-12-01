package com.teamon5.livepick.auth.adapter.out.persistence;

import com.teamon5.livepick.auth.application.port.out.LoadUserPort;
import com.teamon5.livepick.auth.application.port.out.SaveUserPort;
import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.model.User;
import com.teamon5.livepick.auth.domain.model.UserStatus;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

/**
 * MySQL JPA 기반 사용자 조회·저장 영속성 어댑터
 */
@Repository
@RequiredArgsConstructor
public class UserPersistenceAdapter implements LoadUserPort, SaveUserPort {

    private static final String ACTIVE_LOGIN_ID_CONSTRAINT = "uk_users_active_login_id";

    private final UserJpaRepository userJpaRepository;

    @Override
    public Optional<User> findByUserUuid(String userUuid) {
        return userJpaRepository.findByUserUuid(userUuid).map(UserJpaEntity::toDomain);
    }

    @Override
    public Optional<User> findByActiveLoginId(String loginId) {
        return userJpaRepository.findByActiveLoginId(loginId).map(UserJpaEntity::toDomain);
    }

    @Override
    public Optional<User> findActiveByEmail(EmailAddress email) {
        return userJpaRepository.findByEmailAndStatus(email.value(), UserStatus.ACTIVE)
            .map(UserJpaEntity::toDomain);
    }

    @Override
    public boolean existsByActiveLoginId(String loginId) {
        return userJpaRepository.existsByActiveLoginId(loginId);
    }

    @Override
    public boolean existsActiveByEmail(EmailAddress email) {
        return userJpaRepository.existsByActiveEmail(email.value());
    }

    @Override
    public boolean existsDeletedByEmailSince(EmailAddress email, Instant since) {
        return userJpaRepository.existsByEmailAndStatusAndDeletedAtAfter(
            email.value(), UserStatus.DELETED, since
        );
    }

    @Override
    public boolean existsNonDeletedByEmail(EmailAddress email) {
        return userJpaRepository.existsByEmailAndStatusNot(email.value(), UserStatus.DELETED);
    }

    @Override
    public boolean existsRecentlyDeletedByEmail(EmailAddress email, Instant since) {
        return userJpaRepository.existsByEmailAndStatusAndDeletedAtAfter(
            email.value(), UserStatus.DELETED, since
        );
    }

    @Override
    public User save(User user) {
        try {
            return userJpaRepository.saveAndFlush(UserJpaEntity.fromDomain(user)).toDomain();
        } catch (DataIntegrityViolationException ex) {
            if (isActiveLoginIdConstraintViolation(ex) || isActiveEmailConstraintViolation(ex)) {
                throw new BusinessException(AuthErrorCode.DUPLICATE_LOGIN_ID);
            }
            throw ex;
        }
    }

    private static boolean isActiveEmailConstraintViolation(Throwable ex) {
        return containsConstraint(ex, "uk_users_active_email");
    }

    private static boolean containsConstraint(Throwable ex, String constraint) {
        for (Throwable current = ex; current != null; current = current.getCause()) {
            if (current instanceof ConstraintViolationException cve
                && cve.getConstraintName() != null
                && cve.getConstraintName().toLowerCase(Locale.ROOT).contains(constraint)) {
                return true;
            }
            if (current.getMessage() != null
                && current.getMessage().toLowerCase(Locale.ROOT).contains(constraint)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isActiveLoginIdConstraintViolation(Throwable ex) {
        for (Throwable current = ex; current != null; current = current.getCause()) {
            if (current instanceof ConstraintViolationException cve
                && cve.getConstraintName() != null
                && cve.getConstraintName().toLowerCase(Locale.ROOT).contains(ACTIVE_LOGIN_ID_CONSTRAINT)) {
                return true;
            }
            if (current.getMessage() != null
                && current.getMessage().toLowerCase(Locale.ROOT).contains(ACTIVE_LOGIN_ID_CONSTRAINT)) {
                return true;
            }
        }
        return false;
    }
}
