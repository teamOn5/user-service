package com.teamon5.livepick.auth.adapter.out.persistence;

import com.teamon5.livepick.auth.domain.model.LoginType;
import com.teamon5.livepick.auth.domain.model.User;
import com.teamon5.livepick.auth.domain.model.UserRole;
import com.teamon5.livepick.auth.domain.model.UserStatus;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * users 테이블 JPA 엔티티
 */
@Entity
@Table(
    name = "users",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_users_user_uuid", columnNames = "user_uuid"),
        @UniqueConstraint(name = "uk_users_active_login_id", columnNames = "active_login_id"),
        @UniqueConstraint(name = "uk_users_active_email", columnNames = "active_email")
    },
    indexes = {
        @Index(name = "idx_users_email_status", columnList = "email, status")
    }
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_uuid", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String userUuid;

    @Column(name = "login_id", length = 50)
    private String loginId;

    @Column(name = "active_login_id", length = 50)
    private String activeLoginId;

    @Column(name = "email", nullable = false, length = 254)
    private String email;

    @Column(name = "active_email", length = 254)
    private String activeEmail;

    @Column(name = "password_hash", length = 100)
    private String passwordHash;

    @Column(name = "nickname", length = 50)
    private String nickname;

    @Enumerated(EnumType.STRING)
    @Column(name = "login_type", nullable = false, length = 20)
    private LoginType loginType;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private UserStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    private UserJpaEntity(
        Long id,
        String userUuid,
        String loginId,
        String activeLoginId,
        String email,
        String activeEmail,
        String passwordHash,
        String nickname,
        LoginType loginType,
        UserRole role,
        UserStatus status,
        Instant createdAt,
        Instant updatedAt,
        Instant deletedAt
    ) {
        this.id = id;
        this.userUuid = userUuid;
        this.loginId = loginId;
        this.activeLoginId = activeLoginId;
        this.email = email;
        this.activeEmail = activeEmail;
        this.passwordHash = passwordHash;
        this.nickname = nickname;
        this.loginType = loginType;
        this.role = role;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.deletedAt = deletedAt;
    }

    public static UserJpaEntity fromDomain(User user) {
        return new UserJpaEntity(
            user.getId(),
            user.getUserUuid(),
            user.getLoginId(),
            user.getActiveLoginId(),
            user.getEmail().value(),
            user.getStatus() == UserStatus.ACTIVE ? user.getEmail().value() : null,
            user.getPasswordHash(),
            user.getNickname(),
            user.getLoginType(),
            user.getRole(),
            user.getStatus(),
            user.getCreatedAt(),
            user.getUpdatedAt(),
            user.getDeletedAt()
        );
    }

    public User toDomain() {
        return User.reconstitute(
            id,
            userUuid,
            loginId,
            activeLoginId,
            EmailAddress.of(email),
            passwordHash,
            nickname,
            loginType,
            role,
            status,
            createdAt,
            updatedAt,
            deletedAt
        );
    }
}
