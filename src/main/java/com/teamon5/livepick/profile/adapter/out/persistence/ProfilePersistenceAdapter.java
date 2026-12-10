package com.teamon5.livepick.profile.adapter.out.persistence;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.application.port.out.LoadProfilePort;
import com.teamon5.livepick.profile.application.port.out.SaveProfilePort;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.model.Profile;
import com.teamon5.livepick.profile.domain.model.ProfileType;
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

    private final ProfileJpaRepository buyers;
    private final SellerProfileJpaRepository sellers;
    private final ProfileNicknameJpaRepository nicknames;

    public ProfilePersistenceAdapter(
            ProfileJpaRepository buyers,
            SellerProfileJpaRepository sellers,
            ProfileNicknameJpaRepository nicknames
    ) {
        this.buyers = buyers;
        this.sellers = sellers;
        this.nicknames = nicknames;
    }

    @Override
    public Optional<Profile> findByAccountUuid(String accountUuid, ProfileType type) {
        return find(accountUuid, type).map(entity -> toDomain(entity, type));
    }

    @Override
    public Optional<Profile> lockByAccountUuid(String accountUuid, ProfileType type) {
        if (type == ProfileType.BUYER) {
            return buyers.findLockedByAccountUuid(accountUuid).map(entity -> toDomain(entity, type));
        }
        // 구매자 행을 먼저 잠근다. 같은 계정을 동시에 옮기려는 요청은 여기서 줄 서고, 뒤 요청은 옮겨진 판매자 행을 읽는다.
        Optional<ProfileJpaEntity> misplaced = buyers.findLockedByAccountUuid(accountUuid);
        Optional<SellerProfileJpaEntity> seller = sellers.findLockedByAccountUuid(accountUuid);
        if (seller.isEmpty() && misplaced.isPresent()) {
            seller = Optional.of(moveToSeller(misplaced.get()));
        }
        return seller.map(entity -> toDomain(entity, type));
    }

    @Override
    public boolean nicknameTakenByOther(String nickname, String accountUuid) {
        return nicknames.existsByNicknameAndAccountUuidNot(nickname, accountUuid);
    }

    @Override
    public void save(Profile profile) {
        Instant now = Instant.now();
        String accountUuid = profile.accountUuid().value();
        registerNickname(profile.nickname().value(), accountUuid, now);
        ProfileColumns entity = find(accountUuid, profile.type())
                .orElseGet(() -> create(accountUuid, profile.type(), now));
        entity.apply(
                profile.nickname().value(),
                profile.displayName().value(),
                profile.imageRef().value(),
                profile.contact().value(),
                profile.updatedAt()
        );
        try {
            if (entity instanceof SellerProfileJpaEntity seller) {
                sellers.saveAndFlush(seller);
            } else {
                buyers.saveAndFlush((ProfileJpaEntity) entity);
            }
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(ProfileErrorCode.PROFILE_SAVE_CONFLICT, "profile unique");
        }
    }

    private Optional<ProfileColumns> find(String accountUuid, ProfileType type) {
        return type == ProfileType.SELLER
                ? sellers.findByAccountUuid(accountUuid).map(ProfileColumns.class::cast)
                : buyers.findByAccountUuid(accountUuid).map(ProfileColumns.class::cast);
    }

    private SellerProfileJpaEntity moveToSeller(ProfileJpaEntity buyer) {
        SellerProfileJpaEntity moved = SellerProfileJpaEntity.movedFrom(buyer);
        buyers.delete(buyer);
        buyers.flush();
        return sellers.saveAndFlush(moved);
    }

    private static ProfileColumns create(String accountUuid, ProfileType type, Instant now) {
        return type == ProfileType.SELLER
                ? SellerProfileJpaEntity.create(accountUuid, now)
                : ProfileJpaEntity.create(accountUuid, now);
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

    private static Profile toDomain(ProfileColumns entity, ProfileType type) {
        return Profile.restore(
                AccountUuid.parse(entity.getAccountUuid()),
                type,
                Nickname.of(entity.getNickname()),
                DisplayName.of(entity.getDisplayName()),
                ImageRef.of(entity.getImageRef()),
                Contact.of(entity.getContact()),
                entity.getUpdatedAt()
        );
    }
}
