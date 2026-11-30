package com.teamon5.livepick.auth.application.port.in;

import com.teamon5.livepick.auth.domain.model.UserRole;

/**
 * 로그인 유스케이스
 */
public interface LoginUseCase {

    Result login(Command command);

    record Command(String loginId, String rawPassword, String deviceId) {
    }

    record Result(
        String userUuid,
        UserRole role,
        String accessToken,
        String refreshToken,
        long refreshExpiresInSeconds
    ) {
    }
}
