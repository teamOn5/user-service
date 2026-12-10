package com.teamon5.livepick.profile.adapter.in.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.teamon5.livepick.profile.adapter.out.persistence.ProfileJpaEntity;
import com.teamon5.livepick.profile.adapter.out.persistence.ProfileOutboxJpaEntity;
import com.teamon5.livepick.profile.adapter.out.persistence.ProfileOutboxJpaRepository;
import com.teamon5.livepick.profile.adapter.out.persistence.SellerProfileJpaEntity;
import com.teamon5.livepick.profile.adapter.out.persistence.SellerProfileJpaRepository;
import com.teamon5.livepick.profile.domain.event.ProfileEvent;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import jakarta.persistence.EntityManager;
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
class ProfileApiTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProfileOutboxJpaRepository outbox;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private SellerProfileJpaRepository sellers;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void API_문서를_연다() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists());
    }

    @Test
    void 가입_계정으로_프로필을_열고_같은_계정은_다시_만들지_않는다() throws Exception {
        String accountUuid = UUID.randomUUID().toString();
        String nickname = nickname();
        String body = """
                {"accountUuid":"%s","nickname":"%s","displayName":"구매 회원","contact":"010-1111-2222","password":"secret"}
                """.formatted(accountUuid, nickname);

        mockMvc.perform(post("/internal/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountUuid").value(accountUuid))
                .andExpect(jsonPath("$.data.nickname").value(nickname))
                .andExpect(jsonPath("$.data.contact").value("010-1111-2222"))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        mockMvc.perform(post("/internal/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value(nickname));

        assertEquals(1, eventsOf(accountUuid).types().stream().filter(ProfileEvent.OPENED::equals).count());

        mockMvc.perform(get("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, accountUuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.displayName").value("구매 회원"));
    }

    @Test
    void 연락처_없이도_프로필을_연다() throws Exception {
        String accountUuid = UUID.randomUUID().toString();

        mockMvc.perform(post("/internal/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountUuid":"%s","nickname":"%s","displayName":"소셜 회원"}
                                """.formatted(accountUuid, nickname())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.contact").isEmpty());
    }

    @Test
    void 게이트웨이_계정_uuid로_조회하고_수정한다() throws Exception {
        String accountUuid = UUID.randomUUID().toString();
        String nickname = nickname();

        mockMvc.perform(get("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, accountUuid))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ProfileErrorCode.PROFILE_NOT_FOUND.code()))
                .andExpect(jsonPath("$.message").value(ProfileErrorCode.PROFILE_NOT_FOUND.message()))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("missing-profile-row"))));

        mockMvc.perform(patch("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, accountUuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nickname":"%s","displayName":"표시 이름"}
                                """.formatted(nickname)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ProfileErrorCode.PROFILE_NOT_FOUND.code()));

        saveProfile(accountUuid, nickname(), "가입 이름");
        mockMvc.perform(patch("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, accountUuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nickname":"%s","displayName":"표시 이름","imageRef":"media/1","contact":"010-1","loginId":"plain-user","password":"secret","gradeLabel":"VIP"}
                                """.formatted(nickname)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON2000"))
                .andExpect(jsonPath("$.data.accountUuid").value(accountUuid))
                .andExpect(jsonPath("$.data.nickname").value(nickname))
                .andExpect(jsonPath("$.data.contact").value("010-1"))
                .andExpect(jsonPath("$.data.gradeLabel").doesNotExist())
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(jsonPath("$.data.loginId").doesNotExist());

        String renamed = nickname();
        mockMvc.perform(patch("/api/v1/profiles/me?loginId=plain-user")
                        .header(ProfileController.ACCOUNT_ID_HEADER, accountUuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nickname":"%s","displayName":"새 표시","imageRef":null,"contact":"010-2","gradeLabel":"VIP"}
                                """.formatted(renamed)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value(renamed))
                .andExpect(jsonPath("$.data.imageRef").value("media/1"))
                .andExpect(jsonPath("$.data.gradeLabel").doesNotExist())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("secret"))));

        ListEvents events = eventsOf(accountUuid);
        assertEquals(
                java.util.List.of(ProfileEvent.OPENED, ProfileEvent.UPDATED, ProfileEvent.UPDATED),
                events.types()
        );
        assertTrue(events.payloads().stream().noneMatch(payload -> payload.contains("password") || payload.contains("secret") || payload.contains("gradeLabel")));
        assertTrue(events.unpublished());
    }

    @Test
    void 구매자_응답에_역할과_수정_시각을_준다() throws Exception {
        String accountUuid = UUID.randomUUID().toString();
        saveProfile(accountUuid, nickname(), "가입 이름");

        mockMvc.perform(get("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, accountUuid)
                        .header(ProfileController.USER_ROLE_HEADER, "MEMBER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("MEMBER"))
                .andExpect(jsonPath("$.data.updatedAt").isString())
                .andExpect(jsonPath("$.data.imageUrl").isEmpty());
    }

    @Test
    void 판매자_역할은_판매자_프로필을_조회하고_수정한다() throws Exception {
        String accountUuid = UUID.randomUUID().toString();
        String buyerNickname = nickname();
        saveProfile(accountUuid, buyerNickname, "구매 이름");
        mockMvc.perform(get("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, accountUuid)
                        .header(ProfileController.USER_ROLE_HEADER, "SELLER"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ProfileErrorCode.PROFILE_NOT_FOUND.code()));

        String sellerAccount = UUID.randomUUID().toString();
        SellerProfileJpaEntity seller = SellerProfileJpaEntity.create(sellerAccount, java.time.Instant.now());
        seller.apply(nickname(), "판매 이름", null, null, java.time.Instant.now());
        sellers.saveAndFlush(seller);

        mockMvc.perform(patch("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, sellerAccount)
                        .header(ProfileController.USER_ROLE_HEADER, "SELLER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"새 가게 이름"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("SELLER"))
                .andExpect(jsonPath("$.data.displayName").value("새 가게 이름"));
        assertEquals("새 가게 이름", sellers.findByAccountUuid(sellerAccount).orElseThrow().getDisplayName());
    }

    @Test
    void MANAGER와_모르는_역할은_403() throws Exception {
        String accountUuid = UUID.randomUUID().toString();
        saveProfile(accountUuid, nickname(), "가입 이름");

        mockMvc.perform(get("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, accountUuid)
                        .header(ProfileController.USER_ROLE_HEADER, "MANAGER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ProfileErrorCode.MYPAGE_FORBIDDEN_ROLE.code()));
        mockMvc.perform(patch("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, accountUuid)
                        .header(ProfileController.USER_ROLE_HEADER, "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"새 이름"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ProfileErrorCode.MYPAGE_FORBIDDEN_ROLE.code()));
    }

    @Test
    void 보낸_값만_바꾼다() throws Exception {
        String accountUuid = UUID.randomUUID().toString();
        String nickname = nickname();
        saveProfile(accountUuid, nickname, "가입 이름");

        mockMvc.perform(patch("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, accountUuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"새 이름"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value(nickname))
                .andExpect(jsonPath("$.data.displayName").value("새 이름"));
    }

    @Test
    void 닉네임_중복은_프로필_코드로_알린다() throws Exception {
        String nickname = nickname();
        String first = UUID.randomUUID().toString();
        String second = UUID.randomUUID().toString();
        saveProfile(first, nickname, "하나");
        saveProfile(second, nickname(), "둘");

        mockMvc.perform(patch("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, second)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nickname":"%s","displayName":"둘","imageRef":null,"contact":null}
                                """.formatted(nickname)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ProfileErrorCode.DUPLICATE_NICKNAME.code()))
                .andExpect(jsonPath("$.message").value(ProfileErrorCode.DUPLICATE_NICKNAME.message()))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString(nickname))));
    }

    @Test
    void 계정_식별자가_없으면_로그인_아이디로_찾지_않는다() throws Exception {
        mockMvc.perform(get("/api/v1/profiles/me").param("loginId", "plain-user"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ProfileErrorCode.ACCOUNT_ID_REQUIRED.code()))
                .andExpect(jsonPath("$.message").value(ProfileErrorCode.ACCOUNT_ID_REQUIRED.message()))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("plain-user"))));

        mockMvc.perform(get("/api/v1/profiles/me")
                        .header(ProfileController.ACCOUNT_ID_HEADER, "plain-user"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ProfileErrorCode.ACCOUNT_ID_INVALID.code()))
                .andExpect(jsonPath("$.message").value(ProfileErrorCode.ACCOUNT_ID_INVALID.message()))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("plain-user"))));
    }

    @Test
    void 스키마에_비밀해시와_등급배정_테이블은_없다() {
        var names = entityManager.getMetamodel().getEntities().stream()
                .map(entity -> entity.getName())
                .toList();
        assertTrue(names.containsAll(java.util.List.of("ProfileJpaEntity", "ProfileOutboxJpaEntity")));
        assertTrue(names.stream().noneMatch(name -> name.startsWith("User") || name.contains("Password")
                || name.contains("Token") || name.contains("Grade")), names.toString());
        var columns = entityManager.getMetamodel().entity(ProfileJpaEntity.class).getAttributes().stream()
                .map(attribute -> attribute.getName())
                .toList();
        assertFalse(columns.contains("passwordHash"));
        assertFalse(columns.contains("loginId"));
        assertFalse(columns.contains("gradeLabel"));
        assertTrue(columns.contains("contact"));
        assertTrue(columns.contains("accountUuid"));
    }

    private void saveProfile(String accountUuid, String nickname, String displayName) throws Exception {
        mockMvc.perform(post("/internal/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountUuid":"%s","nickname":"%s","displayName":"%s"}
                                """.formatted(accountUuid, nickname, displayName)))
                .andExpect(status().isOk());
    }

    private ListEvents eventsOf(String accountUuid) {
        var rows = outbox.findByAggregateIdOrderByIdAsc(accountUuid);
        return new ListEvents(rows);
    }

    private static String nickname() {
        return "n" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private record ListEvents(java.util.List<ProfileOutboxJpaEntity> rows) {
        private java.util.List<String> types() {
            return rows.stream().map(ProfileOutboxJpaEntity::getEventType).toList();
        }

        private java.util.List<String> payloads() {
            return rows.stream().map(ProfileOutboxJpaEntity::getPayload).toList();
        }

        private boolean unpublished() {
            return rows.stream().noneMatch(ProfileOutboxJpaEntity::isPublished);
        }
    }
}
