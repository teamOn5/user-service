package com.teamon5.livepick.auth.application.port.in;

/**
 * Refresh Token Rotation 기반 토큰 재발급 유스케이스
 */
public interface ReissueTokenUseCase {

    Result reissue(Command command);

    record Command(String refreshToken, String deviceId) {
    }

    record Result(String accessToken, String refreshToken, long refreshExpiresInSeconds) {
    }
}
