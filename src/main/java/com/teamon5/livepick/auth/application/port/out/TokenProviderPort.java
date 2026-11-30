package com.teamon5.livepick.auth.application.port.out;

import com.teamon5.livepick.auth.domain.model.UserRole;
import java.time.Instant;

/**
 * JWT 액세스·리프레시 토큰 발급 및 파싱 아웃바운드 포트
 */
public interface TokenProviderPort {

    String createAccessToken(String userUuid, UserRole role);

    String createRefreshToken(String userUuid, String deviceId);

    AccessTokenClaims parseAccessToken(String token);

    RefreshTokenClaims parseRefreshToken(String token);

    record AccessTokenClaims(String userUuid, UserRole role, String jti, Instant expiresAt) {
    }

    record RefreshTokenClaims(String userUuid, String deviceId, String jti, Instant expiresAt) {
    }
}
