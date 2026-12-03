package com.teamon5.livepick.profile.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
public class ProfileJpaEntity {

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

    @Column(name = "grade_label", length = 50)
    private String gradeLabel;

    @Column(name = "contact", length = 100)
    private String contact;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProfileJpaEntity() {
    }

    public static ProfileJpaEntity create(String accountUuid, Instant createdAt) {
        ProfileJpaEntity entity = new ProfileJpaEntity();
        entity.accountUuid = accountUuid;
        entity.createdAt = createdAt;
        entity.updatedAt = createdAt;
        return entity;
    }

    public void apply(
            String nickname,
            String displayName,
            String imageRef,
            String gradeLabel,
            String contact,
            Instant updatedAt
    ) {
        this.nickname = nickname;
        this.displayName = displayName;
        this.imageRef = imageRef;
        this.gradeLabel = gradeLabel;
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

    public String getGradeLabel() {
        return gradeLabel;
    }

    public String getContact() {
        return contact;
    }
}
