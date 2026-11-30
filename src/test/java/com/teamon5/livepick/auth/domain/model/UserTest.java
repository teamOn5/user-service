package com.teamon5.livepick.auth.domain.model;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.AuthException;
import com.teamon5.livepick.auth.infrastructure.persistence.UserJpaEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    @DisplayName("일반 구매회원 및 판매자 회원가입 시 즉시 ACTIVE 상태, UUID, activeLoginId가 설정된다")
    void createGeneral_isActiveWithUuidAndActiveLoginId() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 30, 9, 45);
        User member = User.createGeneral("user@livepick.site", "encoded", UserRole.MEMBER, now);
        User seller = User.createGeneral("seller@livepick.site", "encoded", UserRole.SELLER, now);

        assertNotNull(member.getUserUuid());
        assertEquals(36, member.getUserUuid().length());
        assertEquals("user@livepick.site", member.getActiveLoginId());
        assertEquals(LoginType.GENERAL, member.getLoginType());
        assertEquals(UserRole.MEMBER, member.getRole());
        assertEquals(UserStatus.ACTIVE, member.getStatus());
        assertFalse(member.isDeleted());

        assertEquals(UserRole.SELLER, seller.getRole());
        assertEquals(UserStatus.ACTIVE, seller.getStatus());
        assertDoesNotThrow(seller::validateLoginable);
    }

    @Test
    @DisplayName("계정 소프트 딜리트 시 DELETED, deletedAt 기록 및 activeLoginId=null(재가입 허용) 처리된다")
    void softDelete_clearsActiveLoginIdAndBlocksLogin() {
        LocalDateTime created = LocalDateTime.of(2026, 11, 30, 9, 0);
        LocalDateTime deleted = LocalDateTime.of(2026, 11, 30, 9, 45);
        User user = User.createGeneral("user@livepick.site", "encoded", UserRole.MEMBER, created);

        user.softDelete(deleted);

        assertTrue(user.isDeleted());
        assertEquals(UserStatus.DELETED, user.getStatus());
        assertEquals(deleted, user.getDeletedAt());
        assertEquals("user@livepick.site", user.getLoginId());
        assertNull(user.getActiveLoginId());

        AuthException loginEx = assertThrows(AuthException.class, user::validateLoginable);
        assertEquals(AuthErrorCode.ACCOUNT_DELETED, loginEx.getErrorCode());

        AuthException reDeleteEx = assertThrows(AuthException.class, () -> user.softDelete(deleted));
        assertEquals(AuthErrorCode.ACCOUNT_DELETED, reDeleteEx.getErrorCode());
    }

    @Test
    @DisplayName("비밀번호 정책 검증: 10~20자, 공백 불가, 3종 이상 조합 통과 / 미만·공백 시 예외")
    void validateRawPasswordPolicy_checksLengthComplexityAndWhitespace() {
        assertDoesNotThrow(() -> User.validateRawPasswordPolicy("LivePick2026!"));
        assertThrows(AuthException.class, () -> User.validateRawPasswordPolicy("short1!"));
        assertThrows(AuthException.class, () -> User.validateRawPasswordPolicy("onlylowercaseletters"));
        assertThrows(AuthException.class, () -> User.validateRawPasswordPolicy("Abcdef 1234"));
    }

    @Test
    @DisplayName("소셜 회원가입 시 SOCIAL 유형과 ACTIVE 상태로 생성된다")
    void createSocial_isActiveSocialUser() {
        User social = User.createSocial("kakao_12345", UserRole.MEMBER, LocalDateTime.now());

        assertEquals(LoginType.SOCIAL, social.getLoginType());
        assertEquals(UserStatus.ACTIVE, social.getStatus());
        assertEquals("kakao_12345", social.getActiveLoginId());
        assertEquals("", social.getPasswordHash());
        assertDoesNotThrow(social::validateLoginable);
    }

    @Test
    @DisplayName("정지(SUSPENDED) 계정은 로그인 시 ACCOUNT_SUSPENDED 예외가 발생한다")
    void suspend_blocksLogin() {
        User user = User.createGeneral("user@livepick.site", "encoded", UserRole.MEMBER, LocalDateTime.now());
        user.suspend();

        AuthException ex = assertThrows(AuthException.class, user::validateLoginable);
        assertEquals(AuthErrorCode.ACCOUNT_SUSPENDED, ex.getErrorCode());
    }

    @Test
    @DisplayName("비밀번호 변경은 활성 계정에서만 가능하며 탈퇴 계정은 차단된다")
    void changePassword_updatesActiveAndBlocksDeleted() {
        User user = User.createGeneral("user@livepick.site", "oldEncoded", UserRole.MEMBER, LocalDateTime.now());
        user.changePassword("newEncoded");
        assertEquals("newEncoded", user.getPasswordHash());

        user.softDelete(LocalDateTime.now());
        AuthException ex = assertThrows(AuthException.class, () -> user.changePassword("anotherEncoded"));
        assertEquals(AuthErrorCode.ACCOUNT_DELETED, ex.getErrorCode());
    }

    @Test
    @DisplayName("User <-> UserJpaEntity 변환 시 도메인 필드가 손실 없이 매핑된다")
    void jpaEntityRoundTrip_preservesAllFields() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 30, 9, 45);
        User domain = User.createGeneral("user@livepick.site", "encoded", UserRole.MANAGER, now);

        UserJpaEntity entity = UserJpaEntity.fromDomain(domain);
        User restored = entity.toDomain();

        assertEquals(domain.getUserUuid(), restored.getUserUuid());
        assertEquals(domain.getLoginId(), restored.getLoginId());
        assertEquals(domain.getActiveLoginId(), restored.getActiveLoginId());
        assertEquals(domain.getPasswordHash(), restored.getPasswordHash());
        assertEquals(domain.getLoginType(), restored.getLoginType());
        assertEquals(domain.getRole(), restored.getRole());
        assertEquals(domain.getStatus(), restored.getStatus());
        assertEquals(domain.getCreatedAt(), restored.getCreatedAt());
    }
}
