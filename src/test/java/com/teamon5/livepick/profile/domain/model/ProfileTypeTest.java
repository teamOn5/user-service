package com.teamon5.livepick.profile.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProfileTypeTest {

    @Test
    void MEMBER는_구매자_SELLER는_판매자다() {
        assertThat(ProfileType.fromRole("MEMBER")).isEqualTo(ProfileType.BUYER);
        assertThat(ProfileType.fromRole("SELLER")).isEqualTo(ProfileType.SELLER);
        assertThat(ProfileType.BUYER.role()).isEqualTo("MEMBER");
        assertThat(ProfileType.SELLER.role()).isEqualTo("SELLER");
    }

    @Test
    void 역할이_없으면_구매자로_본다() {
        assertThat(ProfileType.fromRole(null)).isEqualTo(ProfileType.BUYER);
        assertThat(ProfileType.fromRole(" ")).isEqualTo(ProfileType.BUYER);
    }

    @ParameterizedTest
    @ValueSource(strings = {"MANAGER", "ADMIN", "member"})
    void MANAGER와_모르는_역할은_403(String role) {
        assertThatThrownBy(() -> ProfileType.fromRole(role))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ProfileErrorCode.MYPAGE_FORBIDDEN_ROLE));
    }

    @Test
    void 개설_역할이_없으면_구매자로_연다() {
        assertThat(ProfileType.forOpening(null)).isEqualTo(ProfileType.BUYER);
        assertThat(ProfileType.forOpening("MEMBER")).isEqualTo(ProfileType.BUYER);
        assertThat(ProfileType.forOpening("SELLER")).isEqualTo(ProfileType.SELLER);
    }

    @ParameterizedTest
    @ValueSource(strings = {"MANAGER", "ADMIN"})
    void MANAGER와_모르는_역할로는_프로필을_열지_않는다(String role) {
        assertThatThrownBy(() -> ProfileType.forOpening(role))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ProfileErrorCode.INVALID_ACCOUNT_ROLE));
    }
}
