package com.teamon5.livepick.auth.adapter.in.web.dto;

import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 이메일 6자리 OTP 검증 요청 DTO
 */
public record VerifyEmailOtpRequest(
    @NotBlank(message = "이메일은 필수입니다.")
    @Email(message = "올바른 이메일 형식이 아닙니다.")
    String email,

    @NotBlank(message = "인증 번호는 필수입니다.")
    @Pattern(regexp = "^[0-9]{6}$", message = "인증 번호는 6자리 숫자여야 합니다.")
    String code,

    @NotNull(message = "인증 목적은 필수입니다.")
    VerificationPurpose purpose
) {
}
