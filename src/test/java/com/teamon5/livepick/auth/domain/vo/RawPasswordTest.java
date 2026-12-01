package com.teamon5.livepick.auth.domain.vo;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RawPasswordTest {

    @ParameterizedTest
    @ValueSource(strings = {"Abcdef123!", "abcdef123!@#", "ABCDEF123!@#"})
    void acceptsValidPasswordsAndMasksToString(String raw) {
        RawPassword password = RawPassword.of(raw);
        assertThat(password.value()).isEqualTo(raw);
        assertThat(password.toString()).isEqualTo("RawPassword[***]");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
        "Ab1!short",
        "Abcdefghij1234567890!",
        "Abcdef 123!",
        "Abcdefg\u00A0123",
        "Abcdefg\u2007123",
        "Abcdefg\u202F123",
        "abcdefghij1234",
        "ABCDEFGHIJ1234"
    })
    void rejectsPolicyViolations(String raw) {
        assertThatThrownBy(() -> RawPassword.of(raw))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.INVALID_PASSWORD_POLICY);
    }

    @Test
    void countsUnicodeCodePointsCorrectly() {
        String tenCodePoints = "Ab1!" + "\uD83D\uDE00".repeat(6);
        assertThat(RawPassword.of(tenCodePoints).value()).isEqualTo(tenCodePoints);
    }

    @Test
    void rejectsPasswordsExceeding72Utf8Bytes() {
        String twentyCodePoints74Bytes = "Aa" + "\uD83D\uDE00".repeat(18);
        assertThatThrownBy(() -> RawPassword.of(twentyCodePoints74Bytes))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.INVALID_PASSWORD_POLICY);
    }
}
