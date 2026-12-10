package com.teamon5.livepick.application.service;

import com.teamon5.livepick.application.port.in.GetDashboardSummaryUseCase;
import com.teamon5.livepick.application.port.out.ShipmentProjectionPort;
import com.teamon5.livepick.application.port.out.SubscriptionProjectionPort;
import com.teamon5.livepick.application.view.DashboardSummaryView;
import com.teamon5.livepick.domain.model.ShipmentStatus;
import com.teamon5.livepick.domain.vo.AccountUuid;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetDashboardSummaryService implements GetDashboardSummaryUseCase {

    private final SubscriptionProjectionPort subscriptionPort;
    private final ShipmentProjectionPort shipmentPort;

    public GetDashboardSummaryService(SubscriptionProjectionPort subscriptionPort, ShipmentProjectionPort shipmentPort) {
        this.subscriptionPort = subscriptionPort;
        this.shipmentPort = shipmentPort;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryView get(AccountUuid accountUuid) {
        String account = accountUuid.value();
        long readyForShipping = shipmentPort.countByStatus(account, ShipmentStatus.READY_FOR_SHIPPING);
        long inDelivery = shipmentPort.countByStatus(account, ShipmentStatus.IN_DELIVERY);
        return new DashboardSummaryView(
                subscriptionPort.countSubscribed(account),
                readyForShipping + inDelivery,
                readyForShipping,
                inDelivery
        );
    }
}
