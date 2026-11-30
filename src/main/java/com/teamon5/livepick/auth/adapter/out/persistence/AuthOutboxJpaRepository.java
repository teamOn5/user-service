package com.teamon5.livepick.auth.adapter.out.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * auth_outbox 테이블 Spring Data JPA 리포지토리
 */
public interface AuthOutboxJpaRepository extends JpaRepository<AuthOutboxJpaEntity, Long> {

    List<AuthOutboxJpaEntity> findTop100ByPublishedFalseOrderByCreatedAtAsc();
}
