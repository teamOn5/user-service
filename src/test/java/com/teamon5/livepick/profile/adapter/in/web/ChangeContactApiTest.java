package com.teamon5.livepick.profile.adapter.in.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.teamon5.livepick.profile.adapter.out.persistence.ProfileOutboxJpaEntity;
import com.teamon5.livepick.profile.adapter.out.persistence.ProfileOutboxJpaRepository;
import com.teamon5.livepick.profile.adapter.out.persistence.SellerProfileJpaEntity;
import com.teamon5.livepick.profile.adapter.out.persistence.SellerProfileJpaRepository;
import com.teamon5.livepick.profile.domain.event.ProfileEvent;
import java.time.Instant;
import java.util.List;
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
class ChangeContactApiTest {

    private static final String PATH = "/api/v1/profiles/me/contact";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private SellerProfileJpaRepository sellers;

    @Autowired
    private ProfileOutboxJpaRepository outbox;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void 번호를_숫자만_저장하고_수정_이벤트를_남긴다() throws Exception {
        String account = openBuyer();

        change(account, "MEMBER", "010-1234-5678")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.contact").value("01012345678"))
                .andExpect(jsonPath("$.data.role").value("MEMBER"));

        List<String> types = outbox.findByAggregateIdOrderByIdAsc(account).stream()
                .map(ProfileOutboxJpaEntity::getEventType)
                .toList();
        assertEquals(List.of(ProfileEvent.OPENED, ProfileEvent.UPDATED), types);
    }

    @Test
    void 판매자는_판매자_프로필의_번호를_바꾼다() throws Exception {
        String account = UUID.randomUUID().toString();
        SellerProfileJpaEntity seller = SellerProfileJpaEntity.create(account, Instant.now());
        seller.apply(nickname(), "판매 회원", null, null, Instant.now());
        sellers.saveAndFlush(seller);

        change(account, "SELLER", "01098765432")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("SELLER"));
        assertEquals("01098765432", sellers.findByAccountUuid(account).orElseThrow().getContact());
    }

    @Test
    void 휴대폰_번호가_아니면_400_PROFILE4006() throws Exception {
        String account = openBuyer();

        change(account, "MEMBER", "02-123-4567")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROFILE4006"));
        mockMvc.perform(put(PATH).header(ProfileController.ACCOUNT_ID_HEADER, account)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROFILE4006"));
    }

    @Test
    void 프로필이_없으면_404_MANAGER는_403() throws Exception {
        change(UUID.randomUUID().toString(), "MEMBER", "01012345678")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROFILE4040"));
        change(openBuyer(), "MANAGER", "01012345678")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PROFILE4030"));
    }

    private ResultActions change(String account, String role, String contact) throws Exception {
        return mockMvc.perform(put(PATH)
                .header(ProfileController.ACCOUNT_ID_HEADER, account)
                .header(ProfileController.USER_ROLE_HEADER, role)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"contact":"%s"}
                        """.formatted(contact)));
    }

    private String openBuyer() throws Exception {
        String account = UUID.randomUUID().toString();
        mockMvc.perform(post("/internal/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountUuid":"%s","nickname":"%s","displayName":"구매 회원"}
                                """.formatted(account, nickname())))
                .andExpect(status().isOk());
        return account;
    }

    private static String nickname() {
        return "p" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
