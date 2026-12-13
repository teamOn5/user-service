package com.teamon5.livepick.profile.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.address.adapter.out.persistence.AccountLockPersistenceAdapter;
import com.teamon5.livepick.address.adapter.out.persistence.AddressPersistenceAdapter;
import com.teamon5.livepick.address.application.port.in.AddAddressUseCase;
import com.teamon5.livepick.address.application.service.AddAddressService;
import com.teamon5.livepick.profile.application.port.in.OpenProfileUseCase;
import com.teamon5.livepick.profile.application.port.in.UpdateProfileUseCase;
import com.teamon5.livepick.profile.application.service.GetProfileService;
import com.teamon5.livepick.profile.application.service.OpenProfileService;
import com.teamon5.livepick.profile.application.service.UpdateProfileService;
import com.teamon5.livepick.profile.domain.model.ProfileType;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.support.ConcurrentRunner;
import com.teamon5.livepick.support.MySqlIntegrationTest;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

@Import({
        OpenProfileService.class,
        GetProfileService.class,
        UpdateProfileService.class,
        AddAddressService.class,
        ProfilePersistenceAdapter.class,
        ProfileOutboxPersistenceAdapter.class,
        AddressPersistenceAdapter.class,
        AccountLockPersistenceAdapter.class
})
class SellerProfileMoveIntegrationTest extends MySqlIntegrationTest {

    @Autowired
    private OpenProfileService openProfileService;

    @Autowired
    private GetProfileService getProfileService;

    @Autowired
    private UpdateProfileService updateProfileService;

    @Autowired
    private AddAddressService addAddressService;

    @Autowired
    private ProfileJpaRepository buyers;

    @Autowired
    private SellerProfileJpaRepository sellers;

    @Test
    void 구매자_테이블의_판매자를_동시에_옮겨도_한_번만_옮긴다() throws Exception {
        AccountUuid account = openWithoutRole();
        List<Callable<Object>> requests = List.of(
                () -> getProfileService.getMine(account, ProfileType.SELLER),
                () -> getProfileService.getMine(account, ProfileType.SELLER),
                () -> updateProfileService.update(
                        new UpdateProfileUseCase.Command(account, ProfileType.SELLER, null, "가게 이름", null, null)),
                () -> addAddressService.add(new AddAddressUseCase.Command(account, "OFFICE", "가게", "홍길동",
                        "01012345678", "06236", "서울특별시 강남구 테헤란로 1", "", null, false))
        );

        List<Throwable> results = ConcurrentRunner.run(requests);

        assertThat(results).containsOnlyNulls();
        assertThat(buyers.findByAccountUuid(account.value())).isEmpty();
        assertThat(sellers.findAll().stream().filter(row -> row.getAccountUuid().equals(account.value())))
                .singleElement()
                .extracting(ProfileColumns::getDisplayName).isEqualTo("가게 이름");
    }

    @Test
    void 판매자로_다시_열면_기존_구매자_행을_옮겨_돌려준다() {
        AccountUuid account = openWithoutRole();
        String nickname = buyers.findByAccountUuid(account.value()).orElseThrow().getNickname();

        var view = openProfileService.open(
                new OpenProfileUseCase.Command(account.value(), "SELLER", "n" + nickname, "다른 이름", null));

        assertThat(view.role()).isEqualTo("SELLER");
        assertThat(view.nickname()).isEqualTo(nickname);
        assertThat(buyers.findByAccountUuid(account.value())).isEmpty();
        assertThat(sellers.findByAccountUuid(account.value())).isPresent();
    }

    private AccountUuid openWithoutRole() {
        AccountUuid account = AccountUuid.parse(UUID.randomUUID().toString());
        String nickname = "m" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        openProfileService.open(new OpenProfileUseCase.Command(account.value(), null, nickname, "판매 회원", null));
        return account;
    }
}
