package com.teamon5.livepick.profile.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.profile.domain.vo.Contact;
import com.teamon5.livepick.profile.domain.vo.DisplayName;
import com.teamon5.livepick.profile.domain.vo.GradeLabel;
import com.teamon5.livepick.profile.domain.vo.ImageRef;
import com.teamon5.livepick.profile.domain.vo.Nickname;
import org.junit.jupiter.api.Test;

class ProfileTest {

    private static final String ACCOUNT_ID = "550e8400-e29b-41d4-a716-446655440000";

    @Test
    void 프로필_수정은_등급_표시를_바꾸지_않는다() {
        Profile profile = Profile.open(AccountUuid.parse(ACCOUNT_ID));
        profile.copyGradeLabel(GradeLabel.of("GOLD"));

        profile.change(
                Nickname.of("닉네임"),
                DisplayName.of("표시 이름"),
                ImageRef.of("media/1"),
                Contact.of("010-1234-5678")
        );

        assertEquals("GOLD", profile.gradeLabel().value());
        assertEquals("닉네임", profile.nickname().value());
        assertEquals("010-1234-5678", profile.contact().value());
    }

    @Test
    void 평문_로그인_아이디는_계정_식별자가_아니다() {
        BusinessException ex = assertThrows(BusinessException.class, () -> AccountUuid.parse("livepick-user"));
        assertEquals(ProfileErrorCode.ACCOUNT_ID_INVALID, ex.getErrorCode());
        assertEquals(ProfileErrorCode.ACCOUNT_ID_INVALID.message(), "계정 식별자 형식이 올바르지 않습니다.");
        assertNotEquals(ex.getMessage(), ex.getErrorCode().message());
    }
}
