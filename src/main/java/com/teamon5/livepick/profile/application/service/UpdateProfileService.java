package com.teamon5.livepick.profile.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.application.port.in.UpdateProfileUseCase;
import com.teamon5.livepick.profile.application.port.out.LoadProfilePort;
import com.teamon5.livepick.profile.application.port.out.ProfileOutboxPort;
import com.teamon5.livepick.profile.application.port.out.SaveProfilePort;
import com.teamon5.livepick.profile.application.view.ProfileView;
import com.teamon5.livepick.profile.domain.event.ProfileEvent;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.model.Profile;
import com.teamon5.livepick.profile.domain.model.ProfileType;
import com.teamon5.livepick.profile.domain.vo.Contact;
import com.teamon5.livepick.profile.domain.vo.DisplayName;
import com.teamon5.livepick.profile.domain.vo.ImageRef;
import com.teamon5.livepick.profile.domain.vo.Nickname;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateProfileService implements UpdateProfileUseCase {

    private final LoadProfilePort loadProfilePort;
    private final SaveProfilePort saveProfilePort;
    private final ProfileOutboxPort profileOutboxPort;

    public UpdateProfileService(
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
    public ProfileView update(Command command) {
        Optional<Profile> existing = loadProfilePort.findByAccountUuid(
                command.accountUuid().value(), ProfileType.BUYER);
        Profile profile = existing.orElseGet(() -> Profile.open(command.accountUuid(), ProfileType.BUYER));
        boolean opened = existing.isEmpty();
        profile.change(
                Nickname.of(command.nickname()),
                DisplayName.of(command.displayName()),
                ImageRef.of(command.imageRef()),
                Contact.of(command.contact())
        );
        if (loadProfilePort.nicknameTakenByOther(profile.nickname().value(), command.accountUuid().value())) {
            throw new BusinessException(ProfileErrorCode.DUPLICATE_NICKNAME, profile.nickname().value());
        }
        saveProfilePort.save(profile);
        Instant now = Instant.now();
        profileOutboxPort.append(opened
                ? ProfileEvent.opened(profile, now)
                : ProfileEvent.updated(profile, now));
        return ProfileView.from(profile);
    }
}
