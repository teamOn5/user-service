package com.teamon5.livepick.profile.domain.model;

import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.profile.domain.vo.Contact;
import com.teamon5.livepick.profile.domain.vo.DisplayName;
import com.teamon5.livepick.profile.domain.vo.GradeLabel;
import com.teamon5.livepick.profile.domain.vo.ImageRef;
import com.teamon5.livepick.profile.domain.vo.Nickname;
import java.util.Objects;

public final class Profile {

    private final AccountUuid accountUuid;
    private Nickname nickname;
    private DisplayName displayName;
    private ImageRef imageRef;
    private GradeLabel gradeLabel;
    private Contact contact;

    private Profile(
            AccountUuid accountUuid,
            Nickname nickname,
            DisplayName displayName,
            ImageRef imageRef,
            GradeLabel gradeLabel,
            Contact contact
    ) {
        this.accountUuid = Objects.requireNonNull(accountUuid, "accountUuid");
        this.nickname = nickname;
        this.displayName = displayName;
        this.imageRef = imageRef == null ? ImageRef.of(null) : imageRef;
        this.gradeLabel = gradeLabel == null ? GradeLabel.of(null) : gradeLabel;
        this.contact = contact == null ? Contact.of(null) : contact;
    }

    public static Profile open(AccountUuid accountUuid) {
        return new Profile(accountUuid, null, null, ImageRef.of(null), GradeLabel.of(null), Contact.of(null));
    }

    public static Profile restore(
            AccountUuid accountUuid,
            Nickname nickname,
            DisplayName displayName,
            ImageRef imageRef,
            GradeLabel gradeLabel,
            Contact contact
    ) {
        return new Profile(accountUuid, nickname, displayName, imageRef, gradeLabel, contact);
    }

    public void change(Nickname nickname, DisplayName displayName, ImageRef imageRef, Contact contact) {
        this.nickname = Objects.requireNonNull(nickname, "nickname");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.imageRef = imageRef == null ? ImageRef.of(null) : imageRef;
        this.contact = contact == null ? Contact.of(null) : contact;
    }

    public void copyGradeLabel(GradeLabel gradeLabel) {
        this.gradeLabel = gradeLabel == null ? GradeLabel.of(null) : gradeLabel;
    }

    public AccountUuid accountUuid() {
        return accountUuid;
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

    public GradeLabel gradeLabel() {
        return gradeLabel;
    }

    public Contact contact() {
        return contact;
    }
}
