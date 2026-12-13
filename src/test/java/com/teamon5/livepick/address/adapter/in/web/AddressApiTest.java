package com.teamon5.livepick.address.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class AddressApiTest {

    private static final String ADDRESSES = "/api/v1/profiles/me/addresses";

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;
    private String accountUuid;

    @BeforeEach
    void openProfile() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        accountUuid = UUID.randomUUID().toString();
        mockMvc.perform(post("/internal/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountUuid":"%s","nickname":"u%s","displayName":"구매 회원"}
                                """.formatted(accountUuid, accountUuid.substring(0, 8))))
                .andExpect(status().isOk());
    }

    @Test
    void 배송지를_추가하고_목록에서_기본이_먼저_나온다() throws Exception {
        mockMvc.perform(as(post(ADDRESSES)).contentType(MediaType.APPLICATION_JSON).content(body("집", false)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.addressId").isString())
                .andExpect(jsonPath("$.data.kind").value("HOME"))
                .andExpect(jsonPath("$.data.phone").value("01012345678"))
                .andExpect(jsonPath("$.data.isDefault").value(true))
                .andExpect(jsonPath("$.data.updatedAt").isString());
        String office = add("회사", true);

        mockMvc.perform(as(get(ADDRESSES)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].addressId").value(office))
                .andExpect(jsonPath("$.data[0].isDefault").value(true))
                .andExpect(jsonPath("$.data[1].isDefault").value(false));
    }

    @Test
    void 네번째_배송지는_409_ADDRESS4090() throws Exception {
        add("집", false);
        add("회사", false);
        add("본가", false);

        mockMvc.perform(as(post(ADDRESSES)).contentType(MediaType.APPLICATION_JSON).content(body("넷째", false)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ADDRESS4090"));
    }

    @Test
    void 형식이_틀리면_400_ADDRESS4000() throws Exception {
        mockMvc.perform(as(post(ADDRESSES)).contentType(MediaType.APPLICATION_JSON)
                        .content(body("집", false).replace("06236", "1234")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ADDRESS4000"));
    }

    @Test
    void 수정하고_기본을_바꾸고_기본이_아닌_배송지를_삭제한다() throws Exception {
        String home = add("집", false);
        String office = add("회사", false);

        mockMvc.perform(as(patch(ADDRESSES + "/" + office)).contentType(MediaType.APPLICATION_JSON)
                        .content(body("새회사", false).replace("HOME", "OFFICE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.label").value("새회사"))
                .andExpect(jsonPath("$.data.kind").value("OFFICE"));

        mockMvc.perform(as(put(ADDRESSES + "/" + office + "/default")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isDefault").value(true));

        mockMvc.perform(as(delete(ADDRESSES + "/" + office)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ADDRESS4091"));
        mockMvc.perform(as(delete(ADDRESSES + "/" + home)))
                .andExpect(status().isOk());

        mockMvc.perform(as(get(ADDRESSES)))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].addressId").value(office));
    }

    @Test
    void 다른_계정의_배송지는_404_ADDRESS4040() throws Exception {
        String home = add("집", false);
        String owner = accountUuid;
        openProfile();

        mockMvc.perform(as(put(ADDRESSES + "/" + home + "/default")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ADDRESS4040"));
        mockMvc.perform(as(delete(ADDRESSES + "/" + home)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ADDRESS4040"));

        mockMvc.perform(get(ADDRESSES).header("X-Account-Id", owner))
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void MANAGER는_403_PROFILE4030() throws Exception {
        mockMvc.perform(get(ADDRESSES).header("X-Account-Id", accountUuid).header("X-User-Role", "MANAGER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PROFILE4030"));
    }

    @Test
    void 모르는_역할은_403_PROFILE4030() throws Exception {
        mockMvc.perform(get(ADDRESSES).header("X-Account-Id", accountUuid).header("X-User-Role", "ADMIN"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PROFILE4030"));
    }

    @Test
    void 프로필이_없는_계정이_추가하면_404_PROFILE4040() throws Exception {
        mockMvc.perform(post(ADDRESSES).header("X-Account-Id", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON).content(body("집", false)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROFILE4040"));
    }

    @Test
    void 계정_헤더가_없으면_400_PROFILE4001() throws Exception {
        mockMvc.perform(get(ADDRESSES))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROFILE4001"));
    }

    private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request) {
        return request.header("X-Account-Id", accountUuid).header("X-User-Role", "MEMBER");
    }

    private String add(String label, boolean makeDefault) throws Exception {
        String response = mockMvc.perform(as(post(ADDRESSES)).contentType(MediaType.APPLICATION_JSON)
                        .content(body(label, makeDefault)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.data.addressId");
    }

    private static String body(String label, boolean makeDefault) {
        return """
                {"kind":"HOME","label":"%s","recipientName":"홍길동","phone":"010-1234-5678","zipCode":"06236",
                 "address1":"서울특별시 강남구 테헤란로 1","address2":"101호","deliveryMemo":"문 앞","isDefault":%s}
                """.formatted(label, makeDefault);
    }
}
