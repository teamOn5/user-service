package com.teamon5.livepick.profile.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.teamon5.livepick.profile.adapter.out.persistence.ProfileNicknameJpaEntity;
import com.teamon5.livepick.profile.adapter.out.persistence.ProfileNicknameJpaRepository;
import java.time.Instant;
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
class NicknameAvailabilityApiTest {

    private static final String PATH = "/api/v1/profiles/nicknames/availability";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProfileNicknameJpaRepository nicknames;

    private MockMvc mockMvc;
    private String me;
    private String myNickname;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        me = UUID.randomUUID().toString();
        myNickname = nickname();
        openProfile(me, myNickname);
    }

    @Test
    void 아무도_안_쓰면_사용_가능하고_앞뒤_공백을_뺀다() throws Exception {
        String free = nickname();

        check(" " + free + " ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value(free))
                .andExpect(jsonPath("$.data.available").value(true));
    }

    @Test
    void 내_현재_닉네임은_사용_가능하다() throws Exception {
        check(myNickname)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.available").value(true));
    }

    @Test
    void 다른_구매자가_쓰면_사용_불가() throws Exception {
        String taken = nickname();
        openProfile(UUID.randomUUID().toString(), taken);

        check(taken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.available").value(false));
    }

    @Test
    void 판매자가_쓰면_사용_불가() throws Exception {
        String taken = nickname();
        nicknames.saveAndFlush(ProfileNicknameJpaEntity.create(taken, UUID.randomUUID().toString(), Instant.now()));

        check(taken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.available").value(false));
    }

    @Test
    void 형식이_틀리면_400_PROFILE4003() throws Exception {
        check("a")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROFILE4003"));
        mockMvc.perform(get(PATH).header(ProfileController.ACCOUNT_ID_HEADER, me))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROFILE4003"));
    }

    @Test
    void MANAGER는_403_PROFILE4030() throws Exception {
        mockMvc.perform(get(PATH).param("nickname", nickname())
                        .header(ProfileController.ACCOUNT_ID_HEADER, me)
                        .header(ProfileController.USER_ROLE_HEADER, "MANAGER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PROFILE4030"));
    }

    private ResultActions check(String nickname) throws Exception {
        return mockMvc.perform(get(PATH).param("nickname", nickname)
                .header(ProfileController.ACCOUNT_ID_HEADER, me)
                .header(ProfileController.USER_ROLE_HEADER, "MEMBER"));
    }

    private void openProfile(String accountUuid, String nickname) throws Exception {
        mockMvc.perform(post("/internal/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountUuid":"%s","nickname":"%s","displayName":"회원"}
                                """.formatted(accountUuid, nickname)))
                .andExpect(status().isOk());
    }

    private static String nickname() {
        return "v" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
