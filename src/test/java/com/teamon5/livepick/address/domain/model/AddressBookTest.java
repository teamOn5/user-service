package com.teamon5.livepick.address.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.address.domain.exception.AddressErrorCode;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AddressBookTest {

    private static final Instant T0 = Instant.parse("2026-12-11T00:00:00Z");

    private final AddressBook book = AddressBook.restore(AccountUuid.parse(UUID.randomUUID().toString()), List.of());

    @Test
    void 첫_배송지는_기본_요청이_없어도_기본이_된다() {
        Address first = book.add(details("집"), false, T0);

        assertThat(first.isDefault()).isTrue();
    }

    @Test
    void 두번째_배송지는_요청하지_않으면_기본이_아니다() {
        book.add(details("집"), false, T0);
        Address second = book.add(details("회사"), false, T0.plusSeconds(1));

        assertThat(second.isDefault()).isFalse();
        assertThat(defaultCount()).isEqualTo(1);
    }

    @Test
    void 기본으로_추가하면_기존_기본이_해제된다() {
        Address first = book.add(details("집"), false, T0);
        Address second = book.add(details("회사"), true, T0.plusSeconds(1));

        assertThat(second.isDefault()).isTrue();
        assertThat(first.isDefault()).isFalse();
        assertThat(defaultCount()).isEqualTo(1);
    }

    @Test
    void 네번째_배송지는_추가할_수_없다() {
        book.add(details("집"), false, T0);
        book.add(details("회사"), false, T0);
        book.add(details("기타"), false, T0);

        assertError(() -> book.add(details("넷째"), false, T0), AddressErrorCode.ADDRESS_LIMIT_EXCEEDED);
        assertThat(book.addresses()).hasSize(AddressBook.MAX_ADDRESSES);
    }

    @Test
    void 기본_배송지는_삭제할_수_없다() {
        Address only = book.add(details("집"), false, T0);

        assertError(() -> book.remove(only.addressUuid()), AddressErrorCode.DEFAULT_ADDRESS_NOT_DELETABLE);
        assertThat(book.addresses()).hasSize(1);
    }

    @Test
    void 기본이_아닌_배송지는_삭제할_수_있다() {
        book.add(details("집"), false, T0);
        Address second = book.add(details("회사"), false, T0);

        book.remove(second.addressUuid());

        assertThat(book.addresses()).extracting(Address::addressUuid).doesNotContain(second.addressUuid());
    }

    @Test
    void 기본을_바꾸면_기본은_하나뿐이다() {
        Address first = book.add(details("집"), false, T0);
        Address second = book.add(details("회사"), false, T0);

        book.changeDefault(second.addressUuid(), T0.plusSeconds(5));

        assertThat(second.isDefault()).isTrue();
        assertThat(first.isDefault()).isFalse();
        assertThat(first.updatedAt()).isEqualTo(T0.plusSeconds(5));
        assertThat(defaultCount()).isEqualTo(1);
    }

    @Test
    void 기본_배송지에_기본_해제를_보내도_기본이_유지된다() {
        Address first = book.add(details("집"), false, T0);

        book.update(first.addressUuid(), details("우리집"), false, T0.plusSeconds(1));

        assertThat(first.isDefault()).isTrue();
        assertThat(first.details().label()).isEqualTo("우리집");
    }

    @Test
    void 수정하면서_기본으로_만들_수_있다() {
        Address first = book.add(details("집"), false, T0);
        Address second = book.add(details("회사"), false, T0);

        book.update(second.addressUuid(), details("회사2"), true, T0.plusSeconds(1));

        assertThat(second.isDefault()).isTrue();
        assertThat(first.isDefault()).isFalse();
    }

    @Test
    void 없는_배송지는_수정_삭제_기본변경_모두_찾을_수_없다() {
        book.add(details("집"), false, T0);
        String unknown = UUID.randomUUID().toString();

        assertError(() -> book.update(unknown, details("x"), false, T0), AddressErrorCode.ADDRESS_NOT_FOUND);
        assertError(() -> book.remove(unknown), AddressErrorCode.ADDRESS_NOT_FOUND);
        assertError(() -> book.changeDefault(unknown, T0), AddressErrorCode.ADDRESS_NOT_FOUND);
        assertError(() -> book.remove(null), AddressErrorCode.ADDRESS_NOT_FOUND);
    }

    @Test
    void 목록은_기본이_먼저이고_나머지는_등록순이다() {
        Address first = book.add(details("집"), false, T0);
        Address second = book.add(details("회사"), false, T0.plusSeconds(1));
        Address third = book.add(details("기타"), true, T0.plusSeconds(2));

        assertThat(book.addresses()).extracting(Address::addressUuid)
                .containsExactly(third.addressUuid(), first.addressUuid(), second.addressUuid());
    }

    private long defaultCount() {
        return book.addresses().stream().filter(Address::isDefault).count();
    }

    private static AddressDetails details(String label) {
        return AddressDetails.of(
                "HOME", label, "홍길동", "010-1234-5678", "06236", "서울특별시 강남구 테헤란로 1", "101호", null);
    }

    private static void assertError(Runnable action, AddressErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(expected);
    }
}
