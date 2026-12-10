package com.teamon5.livepick.profile.adapter.out.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(
        name = "seller_profiles",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_seller_profiles_account_uuid", columnNames = "account_uuid"),
                @UniqueConstraint(name = "uk_seller_profiles_nickname", columnNames = "nickname")
        }
)
public class SellerProfileJpaEntity extends ProfileColumns {

    protected SellerProfileJpaEntity() {
    }

    public static SellerProfileJpaEntity create(String accountUuid, Instant createdAt) {
        SellerProfileJpaEntity entity = new SellerProfileJpaEntity();
        entity.init(accountUuid, createdAt);
        return entity;
    }

    public static SellerProfileJpaEntity movedFrom(ProfileJpaEntity buyer) {
        SellerProfileJpaEntity entity = new SellerProfileJpaEntity();
        entity.copyFrom(buyer);
        return entity;
    }
}
