package com.teamon5.livepick.dashboard.application.port.in;

import com.teamon5.livepick.dashboard.application.view.DashboardSummaryView;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;

public interface GetDashboardSummaryUseCase {

    DashboardSummaryView get(AccountUuid accountUuid);
}
