package com.teamon5.livepick.dashboard.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class DashboardProjectionModelTest {

    private static final Instant T1 = Instant.parse("2026-12-10T01:00:00Z");
    private static final Instant T2 = Instant.parse("2026-12-10T02:00:00Z");

    @Test
    void 해지보다_오래된_구독_이벤트는_무시한다() {
        DashboardSubscription subscription = DashboardSubscription.unsubscribed("account", "shop", T2);

        assertFalse(subscription.subscribe(T1, T1));
        assertEquals(SubscriptionStatus.UNSUBSCRIBED, subscription.status());
        assertEquals(T2, subscription.lastEventAt());
    }

    @Test
    void 같은_시각의_이벤트는_나중에_온_것을_반영한다() {
        DashboardSubscription subscription = DashboardSubscription.subscribed("account", "shop", T1, T1);

        assertTrue(subscription.unsubscribe(T1));
        assertEquals(SubscriptionStatus.UNSUBSCRIBED, subscription.status());
    }

    @Test
    void 취소보다_오래된_배송_이벤트는_무시한다() {
        OrderShipment shipment = OrderShipment.of("order", "shop", "account", ShipmentStatus.CANCELED, T2);

        assertFalse(shipment.changeStatus(ShipmentStatus.IN_DELIVERY, T1));
        assertEquals(ShipmentStatus.CANCELED, shipment.status());
        assertFalse(shipment.inProgress());
    }

    @Test
    void 배송준비와_배송중만_진행중이다() {
        assertTrue(OrderShipment.of("o", "s", "a", ShipmentStatus.READY_FOR_SHIPPING, T1).inProgress());
        assertTrue(OrderShipment.of("o", "s", "a", ShipmentStatus.IN_DELIVERY, T1).inProgress());
        assertFalse(OrderShipment.of("o", "s", "a", "DELIVERED", T1).inProgress());
        assertFalse(OrderShipment.of("o", "s", "a", "RETURN_REQUESTED", T1).inProgress());
    }
}
