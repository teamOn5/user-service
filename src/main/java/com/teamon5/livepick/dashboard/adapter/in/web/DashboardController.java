package com.teamon5.livepick.dashboard.adapter.in.web;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.dashboard.adapter.in.web.docs.DashboardControllerDocs;
import com.teamon5.livepick.dashboard.adapter.in.web.dto.DashboardSummaryResponse;
import com.teamon5.livepick.dashboard.application.port.in.GetDashboardSummaryUseCase;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profiles/me/dashboard")
public class DashboardController implements DashboardControllerDocs {

    public static final String ACCOUNT_ID_HEADER = "X-Account-Id";

    private final GetDashboardSummaryUseCase getDashboardSummaryUseCase;

    public DashboardController(GetDashboardSummaryUseCase getDashboardSummaryUseCase) {
        this.getDashboardSummaryUseCase = getDashboardSummaryUseCase;
    }

    @Override
    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<DashboardSummaryResponse>> summary(
            @RequestHeader(value = ACCOUNT_ID_HEADER, required = false) String accountId
    ) {
        return ApiResponses.ok(DashboardSummaryResponse.from(
                getDashboardSummaryUseCase.get(AccountUuid.parse(accountId))));
    }
}
