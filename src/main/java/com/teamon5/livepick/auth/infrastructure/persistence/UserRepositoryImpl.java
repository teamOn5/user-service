package com.teamon5.livepick.auth.infrastructure.persistence;

import com.teamon5.livepick.auth.application.repository.UserRepository;
import com.teamon5.livepick.auth.domain.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Application UserRepository 인터페이스의 JPA 구현체 (Infrastructure 계층)
 */
@Repository
@RequiredArgsConstructor
public class UserRepositoryImpl implements UserRepository {

    private final SpringDataUserJpaRepository jpaRepository;

    @Override
    public User save(User user) {
        UserJpaEntity saved = jpaRepository.save(UserJpaEntity.fromDomain(user));
        return saved.toDomain();
    }

    @Override
    public Optional<User> findByActiveLoginId(String loginId) {
        return jpaRepository.findByActiveLoginId(loginId).map(UserJpaEntity::toDomain);
    }

    @Override
    public Optional<User> findByUserUuid(String userUuid) {
        return jpaRepository.findByUserUuid(userUuid).map(UserJpaEntity::toDomain);
    }

    @Override
    public boolean existsByActiveLoginId(String loginId) {
        return jpaRepository.existsByActiveLoginId(loginId);
    }
}
