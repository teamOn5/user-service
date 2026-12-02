package com.teamon5.livepick.auth.adapter.in.web;

import com.teamon5.livepick.auth.application.port.in.SignUpUseCase;
import com.teamon5.livepick.auth.domain.model.UserRole;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.RawPassword;
import com.teamon5.livepick.global.web.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SignUpControllerTest {

    @Mock
    private SignUpUseCase signUpUseCase;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new SignUpController(signUpUseCase))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    @Test
    void returns201WithSignUpResponse() throws Exception {
        given(signUpUseCase.signUp(new SignUpUseCase.Command(
            "livepick1",
            EmailAddress.of("user@example.com"),
            RawPassword.of("Abcdef123!"),
            "닉네임",
            UserRole.MEMBER,
            "proof-123"
        ))).willReturn(new SignUpUseCase.Result("uuid-1", "livepick1", "user@example.com", UserRole.MEMBER));

        mockMvc.perform(post("/api/v1/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "loginId": "livepick1",
                      "email": "user@example.com",
                      "password": "Abcdef123!",
                      "nickname": "닉네임",
                      "role": "MEMBER",
                      "signupProofToken": "proof-123"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value(201))
            .andExpect(jsonPath("$.data.userUuid").value("uuid-1"))
            .andExpect(jsonPath("$.data.loginId").value("livepick1"))
            .andExpect(jsonPath("$.data.email").value("user@example.com"))
            .andExpect(jsonPath("$.data.role").value("MEMBER"));
    }
}
