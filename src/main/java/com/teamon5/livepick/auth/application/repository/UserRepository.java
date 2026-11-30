package com.teamon5.livepick.auth.application.repository;

import com.teamon5.livepick.auth.domain.model.User;

import java.util.Optional;

/**
 * Application 계층이 의존하는 순수 추상 Repository 인터페이스 (JPA 구현체 비의존)
 */
public interface UserRepository {

    User save(User user);

    Optional<User> findByActiveLoginId(String loginId);

    Optional<User> findByUserUuid(String userUuid);

    boolean existsByActiveLoginId(String loginId);
}
