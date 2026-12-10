package com.teamon5.livepick.address.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class InternalAddressApiTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void 기본_배송지를_주문_계약_필드로_돌려준다() throws Exception {
        String account = openProfile();
        String home = add(account, "집", false);
        String office = add(account, "회사", true);

        mockMvc.perform(get("/internal/users/{account}/addresses/default", account))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.addressUuid").value(office))
                .andExpect(jsonPath("$.data.addressAlias").value("회사"))
                .andExpect(jsonPath("$.data.receiverName").value("홍길동"))
                .andExpect(jsonPath("$.data.receiverPhone").value("01012345678"))
                .andExpect(jsonPath("$.data.zipCode").value("06236"))
                .andExpect(jsonPath("$.data.address").value("서울특별시 강남구 테헤란로 1"))
                .andExpect(jsonPath("$.data.addressDetail").value("101호"))
                .andExpect(jsonPath("$.data.deliveryMemo").value("문 앞"));

        mockMvc.perform(get("/internal/users/{account}/addresses/{address}", account, home))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.addressUuid").value(home))
                .andExpect(jsonPath("$.data.addressAlias").value("집"));
    }

    @Test
    void 다른_계정의_배송지는_404_ADDRESS4040() throws Exception {
        String owner = openProfile();
        String home = add(owner, "집", false);
        String stranger = openProfile();

        mockMvc.perform(get("/internal/users/{account}/addresses/{address}", stranger, home))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ADDRESS4040"));
    }

    @Test
    void 없는_배송지는_404_ADDRESS4040() throws Exception {
        String account = openProfile();
        add(account, "집", false);

        mockMvc.perform(get("/internal/users/{account}/addresses/{address}", account, UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ADDRESS4040"));
    }

    @Test
    void 배송지가_없으면_기본_조회도_404_ADDRESS4040() throws Exception {
        mockMvc.perform(get("/internal/users/{account}/addresses/default", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ADDRESS4040"));
    }

    @Test
    void 계정_uuid_형식이_아니면_400_PROFILE4002() throws Exception {
        mockMvc.perform(get("/internal/users/not-a-uuid/addresses/default"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROFILE4002"));
    }

    private String openProfile() throws Exception {
        String account = UUID.randomUUID().toString();
        mockMvc.perform(post("/internal/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountUuid":"%s","nickname":"u%s","displayName":"구매 회원"}
                                """.formatted(account, account.substring(0, 8))))
                .andExpect(status().isOk());
        return account;
    }

    private String add(String account, String label, boolean makeDefault) throws Exception {
        String response = mockMvc.perform(post("/api/v1/profiles/me/addresses")
                        .header("X-Account-Id", account)
                        .header("X-User-Role", "MEMBER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"kind":"HOME","label":"%s","recipientName":"홍길동","phone":"010-1234-5678",
                                 "zipCode":"06236","address1":"서울특별시 강남구 테헤란로 1","address2":"101호",
                                 "deliveryMemo":"문 앞","isDefault":%s}
                                """.formatted(label, makeDefault)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.data.addressId");
    }
}
