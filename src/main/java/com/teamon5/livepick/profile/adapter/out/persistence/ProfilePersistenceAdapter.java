package com.teamon5.livepick.profile.adapter.out.persistence;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.application.port.out.LoadProfilePort;
import com.teamon5.livepick.profile.application.port.out.SaveProfilePort;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.model.Profile;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.profile.domain.vo.Contact;
import com.teamon5.livepick.profile.domain.vo.DisplayName;
import com.teamon5.livepick.profile.domain.vo.ImageRef;
import com.teamon5.livepick.profile.domain.vo.Nickname;
import java.time.Instant;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
public class ProfilePersistenceAdapter implements LoadProfilePort, SaveProfilePort {

    private final ProfileJpaRepository profiles;
    private final ProfileNicknameJpaRepository nicknames;

    public ProfilePersistenceAdapter(ProfileJpaRepository profiles, ProfileNicknameJpaRepository nicknames) {
        this.profiles = profiles;
        this.nicknames = nicknames;
    }

    @Override
    public Optional<Profile> findByAccountUuid(String accountUuid) {
        return profiles.findByAccountUuid(accountUuid).map(this::toDomain);
    }

    @Override
    public boolean nicknameTakenByOther(String nickname, String accountUuid) {
        return nicknames.existsByNicknameAndAccountUuidNot(nickname, accountUuid);
    }

    @Override
    public void save(Profile profile) {
        Instant now = Instant.now();
        registerNickname(profile.nickname().value(), profile.accountUuid().value(), now);
        ProfileJpaEntity entity = profiles.findByAccountUuid(profile.accountUuid().value())
                .orElseGet(() -> ProfileJpaEntity.create(profile.accountUuid().value(), now));
        entity.apply(
                profile.nickname().value(),
                profile.displayName().value(),
                profile.imageRef().value(),
                profile.contact().value(),
                now
        );
        try {
            profiles.saveAndFlush(entity);
        } catch (DataIntegrityViolationException ex) {
            if (profiles.existsByNicknameAndAccountUuidNot(profile.nickname().value(), profile.accountUuid().value())) {
                throw new BusinessException(ProfileErrorCode.DUPLICATE_NICKNAME, "nickname unique");
            }
            throw new BusinessException(ProfileErrorCode.PROFILE_SAVE_CONFLICT, "profile unique");
        }
    }

    // 이전 닉네임을 지우고 새 닉네임을 등록한다. 같은 닉네임을 동시에 등록하면 PK 가 하나만 받아 준다.
    private void registerNickname(String nickname, String accountUuid, Instant now) {
        Optional<ProfileNicknameJpaEntity> current = nicknames.findByAccountUuid(accountUuid);
        if (current.isPresent() && current.get().getNickname().equals(nickname)) {
            return;
        }
        current.ifPresent(row -> {
            nicknames.delete(row);
            nicknames.flush();
        });
        try {
            nicknames.saveAndFlush(ProfileNicknameJpaEntity.create(nickname, accountUuid, now));
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(ProfileErrorCode.DUPLICATE_NICKNAME, "nickname registry");
        }
    }

    private Profile toDomain(ProfileJpaEntity entity) {
        return Profile.restore(
                AccountUuid.parse(entity.getAccountUuid()),
                Nickname.of(entity.getNickname()),
                DisplayName.of(entity.getDisplayName()),
                ImageRef.of(entity.getImageRef()),
                Contact.of(entity.getContact())
        );
    }
}
