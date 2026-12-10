package com.teamon5.livepick.profile.domain.model;

import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.profile.domain.vo.Contact;
import com.teamon5.livepick.profile.domain.vo.DisplayName;
import com.teamon5.livepick.profile.domain.vo.ImageRef;
import com.teamon5.livepick.profile.domain.vo.Nickname;
import java.util.Objects;

public final class Profile {

    private final AccountUuid accountUuid;
    private final ProfileType type;
    private Nickname nickname;
    private DisplayName displayName;
    private ImageRef imageRef;
    private Contact contact;

    private Profile(
            AccountUuid accountUuid,
            ProfileType type,
            Nickname nickname,
            DisplayName displayName,
            ImageRef imageRef,
            Contact contact
    ) {
        this.accountUuid = Objects.requireNonNull(accountUuid, "accountUuid");
        this.type = Objects.requireNonNull(type, "type");
        this.nickname = nickname;
        this.displayName = displayName;
        this.imageRef = imageRef == null ? ImageRef.of(null) : imageRef;
        this.contact = contact == null ? Contact.of(null) : contact;
    }

    public static Profile open(AccountUuid accountUuid, ProfileType type) {
        return new Profile(accountUuid, type, null, null, ImageRef.of(null), Contact.of(null));
    }

    public static Profile restore(
            AccountUuid accountUuid,
            ProfileType type,
            Nickname nickname,
            DisplayName displayName,
            ImageRef imageRef,
            Contact contact
    ) {
        return new Profile(accountUuid, type, nickname, displayName, imageRef, contact);
    }

    public void change(Nickname nickname, DisplayName displayName, ImageRef imageRef, Contact contact) {
        this.nickname = Objects.requireNonNull(nickname, "nickname");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.imageRef = imageRef == null ? ImageRef.of(null) : imageRef;
        this.contact = contact == null ? Contact.of(null) : contact;
    }

    public AccountUuid accountUuid() {
        return accountUuid;
    }

    public ProfileType type() {
        return type;
    }

    public Nickname nickname() {
        return nickname;
    }

    public DisplayName displayName() {
        return displayName;
    }

    public ImageRef imageRef() {
        return imageRef;
    }

    public Contact contact() {
        return contact;
    }
}
