package com.teamon5.livepick.profile.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import org.springframework.data.domain.Persistable;

@Entity
@Table(
        name = "profile_nicknames",
        uniqueConstraints = @UniqueConstraint(name = "uk_profile_nicknames_account_uuid", columnNames = "account_uuid")
)
public class ProfileNicknameJpaEntity implements Persistable<String> {

    @Id
    @Column(name = "nickname", length = 20)
    private String nickname;

    @Column(name = "account_uuid", nullable = false, length = 36)
    private String accountUuid;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    // 키를 직접 넣는 엔티티라 merge 로 가면 다른 계정의 행을 덮어쓴다. 새 행은 항상 INSERT 로 보낸다.
    @Transient
    private boolean fresh = true;

    protected ProfileNicknameJpaEntity() {
    }

    public static ProfileNicknameJpaEntity create(String nickname, String accountUuid, Instant createdAt) {
        ProfileNicknameJpaEntity entity = new ProfileNicknameJpaEntity();
        entity.nickname = nickname;
        entity.accountUuid = accountUuid;
        entity.createdAt = createdAt;
        return entity;
    }

    @PostLoad
    @PostPersist
    void markStored() {
        this.fresh = false;
    }

    @Override
    public String getId() {
        return nickname;
    }

    @Override
    public boolean isNew() {
        return fresh;
    }

    public String getNickname() {
        return nickname;
    }

    public String getAccountUuid() {
        return accountUuid;
    }
}
