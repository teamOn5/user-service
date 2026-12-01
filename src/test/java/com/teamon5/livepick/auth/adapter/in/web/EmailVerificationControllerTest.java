package com.teamon5.livepick.auth.adapter.in.web;

import com.teamon5.livepick.auth.application.port.in.EmailVerificationUseCase;
import com.teamon5.livepick.auth.application.port.in.EmailVerificationUseCase.SendOtpCommand;
import com.teamon5.livepick.auth.application.port.in.EmailVerificationUseCase.VerifyOtpCommand;
import com.teamon5.livepick.auth.application.port.in.EmailVerificationUseCase.VerifyOtpResult;
import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.OtpCode;
import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;
import com.teamon5.livepick.global.web.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class EmailVerificationControllerTest {

    @Mock
    private EmailVerificationUseCase emailVerificationUseCase;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        EmailVerificationController controller = new EmailVerificationController(emailVerificationUseCase);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    @Test
    void sendsOtpSuccessfully() throws Exception {
        mockMvc.perform(post("/api/v1/auth/email/otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"user@example.com","purpose":"SIGNUP"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value(200))
            .andExpect(jsonPath("$.code").value("SUCCESS"));

        verify(emailVerificationUseCase).sendOtp(
            new SendOtpCommand(EmailAddress.of("user@example.com"), VerificationPurpose.SIGNUP)
        );
    }

    @Test
    void verifiesOtpAndReturnsProofToken() throws Exception {
        given(emailVerificationUseCase.verifyOtp(
            new VerifyOtpCommand(EmailAddress.of("user@example.com"), OtpCode.of("654321"), VerificationPurpose.SIGNUP)
        )).willReturn(new VerifyOtpResult("proof-123", 120L));

        mockMvc.perform(post("/api/v1/auth/email/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"user@example.com","code":"654321","purpose":"SIGNUP"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value(200))
            .andExpect(jsonPath("$.data.proofToken").value("proof-123"))
            .andExpect(jsonPath("$.data.expiresInSeconds").value(120));
    }

    @Test
    void returns400AndMasksCodeOnValidationFailure() throws Exception {
        mockMvc.perform(post("/api/v1/auth/email/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"not-an-email","code":"123","purpose":"SIGNUP"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[?(@.field=='code')].value", hasItem("***")))
            .andExpect(jsonPath("$.errors[?(@.field=='email')].value", hasItem("not-an-email")))
            .andExpect(content().string(not(containsString("\"123\""))));
    }

    @Test
    void returns404WhenUserNotFoundOnFindIdOtp() throws Exception {
        doThrow(new BusinessException(AuthErrorCode.USER_NOT_FOUND))
            .when(emailVerificationUseCase)
            .sendOtp(new SendOtpCommand(EmailAddress.of("missing@example.com"), VerificationPurpose.FIND_ID));

        mockMvc.perform(post("/api/v1/auth/email/otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"missing@example.com","purpose":"FIND_ID"}
                    """))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }
}
