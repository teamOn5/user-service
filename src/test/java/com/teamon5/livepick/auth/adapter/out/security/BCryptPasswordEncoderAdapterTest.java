package com.teamon5.livepick.auth.adapter.out.security;

import com.teamon5.livepick.auth.domain.vo.RawPassword;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BCryptPasswordEncoderAdapterTest {

    private final BCryptPasswordEncoderAdapter adapter = new BCryptPasswordEncoderAdapter();

    @Test
    void encodesPasswordAndMatchesOriginal() {
        RawPassword raw = RawPassword.of("LivePick123!");

        String encoded = adapter.encode(raw);

        assertThat(encoded).isNotBlank().isNotEqualTo(raw.value());
        assertThat(adapter.matches("LivePick123!", encoded)).isTrue();
        assertThat(adapter.matches("WrongPass123!", encoded)).isFalse();
    }

    @Test
    void returnsFalseForNullInputs() {
        String encoded = adapter.encode(RawPassword.of("LivePick123!"));

        assertThat(adapter.matches(null, encoded)).isFalse();
        assertThat(adapter.matches("LivePick123!", null)).isFalse();
    }
}
