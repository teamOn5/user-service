package com.teamon5.livepick.application.view;

public record DashboardSummaryView(
        long subscribedShopCount,
        long inProgressOrderCount,
        long readyForShippingCount,
        long inDeliveryCount
) {
}
