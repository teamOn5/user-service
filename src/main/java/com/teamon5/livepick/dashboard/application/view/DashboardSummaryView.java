package com.teamon5.livepick.dashboard.application.view;

public record DashboardSummaryView(
        long subscribedShopCount,
        long inProgressOrderCount,
        long readyForShippingCount,
        long inDeliveryCount
) {
}
