package com.teamon5.livepick.auth.adapter.in.web.dto;

import com.teamon5.livepick.auth.application.port.in.SignUpUseCase;
import com.teamon5.livepick.auth.domain.model.UserRole;

/**
 * 회원가입 응답 DTO
 */
public record SignUpResponse(
    String userUuid,
    String loginId,
    String email,
    UserRole role
) {

    public static SignUpResponse from(SignUpUseCase.Result result) {
        return new SignUpResponse(
            result.userUuid(),
            result.loginId(),
            result.email(),
            result.role()
        );
    }
}
