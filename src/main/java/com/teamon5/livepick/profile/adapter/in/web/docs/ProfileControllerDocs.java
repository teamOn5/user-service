package com.teamon5.livepick.profile.adapter.in.web.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.profile.adapter.in.web.dto.ProfileResponse;
import com.teamon5.livepick.profile.adapter.in.web.dto.UpdateProfileRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "프로필", description = "내 프로필(닉네임, 표시 이름, 이미지, 등급 표시, 연락처) 조회·수정 API")
public interface ProfileControllerDocs {

    @Operation(summary = "내 프로필 조회",
            description = "X-Account-Id 계정의 프로필을 조회한다. gradeLabel은 등급 표시용 복사본이다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
                    description = "조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = ProfileApiExamples.UNAUTHORIZED),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "프로필이 아직 없음(PROFILE4040)")
    })
    ResponseEntity<ApiResponse<ProfileResponse>> me(
            @Parameter(description = ProfileApiExamples.ACCOUNT_ID_DESCRIPTION, examples = {
                    @ExampleObject(name = "테스트 계정", value = ProfileApiExamples.ACCOUNT_ID),
                    @ExampleObject(name = "uuid 형식 아님 (401 COMMON4010)",
                            value = ProfileApiExamples.INVALID_ACCOUNT_ID)})
            String accountId);

    @Operation(summary = "내 프로필 수정",
            description = "nickname, displayName, imageRef, contact를 본문 값으로 통째로 바꾼다."
                    + " 본문에 없는 imageRef·contact는 비워진다(부분 수정이 아님)."
                    + " 프로필이 없으면 새로 만든다. gradeLabel은 본문에 넣어도 바뀌지 않는다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
                    description = "수정 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "닉네임(PROFILE4003), 표시 이름(PROFILE4004), 이미지 참조(PROFILE4005),"
                            + " 연락처(PROFILE4006) 형식 오류"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = ProfileApiExamples.UNAUTHORIZED),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
                    description = "다른 계정이 쓰는 닉네임(PROFILE4090), 저장 충돌(PROFILE4091)")
    })
    ResponseEntity<ApiResponse<ProfileResponse>> update(
            @Parameter(description = ProfileApiExamples.ACCOUNT_ID_DESCRIPTION, examples = {
                    @ExampleObject(name = "테스트 계정", value = ProfileApiExamples.ACCOUNT_ID),
                    @ExampleObject(name = "uuid 형식 아님 (401 COMMON4010)",
                            value = ProfileApiExamples.INVALID_ACCOUNT_ID)})
            String accountId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
                    @ExampleObject(name = "전체 수정 (200)", value = ProfileApiExamples.UPDATE_FULL),
                    @ExampleObject(name = "필수 값만, 이미지·연락처는 비워짐 (200)",
                            value = ProfileApiExamples.UPDATE_REQUIRED_ONLY),
                    @ExampleObject(name = "닉네임 규칙 위반 (400 PROFILE4003)",
                            value = ProfileApiExamples.UPDATE_INVALID_NICKNAME)}))
            UpdateProfileRequest request);
}
