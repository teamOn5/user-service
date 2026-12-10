package com.teamon5.livepick.dashboard.adapter.in.web.dto;

import com.teamon5.livepick.dashboard.application.view.DashboardSummaryView;
import io.swagger.v3.oas.annotations.media.Schema;

public record DashboardSummaryResponse(
        @Schema(description = "구독 중인 쇼핑몰 수") long subscribedShopCount,
        @Schema(description = "진행중 주문 수 (쇼핑몰별 배송 단위, 배송준비 + 배송중)") long inProgressOrderCount,
        @Schema(description = "배송준비 (READY_FOR_SHIPPING)") long readyForShippingCount,
        @Schema(description = "배송중 (IN_DELIVERY)") long inDeliveryCount
) {

    public static DashboardSummaryResponse from(DashboardSummaryView view) {
        return new DashboardSummaryResponse(
                view.subscribedShopCount(),
                view.inProgressOrderCount(),
                view.readyForShippingCount(),
                view.inDeliveryCount()
        );
    }
}
