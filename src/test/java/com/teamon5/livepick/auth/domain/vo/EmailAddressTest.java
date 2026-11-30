package com.teamon5.livepick.auth.domain.vo;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailAddressTest {

    @Test
    void normalizesTrimAndLowerCase() {
        EmailAddress email = EmailAddress.of("  User.Name+Tag@My-Example.COM  ");
        assertThat(email.value()).isEqualTo("user.name+tag@my-example.com");
    }

    @Test
    void masksLocalPart() {
        assertThat(EmailAddress.of("abcdef@example.com").masked()).isEqualTo("ab***@example.com");
        assertThat(EmailAddress.of("ab@example.com").masked()).isEqualTo("a***@example.com");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "invalid", "a@b", "한글@example.com", "a b@example.com", "a@-example.com", "a@example-.com", "a@example.-com"})
    void rejectsInvalidFormats(String raw) {
        assertThatThrownBy(() -> EmailAddress.of(raw))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.INVALID_EMAIL_FORMAT);
    }

    @Test
    void rejectsOverLengthLimits() {
        String overLocal = "a".repeat(65) + "@example.com";
        String overTotal = "a".repeat(64) + "@" + "b".repeat(186) + ".com";
        assertThatThrownBy(() -> EmailAddress.of(overLocal)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> EmailAddress.of(overTotal)).isInstanceOf(BusinessException.class);
    }
}
