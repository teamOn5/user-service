package com.teamon5.livepick.address.adapter.in.web.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.address.adapter.in.web.dto.AddressRequest;
import com.teamon5.livepick.address.adapter.in.web.dto.AddressResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;

@Tag(name = "배송지", description = "내 배송지 목록·추가·수정·삭제·기본 변경 API. 계정당 최대 3개, 기본은 항상 1개")
public interface AddressControllerDocs {

    @Operation(summary = "내 배송지 목록", description = "기본 배송지가 먼저, 나머지는 등록 순이다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = AddressApiExamples.UNAUTHORIZED),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
                    description = AddressApiExamples.FORBIDDEN)
    })
    ResponseEntity<ApiResponse<List<AddressResponse>>> list(
            @Parameter(description = AddressApiExamples.ACCOUNT_ID_DESCRIPTION,
                    example = AddressApiExamples.ACCOUNT_ID) String accountId,
            @Parameter(description = AddressApiExamples.ROLE_DESCRIPTION, example = "MEMBER") String role);

    @Operation(summary = "배송지 추가",
            description = "첫 배송지는 isDefault와 상관없이 기본이 된다. isDefault=true면 기존 기본을 해제한다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "추가 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "입력값 형식 오류(ADDRESS4000)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = AddressApiExamples.UNAUTHORIZED),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
                    description = AddressApiExamples.FORBIDDEN),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = AddressApiExamples.PROFILE_NOT_FOUND),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
                    description = "이미 3개(ADDRESS4090), 저장 충돌(ADDRESS4092)")
    })
    ResponseEntity<ApiResponse<AddressResponse>> add(
            @Parameter(description = AddressApiExamples.ACCOUNT_ID_DESCRIPTION,
                    example = AddressApiExamples.ACCOUNT_ID) String accountId,
            @Parameter(description = AddressApiExamples.ROLE_DESCRIPTION, example = "MEMBER") String role,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
                    @ExampleObject(name = "전체 입력, 기본으로 지정 (201)", value = AddressApiExamples.FULL),
                    @ExampleObject(name = "필수 값만 (201)", value = AddressApiExamples.REQUIRED_ONLY),
                    @ExampleObject(name = "우편번호 4자리 (400 ADDRESS4000)", value = AddressApiExamples.INVALID_ZIP)}))
            AddressRequest request);

    @Operation(summary = "배송지 수정",
            description = "본문 값으로 통째로 바꾼다. 기본 배송지에 isDefault=false를 보내도 기본은 해제되지 않는다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "수정 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "입력값 형식 오류(ADDRESS4000)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = AddressApiExamples.UNAUTHORIZED),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
                    description = AddressApiExamples.FORBIDDEN),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "없는 배송지, 다른 사람의 배송지(ADDRESS4040), 프로필 없음(PROFILE4040)")
    })
    ResponseEntity<ApiResponse<AddressResponse>> update(
            @Parameter(description = AddressApiExamples.ACCOUNT_ID_DESCRIPTION,
                    example = AddressApiExamples.ACCOUNT_ID) String accountId,
            @Parameter(description = AddressApiExamples.ROLE_DESCRIPTION, example = "MEMBER") String role,
            @Parameter(description = "배송지 uuid", example = AddressApiExamples.ADDRESS_ID) String addressId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
                    @ExampleObject(name = "전체 수정 (200)", value = AddressApiExamples.FULL),
                    @ExampleObject(name = "우편번호 4자리 (400 ADDRESS4000)", value = AddressApiExamples.INVALID_ZIP)}))
            AddressRequest request);

    @Operation(summary = "배송지 삭제", description = "기본 배송지는 삭제할 수 없다. 다른 배송지를 기본으로 바꾼 뒤 삭제한다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "삭제 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = AddressApiExamples.UNAUTHORIZED),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
                    description = AddressApiExamples.FORBIDDEN),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "없는 배송지, 다른 사람의 배송지(ADDRESS4040), 프로필 없음(PROFILE4040)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
                    description = "기본 배송지(ADDRESS4091)")
    })
    ResponseEntity<ApiResponse<Void>> delete(
            @Parameter(description = AddressApiExamples.ACCOUNT_ID_DESCRIPTION,
                    example = AddressApiExamples.ACCOUNT_ID) String accountId,
            @Parameter(description = AddressApiExamples.ROLE_DESCRIPTION, example = "MEMBER") String role,
            @Parameter(description = "배송지 uuid", example = AddressApiExamples.ADDRESS_ID) String addressId);

    @Operation(summary = "기본 배송지 변경", description = "이미 기본이면 그대로 200이다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "변경 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = AddressApiExamples.UNAUTHORIZED),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
                    description = AddressApiExamples.FORBIDDEN),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "없는 배송지, 다른 사람의 배송지(ADDRESS4040), 프로필 없음(PROFILE4040)")
    })
    ResponseEntity<ApiResponse<AddressResponse>> changeDefault(
            @Parameter(description = AddressApiExamples.ACCOUNT_ID_DESCRIPTION,
                    example = AddressApiExamples.ACCOUNT_ID) String accountId,
            @Parameter(description = AddressApiExamples.ROLE_DESCRIPTION, example = "MEMBER") String role,
            @Parameter(description = "배송지 uuid", example = AddressApiExamples.ADDRESS_ID) String addressId);
}
