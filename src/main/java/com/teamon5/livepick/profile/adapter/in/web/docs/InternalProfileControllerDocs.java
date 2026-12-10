package com.teamon5.livepick.profile.adapter.in.web.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.profile.adapter.in.web.dto.OpenProfileRequest;
import com.teamon5.livepick.profile.adapter.in.web.dto.ProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "프로필 (내부)", description = "서비스 간 호출 전용. Gateway로 노출하지 않는다.")
public interface InternalProfileControllerDocs {

    @Operation(summary = "가입 계정 프로필 개설",
            description = "auth-service가 회원가입 때 호출한다. accountRole이 SELLER면 판매자 프로필, MEMBER이거나 없으면"
                    + " 구매자 프로필로 연다. 이미 프로필이 있는 계정이면 새로 만들지 않고"
                    + " 있는 프로필을 그대로 돌려준다. 연락처는 선택이다(소셜 가입은 없이 연다). 호출 서비스는 X-Internal-Token 서명 헤더를 붙이고,"
                    + " 검증 모드(COMMON_AUTH_INTERNAL_TOKEN_MODE)가 ENFORCE면 없을 때 거절된다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
                    description = "개설 성공 또는 이미 있는 프로필"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "필수 값 없음(COMMON4000), uuid 형식 아님(PROFILE4002), 닉네임(PROFILE4003),"
                            + " 표시 이름(PROFILE4004), 연락처(PROFILE4006) 형식 오류,"
                            + " MANAGER·모르는 역할(PROFILE4007)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
                    description = "다른 계정이 쓰는 닉네임(PROFILE4090), 저장 충돌(PROFILE4091)")
    })
    ResponseEntity<ApiResponse<ProfileResponse>> open(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
                    @ExampleObject(name = "구매자 개설 (200)", value = ProfileApiExamples.OPEN),
                    @ExampleObject(name = "판매자 개설, 연락처 없음 (200)", value = ProfileApiExamples.OPEN_SELLER),
                    @ExampleObject(name = "역할 없음 = 구매자 (200)", value = ProfileApiExamples.OPEN_NO_ROLE),
                    @ExampleObject(name = "MANAGER (400 PROFILE4007)", value = ProfileApiExamples.OPEN_MANAGER)}))
            OpenProfileRequest request);
}
