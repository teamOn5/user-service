package com.teamon5.livepick.auth.application.port.out;

import com.teamon5.livepick.auth.domain.model.User;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import java.time.Instant;
import java.util.Optional;

/**
 * 사용자 조회 아웃바운드 포트
 */
public interface LoadUserPort {

    Optional<User> findByUserUuid(String userUuid);

    Optional<User> findByActiveLoginId(String loginId);

    Optional<User> findActiveByEmail(EmailAddress email);

    boolean existsByActiveLoginId(String loginId);

    boolean existsActiveByEmail(EmailAddress email);

    boolean existsDeletedByEmailSince(EmailAddress email, Instant since);

    boolean existsNonDeletedByEmail(EmailAddress email);

    boolean existsRecentlyDeletedByEmail(EmailAddress email, Instant since);
}
