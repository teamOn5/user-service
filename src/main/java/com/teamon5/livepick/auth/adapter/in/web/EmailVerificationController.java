package com.teamon5.livepick.auth.adapter.in.web;

import com.teamon5.livepick.auth.adapter.in.web.dto.SendEmailOtpRequest;
import com.teamon5.livepick.auth.adapter.in.web.dto.VerifyEmailOtpRequest;
import com.teamon5.livepick.auth.adapter.in.web.dto.VerifyEmailOtpResponse;
import com.teamon5.livepick.auth.application.port.in.EmailVerificationUseCase;
import com.teamon5.livepick.auth.application.port.in.EmailVerificationUseCase.SendOtpCommand;
import com.teamon5.livepick.auth.application.port.in.EmailVerificationUseCase.VerifyOtpCommand;
import com.teamon5.livepick.auth.application.port.in.EmailVerificationUseCase.VerifyOtpResult;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.OtpCode;
import com.teamon5.livepick.global.web.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 이메일 본인 인증(6자리 OTP 발송·검증) REST 컨트롤러
 */
@RestController
@RequestMapping("/api/v1/auth/email")
@RequiredArgsConstructor
public class EmailVerificationController {

    private final EmailVerificationUseCase emailVerificationUseCase;

    @PostMapping(value = "/otp", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<Void> sendOtp(@Valid @RequestBody SendEmailOtpRequest request) {
        emailVerificationUseCase.sendOtp(
            new SendOtpCommand(EmailAddress.of(request.email()), request.purpose())
        );
        return ApiResponse.ok(null);
    }

    @PostMapping(value = "/verify", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<VerifyEmailOtpResponse> verifyOtp(@Valid @RequestBody VerifyEmailOtpRequest request) {
        VerifyOtpResult result = emailVerificationUseCase.verifyOtp(
            new VerifyOtpCommand(
                EmailAddress.of(request.email()),
                OtpCode.of(request.code()),
                request.purpose()
            )
        );
        return ApiResponse.ok(new VerifyEmailOtpResponse(result.proofToken(), result.expiresInSeconds()));
    }
}
