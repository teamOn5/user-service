package com.teamon5.livepick.auth.application.port.in;

/**
 * 로그아웃 유스케이스
 */
public interface LogoutUseCase {

    void logout(Command command);

    record Command(String userUuid, String accessToken, String deviceId) {
    }
}
