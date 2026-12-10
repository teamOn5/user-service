package com.teamon5.livepick.dashboard.domain.model;

import java.time.Instant;
import java.util.Objects;

/** 주문 한 건 안의 쇼핑몰 하나(배송 단위)의 상태. 마지막으로 반영한 이벤트 시각보다 오래된 이벤트는 무시한다. */
public final class OrderShipment {

    private final String orderUuid;
    private final String shopUuid;
    private final String accountUuid;
    private String status;
    private Instant lastEventAt;

    private OrderShipment(String orderUuid, String shopUuid, String accountUuid, String status, Instant lastEventAt) {
        this.orderUuid = Objects.requireNonNull(orderUuid, "orderUuid");
        this.shopUuid = Objects.requireNonNull(shopUuid, "shopUuid");
        this.accountUuid = Objects.requireNonNull(accountUuid, "accountUuid");
        this.status = Objects.requireNonNull(status, "status");
        this.lastEventAt = Objects.requireNonNull(lastEventAt, "lastEventAt");
    }

    public static OrderShipment of(String orderUuid, String shopUuid, String accountUuid, String status, Instant occurredAt) {
        return new OrderShipment(orderUuid, shopUuid, accountUuid, status, occurredAt);
    }

    public static OrderShipment restore(String orderUuid, String shopUuid, String accountUuid, String status, Instant lastEventAt) {
        return new OrderShipment(orderUuid, shopUuid, accountUuid, status, lastEventAt);
    }

    /** @return 반영했으면 true, 더 오래된 이벤트라 무시했으면 false */
    public boolean changeStatus(String status, Instant occurredAt) {
        if (EventOrder.isStale(lastEventAt, occurredAt)) {
            return false;
        }
        this.status = Objects.requireNonNull(status, "status");
        this.lastEventAt = occurredAt;
        return true;
    }

    public boolean inProgress() {
        return ShipmentStatus.IN_PROGRESS.contains(status);
    }

    public String orderUuid() {
        return orderUuid;
    }

    public String shopUuid() {
        return shopUuid;
    }

    public String accountUuid() {
        return accountUuid;
    }

    public String status() {
        return status;
    }

    public Instant lastEventAt() {
        return lastEventAt;
    }
}
