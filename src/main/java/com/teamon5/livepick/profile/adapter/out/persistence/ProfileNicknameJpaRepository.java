package com.teamon5.livepick.profile.adapter.out.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfileNicknameJpaRepository extends JpaRepository<ProfileNicknameJpaEntity, String> {

    Optional<ProfileNicknameJpaEntity> findByAccountUuid(String accountUuid);

    boolean existsByNicknameAndAccountUuidNot(String nickname, String accountUuid);
}
