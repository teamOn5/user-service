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
        name = "dash_order_shipment",
        indexes = @Index(name = "idx_dash_order_shipment_account_status", columnList = "account_uuid, status")
)
public class DashOrderShipmentJpaEntity {

    @EmbeddedId
    private Key id;

    @Column(name = "account_uuid", nullable = false, length = 36)
    private String accountUuid;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "last_event_at", nullable = false)
    private Instant lastEventAt;

    protected DashOrderShipmentJpaEntity() {
    }

    public static DashOrderShipmentJpaEntity create(String orderUuid, String shopUuid, String accountUuid) {
        DashOrderShipmentJpaEntity entity = new DashOrderShipmentJpaEntity();
        entity.id = new Key(orderUuid, shopUuid);
        entity.accountUuid = accountUuid;
        return entity;
    }

    public void apply(String status, Instant lastEventAt) {
        this.status = status;
        this.lastEventAt = lastEventAt;
    }

    public String getOrderUuid() {
        return id.orderUuid;
    }

    public String getShopUuid() {
        return id.shopUuid;
    }

    public String getAccountUuid() {
        return accountUuid;
    }

    public String getStatus() {
        return status;
    }

    public Instant getLastEventAt() {
        return lastEventAt;
    }

    @Embeddable
    public static class Key implements Serializable {

        @Column(name = "order_uuid", nullable = false, length = 36)
        private String orderUuid;

        @Column(name = "shop_uuid", nullable = false, length = 36)
        private String shopUuid;

        protected Key() {
        }

        public Key(String orderUuid, String shopUuid) {
            this.orderUuid = orderUuid;
            this.shopUuid = shopUuid;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key other
                    && Objects.equals(orderUuid, other.orderUuid)
                    && Objects.equals(shopUuid, other.shopUuid);
        }

        @Override
        public int hashCode() {
            return Objects.hash(orderUuid, shopUuid);
        }
    }
}
