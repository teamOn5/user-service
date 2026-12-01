package com.teamon5.livepick.auth.adapter.in.web.dto;

import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 이메일 6자리 OTP 발송 요청 DTO
 */
public record SendEmailOtpRequest(
    @NotBlank(message = "이메일은 필수입니다.")
    @Email(message = "올바른 이메일 형식이 아닙니다.")
    String email,

    @NotNull(message = "인증 목적은 필수입니다.")
    VerificationPurpose purpose
) {
}
