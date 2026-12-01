package com.teamon5.livepick.auth.adapter.out.security;

import com.teamon5.livepick.auth.application.port.out.TokenProviderPort.AccessTokenClaims;
import com.teamon5.livepick.auth.application.port.out.TokenProviderPort.RefreshTokenClaims;
import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.model.UserRole;
import java.time.Duration;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenAdapterTest {

    private static final String SECRET = "test-only-jwt-secret-key-at-least-32-bytes-long-2026";

    private final JwtTokenAdapter adapter = new JwtTokenAdapter(
        new JwtProperties(SECRET, Duration.ofMinutes(10), Duration.ofDays(2))
    );

    @Test
    void createsAndParsesAccessTokenWithClaims() {
        String token = adapter.createAccessToken("user-uuid-1", UserRole.SELLER);

        AccessTokenClaims claims = adapter.parseAccessToken(token);

        assertThat(claims.userUuid()).isEqualTo("user-uuid-1");
        assertThat(claims.role()).isEqualTo(UserRole.SELLER);
        assertThat(claims.jti()).isNotBlank();
        assertThat(claims.expiresAt()).isNotNull();
    }

    @Test
    void createsAndParsesRefreshTokenWithDeviceId() {
        String token = adapter.createRefreshToken("user-uuid-1", "device-abc");

        RefreshTokenClaims claims = adapter.parseRefreshToken(token);

        assertThat(claims.userUuid()).isEqualTo("user-uuid-1");
        assertThat(claims.deviceId()).isEqualTo("device-abc");
        assertThat(claims.jti()).isNotBlank();
        assertThat(claims.expiresAt()).isNotNull();
    }

    @Test
    void rejectsRefreshTokenWhenParsedAsAccessToken() {
        String refreshToken = adapter.createRefreshToken("user-uuid-1", "device-abc");

        assertThatThrownBy(() -> adapter.parseAccessToken(refreshToken))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.INVALID_TOKEN);
    }

    @Test
    void throwsTokenExpiredWhenTokenIsExpired() {
        JwtTokenAdapter expiredAdapter = new JwtTokenAdapter(
            new JwtProperties(SECRET, Duration.ofMillis(-1000), Duration.ofMillis(-1000))
        );
        String expiredAccess = expiredAdapter.createAccessToken("user-uuid-1", UserRole.MEMBER);

        assertThatThrownBy(() -> adapter.parseAccessToken(expiredAccess))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.TOKEN_EXPIRED);
    }

    @Test
    void throwsInvalidTokenWhenTampered() {
        String token = adapter.createAccessToken("user-uuid-1", UserRole.MEMBER);
        String tampered = token.substring(0, token.length() - 4) + "xxxx";

        assertThatThrownBy(() -> adapter.parseAccessToken(tampered))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.INVALID_TOKEN);
    }
}
