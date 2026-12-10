package com.teamon5.livepick.dashboard.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(
        name = "dash_subscription",
        indexes = @Index(name = "idx_dash_subscription_account_status", columnList = "account_uuid, status")
)
public class DashSubscriptionJpaEntity {

    @EmbeddedId
    private Key id;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "subscribed_at")
    private Instant subscribedAt;

    @Column(name = "last_event_at", nullable = false)
    private Instant lastEventAt;

    protected DashSubscriptionJpaEntity() {
    }

    public static DashSubscriptionJpaEntity create(String accountUuid, String shopUuid) {
        DashSubscriptionJpaEntity entity = new DashSubscriptionJpaEntity();
        entity.id = new Key(accountUuid, shopUuid);
        return entity;
    }

    public void apply(String status, Instant subscribedAt, Instant lastEventAt) {
        this.status = status;
        this.subscribedAt = subscribedAt;
        this.lastEventAt = lastEventAt;
    }

    public String getAccountUuid() {
        return id.accountUuid;
    }

    public String getShopUuid() {
        return id.shopUuid;
    }

    public String getStatus() {
        return status;
    }

    public Instant getSubscribedAt() {
        return subscribedAt;
    }

    public Instant getLastEventAt() {
        return lastEventAt;
    }

    @Embeddable
    public static class Key implements Serializable {

        @Column(name = "account_uuid", nullable = false, length = 36)
        private String accountUuid;

        @Column(name = "shop_uuid", nullable = false, length = 36)
        private String shopUuid;

        protected Key() {
        }

        public Key(String accountUuid, String shopUuid) {
            this.accountUuid = accountUuid;
            this.shopUuid = shopUuid;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key other
                    && Objects.equals(accountUuid, other.accountUuid)
                    && Objects.equals(shopUuid, other.shopUuid);
        }

        @Override
        public int hashCode() {
            return Objects.hash(accountUuid, shopUuid);
        }
    }
}
