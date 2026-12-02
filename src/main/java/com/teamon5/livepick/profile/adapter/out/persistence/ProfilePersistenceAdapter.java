package com.teamon5.livepick.profile.adapter.out.persistence;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.application.port.out.LoadProfilePort;
import com.teamon5.livepick.profile.application.port.out.SaveProfilePort;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.model.Profile;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.profile.domain.vo.Contact;
import com.teamon5.livepick.profile.domain.vo.DisplayName;
import com.teamon5.livepick.profile.domain.vo.GradeLabel;
import com.teamon5.livepick.profile.domain.vo.ImageRef;
import com.teamon5.livepick.profile.domain.vo.Nickname;
import java.time.Instant;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
public class ProfilePersistenceAdapter implements LoadProfilePort, SaveProfilePort {

    private final ProfileJpaRepository profiles;

    public ProfilePersistenceAdapter(ProfileJpaRepository profiles) {
        this.profiles = profiles;
    }

    @Override
    public Optional<Profile> findByAccountUuid(String accountUuid) {
        return profiles.findByAccountUuid(accountUuid).map(this::toDomain);
    }

    @Override
    public boolean nicknameTakenByOther(String nickname, String accountUuid) {
        return profiles.existsByNicknameAndAccountUuidNot(nickname, accountUuid);
    }

    @Override
    public void save(Profile profile) {
        Instant now = Instant.now();
        ProfileJpaEntity entity = profiles.findByAccountUuid(profile.accountUuid().value())
                .orElseGet(() -> ProfileJpaEntity.create(profile.accountUuid().value(), now));
        entity.apply(
                profile.nickname().value(),
                profile.displayName().value(),
                profile.imageRef().value(),
                profile.gradeLabel().value(),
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

    private Profile toDomain(ProfileJpaEntity entity) {
        return Profile.restore(
                AccountUuid.parse(entity.getAccountUuid()),
                Nickname.of(entity.getNickname()),
                DisplayName.of(entity.getDisplayName()),
                ImageRef.of(entity.getImageRef()),
                GradeLabel.of(entity.getGradeLabel()),
                Contact.of(entity.getContact())
        );
    }
}
