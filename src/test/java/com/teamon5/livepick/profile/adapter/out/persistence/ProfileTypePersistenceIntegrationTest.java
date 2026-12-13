package com.teamon5.livepick.profile.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.model.Profile;
import com.teamon5.livepick.profile.domain.model.ProfileType;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.profile.domain.vo.Contact;
import com.teamon5.livepick.profile.domain.vo.DisplayName;
import com.teamon5.livepick.profile.domain.vo.ImageRef;
import com.teamon5.livepick.profile.domain.vo.Nickname;
import com.teamon5.livepick.support.MySqlIntegrationTest;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Import(ProfilePersistenceAdapter.class)
class ProfileTypePersistenceIntegrationTest extends MySqlIntegrationTest {

    @Autowired
    private ProfilePersistenceAdapter adapter;

    @Autowired
    private ProfileJpaRepository buyers;

    @Autowired
    private SellerProfileJpaRepository sellers;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    @Test
    void 판매자_프로필은_판매자_테이블에만_저장된다() {
        AccountUuid account = AccountUuid.parse(UUID.randomUUID().toString());
        String nickname = nickname();

        save(account, ProfileType.SELLER, nickname);

        assertThat(sellers.findByAccountUuid(account.value())).isPresent();
        assertThat(buyers.findByAccountUuid(account.value())).isEmpty();
        assertThat(load(account, ProfileType.SELLER)).get()
                .satisfies(profile -> {
                    assertThat(profile.type()).isEqualTo(ProfileType.SELLER);
                    assertThat(profile.nickname().value()).isEqualTo(nickname);
                });
        assertThat(load(account, ProfileType.BUYER)).isEmpty();
    }

    @Test
    void 구매자가_쓰는_닉네임을_판매자가_쓸_수_없다() {
        String nickname = nickname();
        save(AccountUuid.parse(UUID.randomUUID().toString()), ProfileType.BUYER, nickname);
        AccountUuid seller = AccountUuid.parse(UUID.randomUUID().toString());

        assertThat(adapter.nicknameTakenByOther(nickname, seller.value())).isTrue();
        assertThatThrownBy(() -> save(seller, ProfileType.SELLER, nickname))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ProfileErrorCode.DUPLICATE_NICKNAME));
        assertThat(sellers.findByAccountUuid(seller.value())).isEmpty();
    }

    @Test
    void 판매자가_쓰는_닉네임을_구매자가_쓸_수_없다() {
        String nickname = nickname();
        save(AccountUuid.parse(UUID.randomUUID().toString()), ProfileType.SELLER, nickname);
        AccountUuid buyer = AccountUuid.parse(UUID.randomUUID().toString());

        assertThatThrownBy(() -> save(buyer, ProfileType.BUYER, nickname))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ProfileErrorCode.DUPLICATE_NICKNAME));
        assertThat(buyers.findByAccountUuid(buyer.value())).isEmpty();
    }

    @Test
    void 판매자_프로필을_수정하면_같은_행이_바뀐다() {
        AccountUuid account = AccountUuid.parse(UUID.randomUUID().toString());
        save(account, ProfileType.SELLER, nickname());
        String renamed = nickname();

        save(account, ProfileType.SELLER, renamed);

        assertThat(sellers.findAll().stream().filter(row -> row.getAccountUuid().equals(account.value())))
                .singleElement()
                .extracting(ProfileColumns::getNickname).isEqualTo(renamed);
    }

    private Optional<Profile> load(AccountUuid account, ProfileType type) {
        return tx.execute(status -> adapter.lockByAccountUuid(account.value(), type));
    }

    private void save(AccountUuid account, ProfileType type, String nickname) {
        tx.executeWithoutResult(status -> {
            Profile profile = adapter.lockByAccountUuid(account.value(), type)
                    .orElseGet(() -> Profile.open(account, type));
            profile.change(Nickname.of(nickname), DisplayName.of("판매 회원"), ImageRef.of(null), Contact.of(null),
                    Instant.now());
            adapter.save(profile);
        });
    }

    private static String nickname() {
        return "s" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
