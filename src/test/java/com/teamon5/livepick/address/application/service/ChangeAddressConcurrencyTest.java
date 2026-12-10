package com.teamon5.livepick.address.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.address.adapter.out.persistence.AccountLockPersistenceAdapter;
import com.teamon5.livepick.address.adapter.out.persistence.AddressPersistenceAdapter;
import com.teamon5.livepick.address.application.port.in.AddAddressUseCase;
import com.teamon5.livepick.address.application.port.in.UpdateAddressUseCase;
import com.teamon5.livepick.address.application.view.AddressView;
import com.teamon5.livepick.address.domain.exception.AddressErrorCode;
import com.teamon5.livepick.profile.adapter.out.persistence.ProfileJpaEntity;
import com.teamon5.livepick.profile.adapter.out.persistence.ProfileJpaRepository;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.support.ConcurrentRunner;
import com.teamon5.livepick.support.MySqlIntegrationTest;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

@Import({
        AddAddressService.class,
        GetAddressesService.class,
        UpdateAddressService.class,
        DeleteAddressService.class,
        ChangeDefaultAddressService.class,
        AddressPersistenceAdapter.class,
        AccountLockPersistenceAdapter.class
})
class ChangeAddressConcurrencyTest extends MySqlIntegrationTest {

    @Autowired
    private AddAddressService addAddressService;

    @Autowired
    private GetAddressesService getAddressesService;

    @Autowired
    private UpdateAddressService updateAddressService;

    @Autowired
    private DeleteAddressService deleteAddressService;

    @Autowired
    private ChangeDefaultAddressService changeDefaultAddressService;

    @Autowired
    private ProfileJpaRepository profiles;

    private AccountUuid account;
    private AddressView home;
    private AddressView office;
    private AddressView parents;

    @BeforeEach
    void openProfileWithThreeAddresses() {
        account = AccountUuid.parse(UUID.randomUUID().toString());
        ProfileJpaEntity profile = ProfileJpaEntity.create(account.value(), Instant.now());
        profile.apply("u" + account.value().substring(0, 8), "구매자", null, null, Instant.now());
        profiles.saveAndFlush(profile);
        home = addAddressService.add(addCommand("집"));
        office = addAddressService.add(addCommand("회사"));
        parents = addAddressService.add(addCommand("본가"));
    }

    @Test
    void 서로_다른_배송지를_동시에_기본으로_바꿔도_기본은_하나다() throws Exception {
        List<Callable<AddressView>> requests = List.of(
                () -> changeDefaultAddressService.changeDefault(account, office.addressUuid()),
                () -> changeDefaultAddressService.changeDefault(account, parents.addressUuid()),
                () -> changeDefaultAddressService.changeDefault(account, office.addressUuid()),
                () -> changeDefaultAddressService.changeDefault(account, parents.addressUuid())
        );

        List<Throwable> results = ConcurrentRunner.run(requests);

        assertThat(results).containsOnlyNulls();
        List<AddressView> saved = getAddressesService.getAll(account);
        assertThat(saved).hasSize(3);
        assertThat(saved.stream().filter(AddressView::isDefault)).hasSize(1);
    }

    @Test
    void 기본_변경과_삭제가_동시에_와도_기본은_하나_남는다() throws Exception {
        List<Callable<Object>> requests = List.of(
                () -> changeDefaultAddressService.changeDefault(account, office.addressUuid()),
                () -> {
                    deleteAddressService.delete(account, office.addressUuid());
                    return null;
                }
        );

        List<Throwable> results = ConcurrentRunner.run(requests);

        assertThat(results.stream().filter(Objects::isNull)).hasSize(1);
        List<AddressView> saved = getAddressesService.getAll(account);
        assertThat(saved.stream().filter(AddressView::isDefault)).hasSize(1);
        assertThat(saved).hasSizeBetween(2, 3);
    }

    @Test
    void 수정하면서_기본으로_지정하면_기존_기본이_해제된다() {
        AddressView updated = updateAddressService.update(new UpdateAddressUseCase.Command(account,
                parents.addressUuid(), "ETC", "부모님댁", "김철수", "01098765432", "48058",
                "부산광역시 해운대구 센텀로 1", "", null, true));

        assertThat(updated.label()).isEqualTo("부모님댁");
        assertThat(updated.isDefault()).isTrue();
        List<AddressView> saved = getAddressesService.getAll(account);
        assertThat(saved).extracting(AddressView::addressUuid).first().isEqualTo(parents.addressUuid());
        assertThat(saved.stream().filter(AddressView::isDefault)).hasSize(1);
    }

    @Test
    void 기본_배송지는_삭제할_수_없다() {
        assertThatThrownBy(() -> deleteAddressService.delete(account, home.addressUuid()))
                .isInstanceOfSatisfying(BusinessException.class, ex -> assertThat(ex.getErrorCode())
                        .isEqualTo(AddressErrorCode.DEFAULT_ADDRESS_NOT_DELETABLE));
        assertThat(getAddressesService.getAll(account)).hasSize(3);
    }

    @Test
    void 기본이_아닌_배송지를_삭제하면_목록에서_빠진다() {
        deleteAddressService.delete(account, office.addressUuid());

        assertThat(getAddressesService.getAll(account)).extracting(AddressView::addressUuid)
                .containsExactly(home.addressUuid(), parents.addressUuid());
    }

    @Test
    void 다른_계정의_배송지는_찾을_수_없다() {
        AccountUuid other = AccountUuid.parse(UUID.randomUUID().toString());
        ProfileJpaEntity profile = ProfileJpaEntity.create(other.value(), Instant.now());
        profile.apply("u" + other.value().substring(0, 8), "구매자", null, null, Instant.now());
        profiles.saveAndFlush(profile);

        assertThatThrownBy(() -> changeDefaultAddressService.changeDefault(other, office.addressUuid()))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(AddressErrorCode.ADDRESS_NOT_FOUND));
        assertThatThrownBy(() -> deleteAddressService.delete(other, office.addressUuid()))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(AddressErrorCode.ADDRESS_NOT_FOUND));
    }

    private AddAddressUseCase.Command addCommand(String label) {
        return new AddAddressUseCase.Command(account, "HOME", label, "홍길동", "010-1234-5678", "06236",
                "서울특별시 강남구 테헤란로 1", "101호", null, false);
    }
}
