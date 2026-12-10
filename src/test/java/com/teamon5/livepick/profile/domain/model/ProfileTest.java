package com.teamon5.livepick.profile.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.profile.domain.vo.Contact;
import com.teamon5.livepick.profile.domain.vo.DisplayName;
import com.teamon5.livepick.profile.domain.vo.ImageRef;
import com.teamon5.livepick.profile.domain.vo.Nickname;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ProfileTest {

    private static final String ACCOUNT_ID = "550e8400-e29b-41d4-a716-446655440000";

    private static final Instant NOW = Instant.parse("2026-12-11T01:00:00Z");

    @Test
    void 프로필_수정은_입력값을_반영한다() {
        Profile profile = Profile.open(AccountUuid.parse(ACCOUNT_ID), ProfileType.BUYER);

        profile.change(
                Nickname.of("닉네임"),
                DisplayName.of("표시 이름"),
                ImageRef.of("media/1"),
                Contact.of("010-1234-5678"),
                NOW
        );

        assertEquals("표시 이름", profile.displayName().value());
        assertEquals("media/1", profile.imageRef().value());
        assertEquals("닉네임", profile.nickname().value());
        assertEquals("010-1234-5678", profile.contact().value());
        assertEquals(NOW, profile.updatedAt());
    }

    @Test
    void null로_넘긴_값은_그대로_둔다() {
        Profile profile = Profile.restore(AccountUuid.parse(ACCOUNT_ID), ProfileType.SELLER, Nickname.of("닉네임"),
                DisplayName.of("표시 이름"), ImageRef.of("media/1"), Contact.of("01012345678"), NOW);
        Instant later = NOW.plusSeconds(60);

        profile.change(null, DisplayName.of("새 이름"), null, null, later);

        assertEquals("닉네임", profile.nickname().value());
        assertEquals("새 이름", profile.displayName().value());
        assertEquals("media/1", profile.imageRef().value());
        assertEquals("01012345678", profile.contact().value());
        assertEquals(later, profile.updatedAt());
    }

    @Test
    void 빈_값으로_넘기면_이미지와_연락처를_비운다() {
        Profile profile = Profile.restore(AccountUuid.parse(ACCOUNT_ID), ProfileType.BUYER, Nickname.of("닉네임"),
                DisplayName.of("표시 이름"), ImageRef.of("media/1"), Contact.of("01012345678"), NOW);

        profile.change(null, null, ImageRef.of(""), Contact.of(""), NOW);

        assertNull(profile.imageRef().value());
        assertNull(profile.contact().value());
    }

    @Test
    void 평문_로그인_아이디는_계정_식별자가_아니다() {
        BusinessException ex = assertThrows(BusinessException.class, () -> AccountUuid.parse("livepick-user"));
        assertEquals(ProfileErrorCode.ACCOUNT_ID_INVALID, ex.getErrorCode());
        assertEquals(ProfileErrorCode.ACCOUNT_ID_INVALID.message(), "계정 식별자 형식이 올바르지 않습니다.");
        assertNotEquals(ex.getMessage(), ex.getErrorCode().message());
    }
}
