package com.teamon5.livepick.profile.adapter.in.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.teamon5.livepick.profile.adapter.out.persistence.ProfileJpaRepository;
import com.teamon5.livepick.profile.adapter.out.persistence.SellerProfileJpaRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class OpenProfileRoleApiTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProfileJpaRepository buyers;

    @Autowired
    private SellerProfileJpaRepository sellers;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void 판매자로_열면_판매자_테이블에_만들고_다시_불러도_그대로다() throws Exception {
        String account = UUID.randomUUID().toString();
        String nickname = nickname();

        open(account, "\"SELLER\"", nickname)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("SELLER"));
        open(account, "\"SELLER\"", nickname())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value(nickname));

        assertTrue(sellers.findByAccountUuid(account).isPresent());
        assertTrue(buyers.findByAccountUuid(account).isEmpty());
    }

    @Test
    void 역할_없이_열면_구매자로_만든다() throws Exception {
        String account = UUID.randomUUID().toString();

        open(account, "null", nickname())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("MEMBER"));

        assertTrue(buyers.findByAccountUuid(account).isPresent());
    }

    @Test
    void MANAGER로는_열지_않는다() throws Exception {
        String account = UUID.randomUUID().toString();

        open(account, "\"MANAGER\"", nickname())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROFILE4007"));

        assertTrue(buyers.findByAccountUuid(account).isEmpty());
        assertTrue(sellers.findByAccountUuid(account).isEmpty());
    }

    @Test
    void 구매자_테이블에_열린_판매자는_처음_조회할_때_판매자_테이블로_옮긴다() throws Exception {
        String account = UUID.randomUUID().toString();
        String nickname = nickname();
        open(account, "null", nickname).andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, account)
                        .header(ProfileController.USER_ROLE_HEADER, "SELLER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("SELLER"))
                .andExpect(jsonPath("$.data.nickname").value(nickname));

        assertTrue(buyers.findByAccountUuid(account).isEmpty());
        assertEquals(nickname, sellers.findByAccountUuid(account).orElseThrow().getNickname());

        mockMvc.perform(patch("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, account)
                        .header(ProfileController.USER_ROLE_HEADER, "SELLER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"가게 이름"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value(nickname))
                .andExpect(jsonPath("$.data.displayName").value("가게 이름"));
    }

    @Test
    void 판매자도_배송지를_쓴다() throws Exception {
        String account = UUID.randomUUID().toString();
        open(account, "\"SELLER\"", nickname()).andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/profiles/me/addresses")
                        .header(ProfileController.ACCOUNT_ID_HEADER, account)
                        .header(ProfileController.USER_ROLE_HEADER, "SELLER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"kind":"OFFICE","label":"가게","recipientName":"홍길동","phone":"01012345678",
                                 "zipCode":"06236","address1":"서울특별시 강남구 테헤란로 1"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.isDefault").value(true));
    }

    private ResultActions open(String account, String roleJson, String nickname) throws Exception {
        return mockMvc.perform(post("/internal/profiles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"accountUuid":"%s","accountRole":%s,"nickname":"%s","displayName":"회원"}
                        """.formatted(account, roleJson, nickname)));
    }

    private static String nickname() {
        return "o" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
