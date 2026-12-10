package com.teamon5.livepick.profile.domain.vo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ContactTest {

    @Test
    void 휴대폰_번호는_하이픈과_공백을_빼고_숫자만_남긴다() {
        assertThat(Contact.mobile("010-1234-5678").value()).isEqualTo("01012345678");
        assertThat(Contact.mobile(" 011 234 5678 ").value()).isEqualTo("0112345678");
        assertThat(Contact.mobile("01912345678").value()).isEqualTo("01912345678");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"02-123-4567", "012-1234-5678", "010-123-456", "010-1234-56789", "010-abcd-5678", " "})
    void 휴대폰_번호가_아니면_PROFILE4006(String raw) {
        assertThatThrownBy(() -> Contact.mobile(raw))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ProfileErrorCode.INVALID_CONTACT));
    }

    @Test
    void 기존_값_읽기는_형식을_보지_않는다() {
        assertThat(Contact.of("02-123-4567").value()).isEqualTo("02-123-4567");
    }
}
