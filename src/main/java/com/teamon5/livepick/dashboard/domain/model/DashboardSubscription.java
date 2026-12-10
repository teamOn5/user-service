package com.teamon5.livepick.dashboard.domain.model;

import java.time.Instant;
import java.util.Objects;

/** 한 계정이 한 쇼핑몰을 구독하는지. 마지막으로 반영한 이벤트 시각보다 오래된 이벤트는 무시한다. */
public final class DashboardSubscription {

    private final String accountUuid;
    private final String shopUuid;
    private SubscriptionStatus status;
    private Instant subscribedAt;
    private Instant lastEventAt;

    private DashboardSubscription(
            String accountUuid,
            String shopUuid,
            SubscriptionStatus status,
            Instant subscribedAt,
            Instant lastEventAt
    ) {
        this.accountUuid = Objects.requireNonNull(accountUuid, "accountUuid");
        this.shopUuid = Objects.requireNonNull(shopUuid, "shopUuid");
        this.status = Objects.requireNonNull(status, "status");
        this.subscribedAt = subscribedAt;
        this.lastEventAt = Objects.requireNonNull(lastEventAt, "lastEventAt");
    }

    public static DashboardSubscription subscribed(String accountUuid, String shopUuid, Instant subscribedAt, Instant occurredAt) {
        return new DashboardSubscription(accountUuid, shopUuid, SubscriptionStatus.SUBSCRIBED, subscribedAt, occurredAt);
    }

    public static DashboardSubscription unsubscribed(String accountUuid, String shopUuid, Instant occurredAt) {
        return new DashboardSubscription(accountUuid, shopUuid, SubscriptionStatus.UNSUBSCRIBED, null, occurredAt);
    }

    public static DashboardSubscription restore(
            String accountUuid,
            String shopUuid,
            SubscriptionStatus status,
            Instant subscribedAt,
            Instant lastEventAt
    ) {
        return new DashboardSubscription(accountUuid, shopUuid, status, subscribedAt, lastEventAt);
    }

    /** @return 반영했으면 true, 더 오래된 이벤트라 무시했으면 false */
    public boolean subscribe(Instant subscribedAt, Instant occurredAt) {
        if (EventOrder.isStale(lastEventAt, occurredAt)) {
            return false;
        }
        this.status = SubscriptionStatus.SUBSCRIBED;
        this.subscribedAt = subscribedAt;
        this.lastEventAt = occurredAt;
        return true;
    }

    /** @return 반영했으면 true, 더 오래된 이벤트라 무시했으면 false */
    public boolean unsubscribe(Instant occurredAt) {
        if (EventOrder.isStale(lastEventAt, occurredAt)) {
            return false;
        }
        this.status = SubscriptionStatus.UNSUBSCRIBED;
        this.lastEventAt = occurredAt;
        return true;
    }

    public String accountUuid() {
        return accountUuid;
    }

    public String shopUuid() {
        return shopUuid;
    }

    public SubscriptionStatus status() {
        return status;
    }

    public Instant subscribedAt() {
        return subscribedAt;
    }

    public Instant lastEventAt() {
        return lastEventAt;
    }
}
