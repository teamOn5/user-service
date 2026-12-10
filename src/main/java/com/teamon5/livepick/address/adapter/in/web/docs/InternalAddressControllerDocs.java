package com.teamon5.livepick.address.adapter.in.web.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.address.adapter.in.web.dto.InternalAddressResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "배송지 (내부)", description = "order-service 주문 생성용. Gateway로 노출하지 않는다.")
public interface InternalAddressControllerDocs {

    String TOKEN_NOTE = " 호출 서비스는 X-Internal-Token 서명 헤더를 붙이고,"
            + " 검증 모드(COMMON_AUTH_INTERNAL_TOKEN_MODE)가 ENFORCE면 없을 때 거절된다.";

    @Operation(summary = "기본 배송지 조회", description = "계정의 기본 배송지를 돌려준다." + TOKEN_NOTE)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "계정 uuid 형식 아님(PROFILE4002)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "배송지가 하나도 없음(ADDRESS4040)")
    })
    ResponseEntity<ApiResponse<InternalAddressResponse>> getDefault(
            @Parameter(description = "계정 uuid", example = AddressApiExamples.ACCOUNT_ID) String accountUuid);

    @Operation(summary = "배송지 조회", description = "계정의 배송지 한 건을 돌려준다." + TOKEN_NOTE)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "계정 uuid 형식 아님(PROFILE4002)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "없는 배송지, 다른 계정의 배송지(ADDRESS4040)")
    })
    ResponseEntity<ApiResponse<InternalAddressResponse>> get(
            @Parameter(description = "계정 uuid", example = AddressApiExamples.ACCOUNT_ID) String accountUuid,
            @Parameter(description = "배송지 uuid", example = AddressApiExamples.ADDRESS_ID) String addressUuid);
}
