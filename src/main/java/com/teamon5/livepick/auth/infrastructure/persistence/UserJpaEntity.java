package com.teamon5.livepick.auth.infrastructure.persistence;

import com.teamon5.livepick.auth.domain.model.LoginType;
import com.teamon5.livepick.auth.domain.model.User;
import com.teamon5.livepick.auth.domain.model.UserRole;
import com.teamon5.livepick.auth.domain.model.UserStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Infrastructure 계층 전용 JPA 엔티티 (users 테이블 매핑)
 */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_uuid", nullable = false, unique = true, length = 36)
    private String userUuid;

    @Column(name = "login_id", nullable = false, length = 255)
    private String loginId;

    @Column(name = "active_login_id", unique = true, length = 255)
    private String activeLoginId;

    @Column(name = "password", nullable = false, length = 200)
    private String passwordHash;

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
    private LocalDateTime createdAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    private UserJpaEntity(
        Long id,
        String userUuid,
        String loginId,
        String activeLoginId,
        String passwordHash,
        LoginType loginType,
        UserRole role,
        UserStatus status,
        LocalDateTime createdAt,
        LocalDateTime deletedAt
    ) {
        this.id = id;
        this.userUuid = userUuid;
        this.loginId = loginId;
        this.activeLoginId = activeLoginId;
        this.passwordHash = passwordHash;
        this.loginType = loginType;
        this.role = role;
        this.status = status;
        this.createdAt = createdAt;
        this.deletedAt = deletedAt;
    }

    public static UserJpaEntity fromDomain(User user) {
        return new UserJpaEntity(
            user.getId(),
            user.getUserUuid(),
            user.getLoginId(),
            user.getActiveLoginId(),
            user.getPasswordHash(),
            user.getLoginType(),
            user.getRole(),
            user.getStatus(),
            user.getCreatedAt(),
            user.getDeletedAt()
        );
    }

    public User toDomain() {
        return User.reconstitute(
            this.id,
            this.userUuid,
            this.loginId,
            this.activeLoginId,
            this.passwordHash,
            this.loginType,
            this.role,
            this.status,
            this.createdAt,
            this.deletedAt
        );
    }
}
