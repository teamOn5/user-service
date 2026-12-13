package com.teamon5.livepick.dashboard.application.port.out;

import com.teamon5.livepick.dashboard.domain.model.DashboardSubscription;
import java.util.Optional;

public interface SubscriptionProjectionPort {

    Optional<DashboardSubscription> findSubscription(String accountUuid, String shopUuid);

    void save(DashboardSubscription subscription);

    long countSubscribed(String accountUuid);
}
