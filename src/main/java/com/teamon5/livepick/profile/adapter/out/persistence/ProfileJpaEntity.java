package com.teamon5.livepick.profile.adapter.out.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(
        name = "user_profiles",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_user_profiles_account_uuid", columnNames = "account_uuid"),
                @UniqueConstraint(name = "uk_user_profiles_nickname", columnNames = "nickname")
        }
)
public class ProfileJpaEntity extends ProfileColumns {

    protected ProfileJpaEntity() {
    }

    public static ProfileJpaEntity create(String accountUuid, Instant createdAt) {
        ProfileJpaEntity entity = new ProfileJpaEntity();
        entity.init(accountUuid, createdAt);
        return entity;
    }
}
