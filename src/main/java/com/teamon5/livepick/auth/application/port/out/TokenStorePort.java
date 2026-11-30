package com.teamon5.livepick.auth.application.port.out;

import java.time.Duration;

/**
 * Redis 기반 세션, RTR 및 jti 블랙리스트 저장 아웃바운드 포트
 */
public interface TokenStorePort {

    void saveRefreshSession(String userUuid, String deviceId, String refreshTokenHash, Duration ttl);

    RotateStatus rotateRefreshSession(
        String userUuid,
        String deviceId,
        String expectedHash,
        String newHash,
        Duration ttl
    );

    void deleteRefreshSession(String userUuid, String deviceId);

    void revokeAllSessions(String userUuid);

    void blacklistAccessToken(String jti, Duration remainingTtl);

    boolean isBlacklisted(String jti);

    enum RotateStatus {
        ROTATED,
        NOT_FOUND,
        REUSE_DETECTED
    }
}
