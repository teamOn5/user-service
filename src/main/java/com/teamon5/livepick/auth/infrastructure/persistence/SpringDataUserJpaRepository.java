package com.teamon5.livepick.auth.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataUserJpaRepository extends JpaRepository<UserJpaEntity, Long> {

    Optional<UserJpaEntity> findByActiveLoginId(String activeLoginId);

    Optional<UserJpaEntity> findByUserUuid(String userUuid);

    boolean existsByActiveLoginId(String activeLoginId);
}
