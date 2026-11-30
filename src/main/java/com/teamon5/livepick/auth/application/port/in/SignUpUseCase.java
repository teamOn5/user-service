package com.teamon5.livepick.auth.application.port.in;

import com.teamon5.livepick.auth.domain.model.UserRole;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.RawPassword;

/**
 * 회원가입 유스케이스
 */
public interface SignUpUseCase {

    Result signUp(Command command);

    record Command(
        String loginId,
        EmailAddress email,
        RawPassword password,
        String nickname,
        UserRole role,
        String signupProofToken
    ) {
    }

    record Result(String userUuid, String loginId, String email, UserRole role) {
    }
}
