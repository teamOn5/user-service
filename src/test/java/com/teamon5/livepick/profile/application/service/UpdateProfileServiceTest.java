package com.teamon5.livepick.profile.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.application.port.in.UpdateProfileUseCase.Command;
import com.teamon5.livepick.profile.application.port.out.LoadProfilePort;
import com.teamon5.livepick.profile.application.port.out.ProfileOutboxPort;
import com.teamon5.livepick.profile.application.port.out.SaveProfilePort;
import com.teamon5.livepick.profile.application.view.ProfileView;
import com.teamon5.livepick.profile.domain.event.ProfileEvent;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.model.Profile;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class UpdateProfileServiceTest {

    @Test
    void 첫_수정은_프로필과_아웃박스를_같이_남긴다() {
        MemoryProfiles profiles = new MemoryProfiles();
        MemoryOutbox outbox = new MemoryOutbox();
        UpdateProfileService service = new UpdateProfileService(profiles, profiles, outbox);
        AccountUuid accountUuid = AccountUuid.parse("550e8400-e29b-41d4-a716-446655440000");

        ProfileView view = service.update(new Command(accountUuid, "닉네임", "표시", null, "010"));

        assertEquals("닉네임", view.nickname());
        assertEquals(null, view.gradeLabel());
        assertEquals(List.of(ProfileEvent.OPENED), outbox.types());
    }

    @Test
    void 등급_표시_복사는_수정으로_덮이지_않는다() {
        MemoryProfiles profiles = new MemoryProfiles();
        MemoryOutbox outbox = new MemoryOutbox();
        UpdateProfileService update = new UpdateProfileService(profiles, profiles, outbox);
        CopyGradeLabelService copy = new CopyGradeLabelService(profiles, profiles, outbox);
        AccountUuid accountUuid = AccountUuid.parse("550e8400-e29b-41d4-a716-446655440001");
        update.update(new Command(accountUuid, "닉네임", "표시", null, null));

        copy.copy(accountUuid, "GOLD");
        ProfileView view = update.update(new Command(accountUuid, "새닉네임", "새 표시", "media/2", "010-1"));

        assertEquals("GOLD", view.gradeLabel());
        assertEquals("새닉네임", view.nickname());
        assertEquals(
                List.of(ProfileEvent.OPENED, ProfileEvent.GRADE_LABEL_COPIED, ProfileEvent.UPDATED),
                outbox.types()
        );
    }

    @Test
    void 닉네임이_겹치면_프로필과_아웃박스를_남기지_않는다() {
        MemoryProfiles profiles = new MemoryProfiles();
        MemoryOutbox outbox = new MemoryOutbox();
        UpdateProfileService service = new UpdateProfileService(profiles, profiles, outbox);
        service.update(new Command(AccountUuid.parse("550e8400-e29b-41d4-a716-446655440010"), "중복닉", "하나", null, null));
        int events = outbox.types().size();

        BusinessException ex = assertThrows(BusinessException.class, () -> service.update(
                new Command(AccountUuid.parse("550e8400-e29b-41d4-a716-446655440011"), "중복닉", "둘", null, null)
        ));

        assertEquals(ProfileErrorCode.DUPLICATE_NICKNAME, ex.getErrorCode());
        assertEquals("이미 사용 중인 닉네임입니다.", ex.getErrorCode().message());
        assertTrue(ex.getMessage().equals("중복닉"));
        assertEquals(events, outbox.types().size());
        assertTrue(profiles.findByAccountUuid("550e8400-e29b-41d4-a716-446655440011").isEmpty());
    }

    private static final class MemoryProfiles implements LoadProfilePort, SaveProfilePort {
        private final Map<String, Profile> rows = new HashMap<>();

        @Override
        public Optional<Profile> findByAccountUuid(String accountUuid) {
            Profile found = rows.get(accountUuid);
            return found == null ? Optional.empty() : Optional.of(copy(found));
        }

        @Override
        public boolean nicknameTakenByOther(String nickname, String accountUuid) {
            return rows.values().stream()
                    .anyMatch(profile -> profile.nickname() != null
                            && profile.nickname().value().equals(nickname)
                            && !profile.accountUuid().value().equals(accountUuid));
        }

        @Override
        public void save(Profile profile) {
            rows.put(profile.accountUuid().value(), copy(profile));
        }

        private static Profile copy(Profile profile) {
            return Profile.restore(
                    profile.accountUuid(),
                    profile.nickname(),
                    profile.displayName(),
                    profile.imageRef(),
                    profile.gradeLabel(),
                    profile.contact()
            );
        }
    }

    private static final class MemoryOutbox implements ProfileOutboxPort {
        private final List<ProfileEvent> events = new ArrayList<>();

        @Override
        public void append(ProfileEvent event) {
            events.add(event);
        }

        private List<String> types() {
            return events.stream().map(ProfileEvent::type).toList();
        }
    }
}
