package com.teamon5.livepick.auth.domain.model;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import java.time.Instant;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTest {

    private static final Instant NOW = Instant.parse("2026-11-30T04:00:00Z");

    @Test
    void registerGeneralSetsActiveAndActiveLoginId() {
        User user = User.registerGeneral(
            "uuid-1", "livepick1", EmailAddress.of("user@example.com"),
            "$2a$10$hash", "닉네임", UserRole.MEMBER, NOW
        );

        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.getLoginType()).isEqualTo(LoginType.GENERAL);
        assertThat(user.getActiveLoginId()).isEqualTo("livepick1");
        assertThatCode(user::validateLoginable).doesNotThrowAnyException();
    }

    @Test
    void softDeleteClearsActiveLoginIdAndBlocksLogin() {
        User user = User.registerGeneral(
            "uuid-1", "livepick1", EmailAddress.of("user@example.com"),
            "$2a$10$hash", "닉네임", UserRole.MEMBER, NOW
        );
        Instant deletedAt = NOW.plusSeconds(60);

        user.softDelete(deletedAt);

        assertThat(user.getStatus()).isEqualTo(UserStatus.DELETED);
        assertThat(user.getActiveLoginId()).isNull();
        assertThat(user.getDeletedAt()).isEqualTo(deletedAt);
        assertThatThrownBy(user::validateLoginable)
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.ACCOUNT_DELETED);
        assertThatThrownBy(() -> user.softDelete(deletedAt))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.ACCOUNT_DELETED);
    }

    @Test
    void suspendedUserCannotLogin() {
        User suspended = User.reconstitute(
            1L, "uuid-2", "livepick2", "livepick2", EmailAddress.of("s@example.com"),
            "$2a$10$hash", "정지유저", LoginType.GENERAL, UserRole.SELLER,
            UserStatus.SUSPENDED, NOW, NOW, null
        );

        assertThatThrownBy(suspended::validateLoginable)
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.ACCOUNT_SUSPENDED);
    }

    @Test
    void registerSocialHasNoPasswordAndNoLoginId() {
        User social = User.registerSocial(
            "uuid-3", EmailAddress.of("social@example.com"), "소셜", UserRole.MEMBER, NOW
        );

        assertThat(social.getLoginType()).isEqualTo(LoginType.SOCIAL);
        assertThat(social.getLoginId()).isNull();
        assertThat(social.getActiveLoginId()).isNull();
        assertThat(social.getPasswordHash()).isNull();
    }

    @Test
    void changePasswordHashUpdatesHashAndTimestamp() {
        User user = User.registerGeneral(
            "uuid-1", "livepick1", EmailAddress.of("user@example.com"),
            "$2a$10$old", "닉네임", UserRole.MEMBER, NOW
        );
        Instant later = NOW.plusSeconds(120);

        user.changePasswordHash("$2a$10$new", later);

        assertThat(user.getPasswordHash()).isEqualTo("$2a$10$new");
        assertThat(user.getUpdatedAt()).isEqualTo(later);
    }
}
