package com.teamon5.livepick.auth.domain.vo;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OtpCodeTest {

    @Test
    void acceptsSixDigitsAndMasksToString() {
        OtpCode otp = OtpCode.of("042819");
        assertThat(otp.value()).isEqualTo("042819");
        assertThat(otp.toString()).isEqualTo("OtpCode[***]");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"12345", "1234567", "12a456", " 123456"})
    void rejectsInvalidOtp(String raw) {
        assertThatThrownBy(() -> OtpCode.of(raw))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.INVALID_OTP_CODE);
    }
}
