package com.teamon5.livepick.address.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.address.domain.exception.AddressErrorCode;
import org.junit.jupiter.api.Test;

class AddressDetailsTest {

    @Test
    void 휴대폰_번호는_하이픈을_빼고_숫자만_남긴다() {
        AddressDetails details = details("010-1234-5678", "06236", "우리집");

        assertThat(details.phone().value()).isEqualTo("01012345678");
    }

    @Test
    void 상세주소가_없으면_빈_문자열_요청사항이_비어_있으면_null이다() {
        AddressDetails details = AddressDetails.of(
                "HOME", " 우리집 ", "홍길동", "01012345678", "06236", "서울특별시 강남구 테헤란로 1", null, "  ");

        assertThat(details.label()).isEqualTo("우리집");
        assertThat(details.address2()).isEmpty();
        assertThat(details.deliveryMemo()).isNull();
    }

    @Test
    void 휴대폰_번호_형식이_틀리면_거절한다() {
        assertInvalid(() -> details("02-123-4567", "06236", "우리집"));
        assertInvalid(() -> details("010-12-34", "06236", "우리집"));
    }

    @Test
    void 우편번호는_숫자_5자리여야_한다() {
        assertInvalid(() -> details("01012345678", "1234", "우리집"));
        assertInvalid(() -> details("01012345678", "12a45", "우리집"));
    }

    @Test
    void 배송지_이름은_1자_이상_10자_이하여야_한다() {
        assertInvalid(() -> details("01012345678", "06236", " "));
        assertInvalid(() -> details("01012345678", "06236", "열한글자배송지이름입니다"));
        assertThat(details("01012345678", "06236", "열글자배송지이름이다").label()).hasSize(10);
    }

    @Test
    void 배송지_종류는_HOME_OFFICE_ETC만_받는다() {
        assertInvalid(() -> AddressDetails.of(
                "SCHOOL", "학교", "홍길동", "01012345678", "06236", "서울특별시 강남구 테헤란로 1", "", null));
    }

    private static AddressDetails details(String phone, String zipCode, String label) {
        return AddressDetails.of(
                "HOME", label, "홍길동", phone, zipCode, "서울특별시 강남구 테헤란로 1", "101호", "문 앞 부재 시 경비실 위탁");
    }

    private static void assertInvalid(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(AddressErrorCode.INVALID_ADDRESS);
    }
}
