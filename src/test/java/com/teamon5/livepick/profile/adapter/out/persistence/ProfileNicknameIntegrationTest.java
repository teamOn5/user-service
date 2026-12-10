package com.teamon5.livepick.profile.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.application.port.in.OpenProfileUseCase;
import com.teamon5.livepick.profile.application.port.in.UpdateProfileUseCase;
import com.teamon5.livepick.profile.application.service.OpenProfileService;
import com.teamon5.livepick.profile.application.service.UpdateProfileService;
import com.teamon5.livepick.profile.application.view.ProfileView;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.model.ProfileType;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.support.ConcurrentRunner;
import com.teamon5.livepick.support.MySqlIntegrationTest;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

@Import({
        OpenProfileService.class,
        UpdateProfileService.class,
        ProfilePersistenceAdapter.class,
        ProfileOutboxPersistenceAdapter.class
})
class ProfileNicknameIntegrationTest extends MySqlIntegrationTest {

    @Autowired
    private OpenProfileService openProfileService;

    @Autowired
    private UpdateProfileService updateProfileService;

    @Autowired
    private ProfileNicknameJpaRepository nicknames;

    @Test
    void 다른_계정이_같은_닉네임을_동시에_선점하면_하나만_성공한다() throws Exception {
        String nickname = nickname();
        List<Callable<ProfileView>> requests = IntStream.range(0, 4)
                .mapToObj(i -> (Callable<ProfileView>) () -> openProfileService.open(
                        new OpenProfileUseCase.Command(
                                UUID.randomUUID().toString(), null, nickname, "회원", null)))
                .toList();

        List<Throwable> results = ConcurrentRunner.run(requests);

        assertThat(results.stream().filter(Objects::isNull)).hasSize(1);
        assertThat(results.stream().filter(Objects::nonNull)).hasSize(3)
                .allSatisfy(ex -> assertThat(ex).isInstanceOfSatisfying(BusinessException.class,
                        be -> assertThat(be.getErrorCode()).isEqualTo(ProfileErrorCode.DUPLICATE_NICKNAME)));
        assertThat(nicknames.findById(nickname)).isPresent();
    }

    @Test
    void 닉네임을_바꾸면_이전_닉네임을_다른_계정이_쓸_수_있다() {
        String before = nickname();
        String after = nickname();
        AccountUuid first = AccountUuid.parse(UUID.randomUUID().toString());
        openProfileService.open(new OpenProfileUseCase.Command(first.value(), null, before, "회원", null));

        updateProfileService.update(
                new UpdateProfileUseCase.Command(first, ProfileType.BUYER, after, "회원", null, null));
        ProfileView second = openProfileService.open(
                new OpenProfileUseCase.Command(UUID.randomUUID().toString(), null, before, "회원", null));

        assertThat(second.nickname()).isEqualTo(before);
        assertThat(nicknames.findById(after)).get()
                .extracting(ProfileNicknameJpaEntity::getAccountUuid).isEqualTo(first.value());
        assertThat(nicknames.findById(before)).get()
                .extracting(ProfileNicknameJpaEntity::getAccountUuid).isEqualTo(second.accountUuid());
    }

    @Test
    void 같은_닉네임으로_다시_저장하면_그대로_둔다() {
        String nickname = nickname();
        AccountUuid account = AccountUuid.parse(UUID.randomUUID().toString());
        openProfileService.open(new OpenProfileUseCase.Command(account.value(), null, nickname, "회원", null));

        ProfileView view = updateProfileService.update(
                new UpdateProfileUseCase.Command(account, ProfileType.BUYER, nickname, "새 이름", null, null));

        assertThat(view.displayName()).isEqualTo("새 이름");
        assertThat(nicknames.findByAccountUuid(account.value())).get()
                .extracting(ProfileNicknameJpaEntity::getNickname).isEqualTo(nickname);
    }

    @Test
    void 다른_계정이_쓰는_닉네임으로_바꾸면_409() {
        String taken = nickname();
        openProfileService.open(
                new OpenProfileUseCase.Command(UUID.randomUUID().toString(), null, taken, "회원", null));
        AccountUuid account = AccountUuid.parse(UUID.randomUUID().toString());
        String mine = nickname();
        openProfileService.open(new OpenProfileUseCase.Command(account.value(), null, mine, "회원", null));

        assertThatThrownBy(() -> updateProfileService.update(
                new UpdateProfileUseCase.Command(account, ProfileType.BUYER, taken, "회원", null, null)))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ProfileErrorCode.DUPLICATE_NICKNAME));
        assertThat(nicknames.findByAccountUuid(account.value())).get()
                .extracting(ProfileNicknameJpaEntity::getNickname).isEqualTo(mine);
    }

    private static String nickname() {
        return "n" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
