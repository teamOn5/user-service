package com.teamon5.livepick.auth.application.port.in;

/**
 * 회원 탈퇴(소프트 딜리트) 유스케이스
 */
public interface WithdrawAccountUseCase {

    void withdraw(Command command);

    record Command(String userUuid, String rawPassword, String accessToken) {
    }
}
