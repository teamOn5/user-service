package com.teamon5.livepick.auth.adapter.out.persistence;

import com.teamon5.livepick.auth.application.port.out.LoadUserPort;
import com.teamon5.livepick.auth.application.port.out.SaveUserPort;
import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.model.User;
import com.teamon5.livepick.auth.domain.model.UserStatus;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

/**
 * MySQL JPA 기반 사용자 조회·저장 영속성 어댑터
 */
@Repository
@RequiredArgsConstructor
public class UserPersistenceAdapter implements LoadUserPort, SaveUserPort {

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
        return userJpaRepository.existsByEmailAndStatus(email.value(), UserStatus.ACTIVE);
    }

    @Override
    public User save(User user) {
        try {
            return userJpaRepository.saveAndFlush(UserJpaEntity.fromDomain(user)).toDomain();
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(AuthErrorCode.DUPLICATE_LOGIN_ID);
        }
    }
}
