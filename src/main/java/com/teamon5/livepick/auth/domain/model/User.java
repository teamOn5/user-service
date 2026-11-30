package com.teamon5.livepick.auth.domain.model;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.AuthException;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 순수 Java 인증 도메인 모델 (Spring / JPA 비의존).
 * activeLoginId는 활성 계정에만 loginId를 유지하고 탈퇴 시 NULL로 비워 재가입을 허용한다.
 */
public class User {

    private final Long id;
    private final String userUuid;
    private final String loginId;
    private String activeLoginId;
    private String passwordHash;
    private final LoginType loginType;
    private final UserRole role;
    private UserStatus status;
    private final LocalDateTime createdAt;
    private LocalDateTime deletedAt;

    private User(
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

    /**
     * 영속 계층에서 도메인 모델 복원용 팩토리
     */
    public static User reconstitute(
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
        return new User(id, userUuid, loginId, activeLoginId, passwordHash, loginType, role, status, createdAt, deletedAt);
    }

    /**
     * 일반 회원가입 계정 생성 (이메일 인증 완료 후 즉시 ACTIVE)
     */
    public static User createGeneral(String loginId, String encodedPassword, UserRole role, LocalDateTime now) {
        return new User(
            null,
            UUID.randomUUID().toString(),
            loginId,
            loginId,
            encodedPassword,
            LoginType.GENERAL,
            role,
            UserStatus.ACTIVE,
            now,
            null
        );
    }

    /**
     * 소셜 회원가입 계정 생성 (외부 OAuth)
     */
    public static User createSocial(String loginId, UserRole role, LocalDateTime now) {
        return new User(
            null,
            UUID.randomUUID().toString(),
            loginId,
            loginId,
            "",
            LoginType.SOCIAL,
            role,
            UserStatus.ACTIVE,
            now,
            null
        );
    }

    /**
     * 비밀번호 정책 검증: 10~20자, 공백 불가, 영문 대문자/소문자/숫자/특수문자 중 3종 이상 조합
     */
    public static void validateRawPasswordPolicy(String rawPassword) {
        if (rawPassword == null
            || rawPassword.length() < 10
            || rawPassword.length() > 20
            || rawPassword.chars().anyMatch(Character::isWhitespace)) {
            throw new AuthException(AuthErrorCode.INVALID_PASSWORD_POLICY);
        }
        int categories = 0;
        if (rawPassword.chars().anyMatch(Character::isUpperCase)) categories++;
        if (rawPassword.chars().anyMatch(Character::isLowerCase)) categories++;
        if (rawPassword.chars().anyMatch(Character::isDigit)) categories++;
        if (rawPassword.chars().anyMatch(ch -> !Character.isLetterOrDigit(ch))) categories++;

        if (categories < 3) {
            throw new AuthException(AuthErrorCode.INVALID_PASSWORD_POLICY);
        }
    }

    public void validateLoginable() {
        if (isDeleted()) {
            throw new AuthException(AuthErrorCode.ACCOUNT_DELETED);
        }
        if (this.status == UserStatus.SUSPENDED) {
            throw new AuthException(AuthErrorCode.ACCOUNT_SUSPENDED);
        }
    }

    public void changePassword(String newEncodedPassword) {
        if (isDeleted()) {
            throw new AuthException(AuthErrorCode.ACCOUNT_DELETED);
        }
        this.passwordHash = newEncodedPassword;
    }

    public void suspend() {
        if (isDeleted()) {
            throw new AuthException(AuthErrorCode.ACCOUNT_DELETED);
        }
        this.status = UserStatus.SUSPENDED;
    }

    /**
     * 소프트 딜리트: status=DELETED, deletedAt 기록, activeLoginId=NULL(재가입 허용)
     */
    public void softDelete(LocalDateTime now) {
        if (isDeleted()) {
            throw new AuthException(AuthErrorCode.ACCOUNT_DELETED);
        }
        this.status = UserStatus.DELETED;
        this.deletedAt = now;
        this.activeLoginId = null;
    }

    public boolean isDeleted() {
        return this.status == UserStatus.DELETED || this.deletedAt != null;
    }

    public Long getId() {
        return id;
    }

    public String getUserUuid() {
        return userUuid;
    }

    public String getLoginId() {
        return loginId;
    }

    public String getActiveLoginId() {
        return activeLoginId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public LoginType getLoginType() {
        return loginType;
    }

    public UserRole getRole() {
        return role;
    }

    public UserStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }
}
