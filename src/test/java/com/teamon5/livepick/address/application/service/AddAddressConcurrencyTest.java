package com.teamon5.livepick.address.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.address.adapter.out.persistence.AccountLockPersistenceAdapter;
import com.teamon5.livepick.address.adapter.out.persistence.AddressPersistenceAdapter;
import com.teamon5.livepick.address.application.port.in.AddAddressUseCase;
import com.teamon5.livepick.address.application.view.AddressView;
import com.teamon5.livepick.address.domain.exception.AddressErrorCode;
import com.teamon5.livepick.profile.adapter.out.persistence.ProfileJpaEntity;
import com.teamon5.livepick.profile.adapter.out.persistence.ProfileJpaRepository;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.support.ConcurrentRunner;
import com.teamon5.livepick.support.MySqlIntegrationTest;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

@Import({
        AddAddressService.class,
        GetAddressesService.class,
        AddressPersistenceAdapter.class,
        AccountLockPersistenceAdapter.class
})
class AddAddressConcurrencyTest extends MySqlIntegrationTest {

    @Autowired
    private AddAddressService addAddressService;

    @Autowired
    private GetAddressesService getAddressesService;

    @Autowired
    private ProfileJpaRepository profiles;

    private AccountUuid account;

    @BeforeEach
    void openProfile() {
        account = AccountUuid.parse(UUID.randomUUID().toString());
        ProfileJpaEntity profile = ProfileJpaEntity.create(account.value(), Instant.now());
        profile.apply("u" + account.value().substring(0, 8), "구매자", null, null, Instant.now());
        profiles.saveAndFlush(profile);
    }

    @Test
    void 같은_계정이_동시에_4건을_추가하면_3건만_저장된다() throws Exception {
        List<Callable<AddressView>> requests = IntStream.range(0, 4)
                .mapToObj(i -> (Callable<AddressView>) () -> addAddressService.add(command("배송지" + i, false)))
                .toList();

        List<Throwable> results = ConcurrentRunner.run(requests);

        assertThat(results.stream().filter(Objects::isNull)).hasSize(3);
        assertThat(results.stream().filter(Objects::nonNull))
                .singleElement()
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(AddressErrorCode.ADDRESS_LIMIT_EXCEEDED));
        List<AddressView> saved = getAddressesService.getAll(account);
        assertThat(saved).hasSize(3);
        assertThat(saved.stream().filter(AddressView::isDefault)).hasSize(1);
    }

    @Test
    void 동시에_기본으로_추가해도_기본은_하나다() throws Exception {
        List<Callable<AddressView>> requests = IntStream.range(0, 3)
                .mapToObj(i -> (Callable<AddressView>) () -> addAddressService.add(command("기본" + i, true)))
                .toList();

        List<Throwable> results = ConcurrentRunner.run(requests);

        assertThat(results).containsOnlyNulls();
        assertThat(getAddressesService.getAll(account).stream().filter(AddressView::isDefault)).hasSize(1);
    }

    @Test
    void 첫_배송지는_기본이_되고_목록은_기본이_먼저다() {
        AddressView first = addAddressService.add(command("집", false));
        AddressView second = addAddressService.add(command("회사", true));

        assertThat(first.isDefault()).isTrue();
        assertThat(getAddressesService.getAll(account)).extracting(AddressView::addressUuid)
                .containsExactly(second.addressUuid(), first.addressUuid());
    }

    @Test
    void 프로필이_없는_계정은_추가할_수_없다() {
        AccountUuid stranger = AccountUuid.parse(UUID.randomUUID().toString());

        assertThatThrownBy(() -> addAddressService.add(new AddAddressUseCase.Command(stranger, "HOME", "집",
                "홍길동", "01012345678", "06236", "서울특별시 강남구 테헤란로 1", "", null, false)))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ProfileErrorCode.PROFILE_NOT_FOUND));
    }

    private AddAddressUseCase.Command command(String label, boolean makeDefault) {
        return new AddAddressUseCase.Command(account, "HOME", label, "홍길동", "010-1234-5678", "06236",
                "서울특별시 강남구 테헤란로 1", "101호", "문 앞 부재 시 경비실 위탁", makeDefault);
    }
}
