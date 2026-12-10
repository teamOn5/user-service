package com.teamon5.livepick.profile.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.application.port.in.ChangeContactUseCase;
import com.teamon5.livepick.profile.application.port.out.LoadProfilePort;
import com.teamon5.livepick.profile.application.port.out.ProfileOutboxPort;
import com.teamon5.livepick.profile.application.port.out.SaveProfilePort;
import com.teamon5.livepick.profile.application.view.ProfileView;
import com.teamon5.livepick.profile.domain.event.ProfileEvent;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.model.Profile;
import com.teamon5.livepick.profile.domain.vo.Contact;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChangeContactService implements ChangeContactUseCase {

    private final LoadProfilePort loadProfilePort;
    private final SaveProfilePort saveProfilePort;
    private final ProfileOutboxPort profileOutboxPort;

    public ChangeContactService(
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
    public ProfileView change(Command command) {
        Contact contact = Contact.mobile(command.contact());
        Profile profile = loadProfilePort.lockByAccountUuid(command.accountUuid().value(), command.type())
                .orElseThrow(() -> new BusinessException(ProfileErrorCode.PROFILE_NOT_FOUND, "missing-profile-row"));
        Instant now = Instant.now();
        profile.change(null, null, null, contact, now);
        saveProfilePort.save(profile);
        profileOutboxPort.append(ProfileEvent.updated(profile, now));
        return ProfileView.from(profile);
    }
}
