package com.teamon5.livepick.profile.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;

// 구매자·판매자 프로필 테이블은 컬럼이 같다.
@MappedSuperclass
public abstract class ProfileColumns {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_uuid", nullable = false, length = 36, updatable = false)
    private String accountUuid;

    @Column(name = "nickname", nullable = false, length = 20)
    private String nickname;

    @Column(name = "display_name", nullable = false, length = 50)
    private String displayName;

    @Column(name = "image_ref", length = 255)
    private String imageRef;

    @Column(name = "contact", length = 100)
    private String contact;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProfileColumns() {
    }

    protected void init(String accountUuid, Instant createdAt) {
        this.accountUuid = accountUuid;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    protected void copyFrom(ProfileColumns other) {
        this.accountUuid = other.accountUuid;
        this.nickname = other.nickname;
        this.displayName = other.displayName;
        this.imageRef = other.imageRef;
        this.contact = other.contact;
        this.createdAt = other.createdAt;
        this.updatedAt = other.updatedAt;
    }

    public void apply(
            String nickname,
            String displayName,
            String imageRef,
            String contact,
            Instant updatedAt
    ) {
        this.nickname = nickname;
        this.displayName = displayName;
        this.imageRef = imageRef;
        this.contact = contact;
        this.updatedAt = updatedAt;
    }

    public String getAccountUuid() {
        return accountUuid;
    }

    public String getNickname() {
        return nickname;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getImageRef() {
        return imageRef;
    }

    public String getContact() {
        return contact;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
