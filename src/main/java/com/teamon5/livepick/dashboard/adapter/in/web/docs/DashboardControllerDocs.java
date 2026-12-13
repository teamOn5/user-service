package com.teamon5.livepick.dashboard.adapter.in.web.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.dashboard.adapter.in.web.dto.DashboardSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "마이페이지 대시보드", description = "마이페이지 대시보드 요약카드 API")
public interface DashboardControllerDocs {

    String ACCOUNT_ID_DESCRIPTION = "계정 uuid. Gateway를 거치면 토큰의 계정으로 채워지고,"
            + " 서비스에 바로 호출할 때만 직접 넣는다.";
    String ACCOUNT_ID = "11111111-1111-4111-8111-111111111111";

    @Operation(summary = "대시보드 요약카드 조회",
            description = "구독 쇼핑몰 수와 진행중 주문 수를 돌려준다. shop·order 이벤트로 만든 읽기 모델이라"
                    + " 원본보다 몇 초 늦을 수 있다. 보유 쿠폰·미확인 알림·ON AIR 수는 각 서비스 API를 쓴다."
                    + " 이벤트를 받은 적 없는 계정은 모두 0이다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = "X-Account-Id가 없거나 uuid 형식이 아님(COMMON4010)")
    })
    ResponseEntity<ApiResponse<DashboardSummaryResponse>> summary(
            @Parameter(description = ACCOUNT_ID_DESCRIPTION,
                    examples = @ExampleObject(name = "테스트 계정", value = ACCOUNT_ID))
            String accountId);
}
