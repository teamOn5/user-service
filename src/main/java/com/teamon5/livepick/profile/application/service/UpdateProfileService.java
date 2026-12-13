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
import com.teamon5.livepick.profile.domain.vo.Contact;
import com.teamon5.livepick.profile.domain.vo.DisplayName;
import com.teamon5.livepick.profile.domain.vo.ImageRef;
import com.teamon5.livepick.profile.domain.vo.Nickname;
import java.time.Instant;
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
        Nickname nickname = command.nickname() == null ? null : Nickname.of(command.nickname());
        DisplayName displayName = command.displayName() == null ? null : DisplayName.of(command.displayName());
        ImageRef imageRef = command.imageRef() == null ? null : ImageRef.of(command.imageRef());
        Contact contact = command.contact() == null ? null : Contact.of(command.contact());
        String accountUuid = command.accountUuid().value();

        Profile profile = loadProfilePort.lockByAccountUuid(accountUuid, command.type())
                .orElseThrow(() -> new BusinessException(ProfileErrorCode.PROFILE_NOT_FOUND, "missing-profile-row"));
        if (nickname != null && loadProfilePort.nicknameTakenByOther(nickname.value(), accountUuid)) {
            throw new BusinessException(ProfileErrorCode.DUPLICATE_NICKNAME, nickname.value());
        }
        Instant now = Instant.now();
        profile.change(nickname, displayName, imageRef, contact, now);
        saveProfilePort.save(profile);
        profileOutboxPort.append(ProfileEvent.updated(profile, now));
        return ProfileView.from(profile);
    }
}
