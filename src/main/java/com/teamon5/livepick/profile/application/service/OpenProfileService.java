package com.teamon5.livepick.profile.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.application.port.in.OpenProfileUseCase;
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
import com.teamon5.livepick.profile.domain.vo.Nickname;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OpenProfileService implements OpenProfileUseCase {

    private final LoadProfilePort loadProfilePort;
    private final SaveProfilePort saveProfilePort;
    private final ProfileOutboxPort profileOutboxPort;

    public OpenProfileService(
            LoadProfilePort loadProfilePort,
            SaveProfilePort saveProfilePort,
            ProfileOutboxPort profileOutboxPort
    ) {
        this.loadProfilePort = loadProfilePort;
        this.saveProfilePort = saveProfilePort;
        this.profileOutboxPort = profileOutboxPort;
    }

    @Override
    @Transactional
    public ProfileView open(Command command) {
        AccountUuid accountUuid = AccountUuid.parse(command.accountUuid());
        ProfileType type = ProfileType.forOpening(command.accountRole());
        Optional<Profile> existing = loadProfilePort.findByAccountUuid(accountUuid.value(), type);
        if (existing.isEmpty() && type == ProfileType.SELLER
                && loadProfilePort.findByAccountUuid(accountUuid.value(), ProfileType.BUYER).isPresent()) {
            existing = loadProfilePort.lockByAccountUuid(accountUuid.value(), type);
        }
        if (existing.isPresent()) {
            return ProfileView.from(existing.get());
        }
        Instant now = Instant.now();
        Profile profile = Profile.open(accountUuid, type);
        profile.change(
                Nickname.of(command.nickname()),
                DisplayName.of(command.displayName()),
                null,
                Contact.of(command.contact()),
                now
        );
        if (loadProfilePort.nicknameTakenByOther(profile.nickname().value(), accountUuid.value())) {
            throw new BusinessException(ProfileErrorCode.DUPLICATE_NICKNAME, profile.nickname().value());
        }
        saveProfilePort.save(profile);
        profileOutboxPort.append(ProfileEvent.opened(profile, now));
        return ProfileView.from(profile);
    }
}
