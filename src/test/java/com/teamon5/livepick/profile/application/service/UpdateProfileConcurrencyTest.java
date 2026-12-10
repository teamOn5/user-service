package com.teamon5.livepick.profile.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.profile.adapter.out.persistence.ProfileOutboxPersistenceAdapter;
import com.teamon5.livepick.profile.adapter.out.persistence.ProfilePersistenceAdapter;
import com.teamon5.livepick.profile.application.port.in.ChangeContactUseCase;
import com.teamon5.livepick.profile.application.port.in.OpenProfileUseCase;
import com.teamon5.livepick.profile.application.port.in.UpdateProfileUseCase.Command;
import com.teamon5.livepick.profile.application.view.ProfileView;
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
        UpdateProfileService.class,
        ChangeContactService.class,
        GetProfileService.class,
        ProfilePersistenceAdapter.class,
        ProfileOutboxPersistenceAdapter.class
})
class UpdateProfileConcurrencyTest extends MySqlIntegrationTest {

    @Autowired
    private OpenProfileService openProfileService;

    @Autowired
    private UpdateProfileService updateProfileService;

    @Autowired
    private ChangeContactService changeContactService;

    @Autowired
    private GetProfileService getProfileService;

    @Test
    void 같은_프로필의_다른_필드를_동시에_고치면_모두_남는다() throws Exception {
        AccountUuid account = AccountUuid.parse(UUID.randomUUID().toString());
        openProfileService.open(
                new OpenProfileUseCase.Command(account.value(), null, nickname(), "가입 이름", null));
        String renamed = nickname();
        List<Callable<ProfileView>> requests = List.of(
                () -> updateProfileService.update(new Command(account, ProfileType.BUYER, renamed, null, null, null)),
                () -> updateProfileService.update(new Command(account, ProfileType.BUYER, null, "새 이름", null, null)),
                () -> updateProfileService.update(
                        new Command(account, ProfileType.BUYER, null, null, "profiles/a.png", null)),
                () -> updateProfileService.update(
                        new Command(account, ProfileType.BUYER, null, null, null, "01012345678"))
        );

        List<Throwable> results = ConcurrentRunner.run(requests);

        assertThat(results).containsOnlyNulls();
        ProfileView saved = getProfileService.getMine(account, ProfileType.BUYER);
        assertThat(saved.nickname()).isEqualTo(renamed);
        assertThat(saved.displayName()).isEqualTo("새 이름");
        assertThat(saved.imageRef()).isEqualTo("profiles/a.png");
        assertThat(saved.contact()).isEqualTo("01012345678");
    }

    @Test
    void 번호_변경과_표시_이름_수정이_동시에_와도_둘_다_남는다() throws Exception {
        AccountUuid account = AccountUuid.parse(UUID.randomUUID().toString());
        openProfileService.open(
                new OpenProfileUseCase.Command(account.value(), null, nickname(), "가입 이름", null));
        List<Callable<ProfileView>> requests = List.of(
                () -> changeContactService.change(
                        new ChangeContactUseCase.Command(account, ProfileType.BUYER, "010-5555-6666")),
                () -> updateProfileService.update(new Command(account, ProfileType.BUYER, null, "새 이름", null, null)),
                () -> changeContactService.change(
                        new ChangeContactUseCase.Command(account, ProfileType.BUYER, "010-5555-6666")),
                () -> updateProfileService.update(new Command(account, ProfileType.BUYER, null, "새 이름", null, null))
        );

        List<Throwable> results = ConcurrentRunner.run(requests);

        assertThat(results).containsOnlyNulls();
        ProfileView saved = getProfileService.getMine(account, ProfileType.BUYER);
        assertThat(saved.contact()).isEqualTo("01055556666");
        assertThat(saved.displayName()).isEqualTo("새 이름");
    }

    private static String nickname() {
        return "c" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
