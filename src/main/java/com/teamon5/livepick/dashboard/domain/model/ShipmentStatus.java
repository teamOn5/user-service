package com.teamon5.livepick.dashboard.domain.model;

import java.util.Set;

/**
 * 쇼핑몰별 배송 상태. order-service DeliveryStatus 이름을 그대로 쓴다.
 * 모르는 값이 와도 그대로 저장하고, 진행중 집계에서만 빠진다.
 */
public final class ShipmentStatus {

    public static final String READY_FOR_SHIPPING = "READY_FOR_SHIPPING";
    public static final String IN_DELIVERY = "IN_DELIVERY";
    public static final String CANCELED = "CANCELED";

    /** 마이페이지 "진행중 주문"에 세는 상태 */
    public static final Set<String> IN_PROGRESS = Set.of(READY_FOR_SHIPPING, IN_DELIVERY);

    private ShipmentStatus() {
    }
}
