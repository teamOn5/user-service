package com.teamon5.livepick.profile.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.msa.common.auth.AuthContextHolder;
import com.msa.common.auth.AuthHeaders;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * common-auth(필터 포함)를 붙인 상태에서 프로필 API 가 게이트웨이 헤더 · 접근 규칙 · 내부 토큰과 맞게 동작하는지 본다.
 * 기존 ProfileApiTest 는 필터 없이 MockMvc 를 만들므로, 여기서는 @AutoConfigureMockMvc 로 필터까지 태운다.
 */
class CommonAuthIntegrationTest {

    static final String SECRET = "user-service-test-internal-token-secret-32bytes!";

    static String openBody(String accountUuid, String nickname) {
        return """
                {"accountUuid":"%s","nickname":"%s","displayName":"구매 회원","contact":"010-1111-2222"}
                """.formatted(accountUuid, nickname);
    }

    static String nickname() {
        return "n" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    /** gateway-server InternalTokenSigner 와 같은 형식으로 직접 만든다 (common-auth 코드에 기대지 않는다). */
    static String gatewayToken(String accountId, String role, long issuedAt) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String payload = "v1\n" + issuedAt + "\n" + accountId + "\n" + role;
        String signature = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        return "v1." + issuedAt + "." + signature;
    }

    @Nested
    @SpringBootTest
    @AutoConfigureMockMvc
    class 기본_LOG_모드 {

        @Autowired
        MockMvc mockMvc;

        @Test
        void 계정_헤더가_없거나_UUID가_아니면_필터가_401을_준다() throws Exception {
            mockMvc.perform(get("/api/v1/profiles/me"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("COMMON4010"));
            mockMvc.perform(patch("/api/v1/profiles/me").header(AuthHeaders.ACCOUNT_ID, "plain-user")
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("COMMON4010"));
        }

        @Test
        void 내부_프로필_개설은_계정_헤더_없이_통과하고_게이트웨이_헤더로_조회_수정한다() throws Exception {
            String accountUuid = UUID.randomUUID().toString();
            String nickname = nickname();
            mockMvc.perform(post("/internal/profiles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(openBody(accountUuid, nickname)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.nickname").value(nickname));

            mockMvc.perform(get("/api/v1/profiles/me")
                            .header(AuthHeaders.ACCOUNT_ID, accountUuid)
                            .header(AuthHeaders.USER_ROLE, "MEMBER"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.accountUuid").value(accountUuid))
                    .andExpect(jsonPath("$.data.displayName").value("구매 회원"));

            String renamed = nickname();
            mockMvc.perform(patch("/api/v1/profiles/me")
                            .header(AuthHeaders.ACCOUNT_ID, accountUuid)
                            .header(AuthHeaders.USER_ROLE, "SELLER")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"nickname":"%s","displayName":"새 이름","imageRef":null,"contact":"010-2"}
                                    """.formatted(renamed)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.nickname").value(renamed))
                    .andExpect(jsonPath("$.data.displayName").value("새 이름"));
        }

        @Test
        void 프로필이_없는_계정은_필터를_통과해_서비스_에러를_받는다() throws Exception {
            mockMvc.perform(get("/api/v1/profiles/me").header(AuthHeaders.ACCOUNT_ID, UUID.randomUUID().toString()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value(ProfileErrorCode.PROFILE_NOT_FOUND.code()));
        }

        @Test
        void Swagger_문서는_규칙과_무관하게_열린다() throws Exception {
            mockMvc.perform(get("/v3/api-docs"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.openapi").exists());
        }

        @Test
        void 요청이_끝나면_컨텍스트가_비워진다() throws Exception {
            mockMvc.perform(get("/api/v1/profiles/me").header(AuthHeaders.ACCOUNT_ID, UUID.randomUUID().toString()));
            org.junit.jupiter.api.Assertions.assertTrue(AuthContextHolder.current().isEmpty());
        }
    }

    @Nested
    @SpringBootTest(properties = {
            "common.auth.internal-token.mode=ENFORCE",
            "common.auth.internal-token.secret=" + SECRET
    })
    @AutoConfigureMockMvc
    class ENFORCE_모드 {

        @Autowired
        MockMvc mockMvc;

        @Test
        void 게이트웨이_형식으로_서명한_요청만_통과한다() throws Exception {
            String accountUuid = UUID.randomUUID().toString();
            long now = Instant.now().getEpochSecond();

            mockMvc.perform(get("/api/v1/profiles/me")
                            .header(AuthHeaders.ACCOUNT_ID, accountUuid)
                            .header(AuthHeaders.USER_ROLE, "MEMBER")
                            .header(AuthHeaders.INTERNAL_TOKEN, gatewayToken(accountUuid, "MEMBER", now)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value(ProfileErrorCode.PROFILE_NOT_FOUND.code()));

            // 토큰 없이 헤더만 보내면(서비스 포트 직접 호출) 막힌다.
            mockMvc.perform(get("/api/v1/profiles/me").header(AuthHeaders.ACCOUNT_ID, accountUuid))
                    .andExpect(status().isUnauthorized());

            // 서명은 그대로 두고 계정 · 역할만 바꾸면 막힌다.
            mockMvc.perform(get("/api/v1/profiles/me")
                            .header(AuthHeaders.ACCOUNT_ID, UUID.randomUUID().toString())
                            .header(AuthHeaders.USER_ROLE, "MEMBER")
                            .header(AuthHeaders.INTERNAL_TOKEN, gatewayToken(accountUuid, "MEMBER", now)))
                    .andExpect(status().isUnauthorized());
            mockMvc.perform(get("/api/v1/profiles/me")
                            .header(AuthHeaders.ACCOUNT_ID, accountUuid)
                            .header(AuthHeaders.USER_ROLE, "MANAGER")
                            .header(AuthHeaders.INTERNAL_TOKEN, gatewayToken(accountUuid, "MEMBER", now)))
                    .andExpect(status().isUnauthorized());

            // 발급 시각이 60초를 넘으면 막힌다.
            mockMvc.perform(get("/api/v1/profiles/me")
                            .header(AuthHeaders.ACCOUNT_ID, accountUuid)
                            .header(AuthHeaders.USER_ROLE, "MEMBER")
                            .header(AuthHeaders.INTERNAL_TOKEN, gatewayToken(accountUuid, "MEMBER", now - 120)))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void 서명하지_않은_내부_호출은_ENFORCE에서_막힌다() throws Exception {
            // auth-service 가 /internal/profiles 를 서명 없이 부르는 지금 상태를 재현한다 → ENFORCE 로 바꾸면 가입이 깨진다.
            mockMvc.perform(post("/internal/profiles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(openBody(UUID.randomUUID().toString(), nickname())))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void 비로그인_게이트웨이_토큰으로_내부_호출을_서명하면_통과한다() throws Exception {
            // 게이트웨이는 비로그인 요청에도 계정 · 역할 빈 값으로 서명한다. 호출하는 서비스가 같은 방식으로 서명하면 통과한다.
            mockMvc.perform(post("/internal/profiles")
                            .header(AuthHeaders.INTERNAL_TOKEN, gatewayToken("", "", Instant.now().getEpochSecond()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(openBody(UUID.randomUUID().toString(), nickname())))
                    .andExpect(status().isOk());
        }
    }
}
