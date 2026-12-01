package com.teamon5.livepick.auth.adapter.out.persistence;

import com.teamon5.livepick.auth.domain.model.UserStatus;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * users 테이블 Spring Data JPA 리포지토리
 */
public interface UserJpaRepository extends JpaRepository<UserJpaEntity, Long> {

    Optional<UserJpaEntity> findByUserUuid(String userUuid);

    Optional<UserJpaEntity> findByActiveLoginId(String activeLoginId);

    Optional<UserJpaEntity> findByEmailAndStatus(String email, UserStatus status);

    boolean existsByActiveLoginId(String activeLoginId);

    boolean existsByEmailAndStatus(String email, UserStatus status);

    boolean existsByEmailAndStatusNot(String email, UserStatus status);

    boolean existsByEmailAndStatusAndDeletedAtAfter(String email, UserStatus status, Instant since);

    boolean existsByActiveEmail(String activeEmail);
}
