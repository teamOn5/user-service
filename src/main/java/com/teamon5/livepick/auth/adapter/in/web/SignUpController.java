package com.teamon5.livepick.auth.adapter.in.web;

import com.teamon5.livepick.auth.adapter.in.web.dto.SignUpResponse;
import com.teamon5.livepick.auth.application.port.in.SignUpUseCase;
import com.teamon5.livepick.auth.domain.model.UserRole;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.RawPassword;
import com.teamon5.livepick.global.web.response.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class SignUpController {

    private final SignUpUseCase signUpUseCase;

    public SignUpController(SignUpUseCase signUpUseCase) {
        this.signUpUseCase = signUpUseCase;
    }

    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<SignUpResponse>> signUp(
        @Valid @RequestBody SignUpRequest request
    ) {
        SignUpUseCase.Result result = signUpUseCase.signUp(new SignUpUseCase.Command(
            request.loginId(),
            EmailAddress.of(request.email()),
            RawPassword.of(request.password()),
            request.nickname(),
            request.role(),
            request.signupProofToken()
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(SignUpResponse.from(result)));
    }

    public record SignUpRequest(
        @NotBlank String loginId,
        @NotNull String email,
        @NotNull String password,
        @NotNull String nickname,
        @NotNull UserRole role,
        String signupProofToken
    ) {
    }
}
