package com.teamon5.livepick.application.port.in;

import com.teamon5.livepick.application.view.DashboardSummaryView;
import com.teamon5.livepick.domain.vo.AccountUuid;

public interface GetDashboardSummaryUseCase {

    DashboardSummaryView get(AccountUuid accountUuid);
}
