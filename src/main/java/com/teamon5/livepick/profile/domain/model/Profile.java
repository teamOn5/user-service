package com.teamon5.livepick.profile.domain.model;

import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.profile.domain.vo.Contact;
import com.teamon5.livepick.profile.domain.vo.DisplayName;
import com.teamon5.livepick.profile.domain.vo.ImageRef;
import com.teamon5.livepick.profile.domain.vo.Nickname;
import java.time.Instant;
import java.util.Objects;

public final class Profile {

    private final AccountUuid accountUuid;
    private final ProfileType type;
    private Nickname nickname;
    private DisplayName displayName;
    private ImageRef imageRef;
    private Contact contact;
    private Instant updatedAt;

    private Profile(
            AccountUuid accountUuid,
            ProfileType type,
            Nickname nickname,
            DisplayName displayName,
            ImageRef imageRef,
            Contact contact,
            Instant updatedAt
    ) {
        this.accountUuid = Objects.requireNonNull(accountUuid, "accountUuid");
        this.type = Objects.requireNonNull(type, "type");
        this.nickname = nickname;
        this.displayName = displayName;
        this.imageRef = imageRef == null ? ImageRef.of(null) : imageRef;
        this.contact = contact == null ? Contact.of(null) : contact;
        this.updatedAt = updatedAt;
    }

    public static Profile open(AccountUuid accountUuid, ProfileType type) {
        return new Profile(accountUuid, type, null, null, ImageRef.of(null), Contact.of(null), null);
    }

    public static Profile restore(
            AccountUuid accountUuid,
            ProfileType type,
            Nickname nickname,
            DisplayName displayName,
            ImageRef imageRef,
            Contact contact,
            Instant updatedAt
    ) {
        return new Profile(accountUuid, type, nickname, displayName, imageRef, contact, updatedAt);
    }

    // 부분 수정: null 로 넘긴 값은 그대로 둔다. 비우려면 빈 값으로 만든 VO 를 넘긴다.
    public void change(Nickname nickname, DisplayName displayName, ImageRef imageRef, Contact contact, Instant now) {
        if (nickname != null) {
            this.nickname = nickname;
        }
        if (displayName != null) {
            this.displayName = displayName;
        }
        if (imageRef != null) {
            this.imageRef = imageRef;
        }
        if (contact != null) {
            this.contact = contact;
        }
        Objects.requireNonNull(this.nickname, "nickname");
        Objects.requireNonNull(this.displayName, "displayName");
        this.updatedAt = Objects.requireNonNull(now, "now");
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

    public Instant updatedAt() {
        return updatedAt;
    }
}
