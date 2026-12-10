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
import com.teamon5.livepick.profile.domain.model.ProfileType;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.profile.domain.vo.Contact;
import com.teamon5.livepick.profile.domain.vo.DisplayName;
import com.teamon5.livepick.profile.domain.vo.ImageRef;
import com.teamon5.livepick.profile.domain.vo.Nickname;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class UpdateProfileServiceTest {

    private static final AccountUuid ACCOUNT = AccountUuid.parse("550e8400-e29b-41d4-a716-446655440000");
    private static final AccountUuid OTHER = AccountUuid.parse("550e8400-e29b-41d4-a716-446655440001");

    private final MemoryProfiles profiles = new MemoryProfiles();
    private final MemoryOutbox outbox = new MemoryOutbox();
    private final UpdateProfileService service = new UpdateProfileService(profiles, profiles, outbox);

    @Test
    void 보낸_값만_바꾸고_수정_이벤트를_남긴다() {
        profiles.put(ACCOUNT, ProfileType.BUYER, "닉네임", "표시", "media/1", "01012345678");

        ProfileView view = service.update(new Command(ACCOUNT, ProfileType.BUYER, null, "새 표시", null, null));

        assertEquals("닉네임", view.nickname());
        assertEquals("새 표시", view.displayName());
        assertEquals("media/1", view.imageRef());
        assertEquals("01012345678", view.contact());
        assertEquals(List.of(ProfileEvent.UPDATED), outbox.types());
    }

    @Test
    void 판매자는_판매자_프로필을_고친다() {
        profiles.put(ACCOUNT, ProfileType.SELLER, "판매자", "가게", null, null);

        ProfileView view = service.update(new Command(ACCOUNT, ProfileType.SELLER, "새판매자", null, null, null));

        assertEquals("새판매자", view.nickname());
        assertTrue(profiles.findByAccountUuid(ACCOUNT.value(), ProfileType.BUYER).isEmpty());
    }

    @Test
    void 프로필이_없으면_만들지_않고_404() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.update(new Command(ACCOUNT, ProfileType.BUYER, "닉네임", "표시", null, null)));

        assertEquals(ProfileErrorCode.PROFILE_NOT_FOUND, ex.getErrorCode());
        assertTrue(profiles.findByAccountUuid(ACCOUNT.value(), ProfileType.BUYER).isEmpty());
        assertTrue(outbox.types().isEmpty());
    }

    @Test
    void 닉네임이_겹치면_프로필과_아웃박스를_남기지_않는다() {
        profiles.put(OTHER, ProfileType.BUYER, "중복닉", "하나", null, null);
        profiles.put(ACCOUNT, ProfileType.BUYER, "내닉네임", "둘", null, null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.update(new Command(ACCOUNT, ProfileType.BUYER, "중복닉", null, null, null)));

        assertEquals(ProfileErrorCode.DUPLICATE_NICKNAME, ex.getErrorCode());
        assertEquals("중복닉", ex.getMessage());
        assertEquals("내닉네임",
                profiles.findByAccountUuid(ACCOUNT.value(), ProfileType.BUYER).orElseThrow().nickname().value());
        assertTrue(outbox.types().isEmpty());
    }

    private static final class MemoryProfiles implements LoadProfilePort, SaveProfilePort {
        private final Map<String, Profile> rows = new HashMap<>();

        void put(AccountUuid account, ProfileType type, String nickname, String displayName, String imageRef,
                String contact) {
            save(Profile.restore(account, type, Nickname.of(nickname), DisplayName.of(displayName),
                    ImageRef.of(imageRef), Contact.of(contact), Instant.now()));
        }

        @Override
        public Optional<Profile> findByAccountUuid(String accountUuid, ProfileType type) {
            Profile found = rows.get(type + accountUuid);
            return found == null ? Optional.empty() : Optional.of(copy(found));
        }

        @Override
        public Optional<Profile> lockByAccountUuid(String accountUuid, ProfileType type) {
            return findByAccountUuid(accountUuid, type);
        }

        @Override
        public boolean nicknameTakenByOther(String nickname, String accountUuid) {
            return rows.values().stream()
                    .anyMatch(profile -> profile.nickname().value().equals(nickname)
                            && !profile.accountUuid().value().equals(accountUuid));
        }

        @Override
        public void save(Profile profile) {
            rows.put(profile.type() + profile.accountUuid().value(), copy(profile));
        }

        private static Profile copy(Profile profile) {
            return Profile.restore(
                    profile.accountUuid(),
                    profile.type(),
                    profile.nickname(),
                    profile.displayName(),
                    profile.imageRef(),
                    profile.contact(),
                    profile.updatedAt()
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
