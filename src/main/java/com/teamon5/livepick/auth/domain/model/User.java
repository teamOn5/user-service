package com.teamon5.livepick.auth.domain.model;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import java.time.Instant;
import java.util.Objects;

/**
 * 인증 도메인 사용자 엔티티 (순수 Java)
 */
public class User {

    private final Long id;
    private final String userUuid;
    private final String loginId;
    private String activeLoginId;
    private final EmailAddress email;
    private String passwordHash;
    private final String nickname;
    private final LoginType loginType;
    private final UserRole role;
    private UserStatus status;
    private final Instant createdAt;
    private Instant updatedAt;
    private Instant deletedAt;

    private User(
        Long id,
        String userUuid,
        String loginId,
        String activeLoginId,
        EmailAddress email,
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
        this.userUuid = requireNonBlank(userUuid, "userUuid");
        this.loginId = loginId;
        this.activeLoginId = activeLoginId;
        this.email = Objects.requireNonNull(email, "email must not be null");
        this.passwordHash = passwordHash;
        this.nickname = nickname;
        this.loginType = Objects.requireNonNull(loginType, "loginType must not be null");
        this.role = Objects.requireNonNull(role, "role must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        this.deletedAt = deletedAt;
    }

    public static User registerGeneral(
        String userUuid,
        String loginId,
        EmailAddress email,
        String passwordHash,
        String nickname,
        UserRole role,
        Instant now
    ) {
        String normalizedLoginId = requireNonBlank(loginId, "loginId").trim();
        requireNonBlank(passwordHash, "passwordHash");
        return new User(
            null,
            userUuid,
            normalizedLoginId,
            normalizedLoginId,
            email,
            passwordHash,
            nickname,
            LoginType.GENERAL,
            role,
            UserStatus.ACTIVE,
            now,
            now,
            null
        );
    }

    public static User registerSocial(
        String userUuid,
        EmailAddress email,
        String nickname,
        UserRole role,
        Instant now
    ) {
        return new User(
            null,
            userUuid,
            null,
            null,
            email,
            null,
            nickname,
            LoginType.SOCIAL,
            role,
            UserStatus.ACTIVE,
            now,
            now,
            null
        );
    }

    public static User reconstitute(
        Long id,
        String userUuid,
        String loginId,
        String activeLoginId,
        EmailAddress email,
        String passwordHash,
        String nickname,
        LoginType loginType,
        UserRole role,
        UserStatus status,
        Instant createdAt,
        Instant updatedAt,
        Instant deletedAt
    ) {
        return new User(
            id, userUuid, loginId, activeLoginId, email, passwordHash,
            nickname, loginType, role, status, createdAt, updatedAt, deletedAt
        );
    }

    public void validateLoginable() {
        if (status == UserStatus.DELETED) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_DELETED);
        }
        if (status == UserStatus.SUSPENDED) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_SUSPENDED);
        }
    }

    public void softDelete(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (status == UserStatus.DELETED) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_DELETED);
        }
        this.status = UserStatus.DELETED;
        this.activeLoginId = null;
        this.deletedAt = now;
        this.updatedAt = now;
    }

    public void changePasswordHash(String newPasswordHash, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (status == UserStatus.DELETED) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_DELETED);
        }
        this.passwordHash = requireNonBlank(newPasswordHash, "newPasswordHash");
        this.updatedAt = now;
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(AuthErrorCode.VALIDATION_ERROR, fieldName + " must not be blank");
        }
        return value;
    }

    public Long getId() { return id; }
    public String getUserUuid() { return userUuid; }
    public String getLoginId() { return loginId; }
    public String getActiveLoginId() { return activeLoginId; }
    public EmailAddress getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getNickname() { return nickname; }
    public LoginType getLoginType() { return loginType; }
    public UserRole getRole() { return role; }
    public UserStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getDeletedAt() { return deletedAt; }
}
