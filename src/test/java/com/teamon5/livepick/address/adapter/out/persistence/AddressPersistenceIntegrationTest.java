package com.teamon5.livepick.address.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.teamon5.livepick.address.domain.model.Address;
import com.teamon5.livepick.address.domain.model.AddressBook;
import com.teamon5.livepick.address.domain.model.AddressDetails;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.support.MySqlIntegrationTest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Import(AddressPersistenceAdapter.class)
class AddressPersistenceIntegrationTest extends MySqlIntegrationTest {

    @Autowired
    private AddressPersistenceAdapter adapter;

    @Autowired
    private AddressJpaRepository repository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private final AccountUuid account = AccountUuid.parse(UUID.randomUUID().toString());
    private final Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);

    @Test
    void 저장한_배송지를_그대로_다시_불러온다() {
        String uuid = change(book -> book.add(AddressDetails.of("OFFICE", "회사", "홍길동", "010-1234-5678",
                "06236", "서울특별시 강남구 테헤란로 1", "", "문 앞 부재 시 경비실 위탁"), false, now));

        Address loaded = adapter.load(account).find(uuid).orElseThrow();

        assertThat(loaded.isDefault()).isTrue();
        assertThat(loaded.details().kind().name()).isEqualTo("OFFICE");
        assertThat(loaded.details().phone().value()).isEqualTo("01012345678");
        assertThat(loaded.details().address2()).isEmpty();
        assertThat(loaded.details().deliveryMemo()).isEqualTo("문 앞 부재 시 경비실 위탁");
        assertThat(loaded.createdAt()).isEqualTo(now);
    }

    @Test
    void 기본을_다른_배송지로_바꿔도_저장된다() {
        String first = change(book -> book.add(details("집"), false, now));
        String second = change(book -> book.add(details("회사"), false, now));

        change(book -> book.changeDefault(second, now.plusSeconds(1)));

        AddressBook loaded = adapter.load(account);
        assertThat(loaded.defaultAddress()).map(Address::addressUuid).contains(second);
        assertThat(loaded.find(first)).map(Address::isDefault).contains(false);
    }

    @Test
    void 새_배송지를_기본으로_추가해도_저장된다() {
        String first = change(book -> book.add(details("집"), false, now));
        String second = change(book -> book.add(details("회사"), true, now));

        AddressBook loaded = adapter.load(account);
        assertThat(loaded.defaultAddress()).map(Address::addressUuid).contains(second);
        assertThat(loaded.find(first)).map(Address::isDefault).contains(false);
    }

    @Test
    void 삭제한_배송지는_DB에서도_지워진다() {
        change(book -> book.add(details("집"), false, now));
        String second = change(book -> book.add(details("회사"), false, now));

        change(book -> {
            book.remove(second);
            return second;
        });

        assertThat(adapter.load(account).addresses()).hasSize(1);
        assertThat(repository.findAllByAccountUuidOrderByIdAsc(account.value()))
                .extracting(AddressJpaEntity::getAddressUuid).doesNotContain(second);
    }

    @Test
    void 다른_계정의_배송지는_불러오지_않는다() {
        change(book -> book.add(details("집"), false, now));

        AddressBook other = adapter.load(AccountUuid.parse(UUID.randomUUID().toString()));

        assertThat(other.addresses()).isEmpty();
    }

    @Test
    void 같은_계정에_기본_배송지_두개는_DB가_거절한다() {
        repository.saveAndFlush(defaultEntity());

        assertThatThrownBy(() -> repository.saveAndFlush(defaultEntity()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private String change(Function<AddressBook, Object> action) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            AddressBook book = adapter.load(account);
            Object result = action.apply(book);
            adapter.save(book);
            return result instanceof Address address ? address.addressUuid() : String.valueOf(result);
        });
    }

    private AddressJpaEntity defaultEntity() {
        AddressJpaEntity entity = AddressJpaEntity.create(UUID.randomUUID().toString(), account.value(), now);
        entity.apply("HOME", "집", "홍길동", "01012345678", "06236", "서울", "", null, true, now);
        return entity;
    }

    private static AddressDetails details(String label) {
        return AddressDetails.of(
                "HOME", label, "홍길동", "01012345678", "06236", "서울특별시 강남구 테헤란로 1", "101호", null);
    }
}
