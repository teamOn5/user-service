package com.teamon5.livepick.profile.adapter.in.web.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.profile.adapter.in.web.dto.ChangeContactRequest;
import com.teamon5.livepick.profile.adapter.in.web.dto.NicknameAvailabilityResponse;
import com.teamon5.livepick.profile.adapter.in.web.dto.ProfileResponse;
import com.teamon5.livepick.profile.adapter.in.web.dto.UpdateProfileRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "프로필", description = "내 프로필(닉네임, 표시 이름, 이미지, 연락처) 조회·수정 API."
        + " X-User-Role로 구매자(MEMBER)·판매자(SELLER) 프로필을 고른다.")
public interface ProfileControllerDocs {

    @Operation(summary = "내 프로필 조회",
            description = "X-Account-Id 계정의 프로필을 조회한다. imageUrl은 사진 저장소(U-07) 전까지 null이다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
                    description = "조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = ProfileApiExamples.UNAUTHORIZED),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
                    description = ProfileApiExamples.FORBIDDEN),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "이 역할의 프로필이 없음(PROFILE4040)")
    })
    ResponseEntity<ApiResponse<ProfileResponse>> me(
            @Parameter(description = ProfileApiExamples.ACCOUNT_ID_DESCRIPTION, examples = {
                    @ExampleObject(name = "테스트 계정", value = ProfileApiExamples.ACCOUNT_ID),
                    @ExampleObject(name = "uuid 형식 아님 (401 COMMON4010)",
                            value = ProfileApiExamples.INVALID_ACCOUNT_ID)})
            String accountId,
            @Parameter(description = ProfileApiExamples.ROLE_DESCRIPTION, example = "MEMBER") String role);

    @Operation(summary = "내 프로필 수정",
            description = "보낸 필드만 바꾸고, 빠지거나 null인 필드는 그대로 둔다(부분 수정)."
                    + " imageRef·contact는 전환 기간에만 받으며 빈 문자열이면 지운다."
                    + " 프로필이 없으면 만들지 않는다(404). 같은 계정의 동시 수정은 프로필 행 잠금으로 줄 세운다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
                    description = "수정 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "닉네임(PROFILE4003), 표시 이름(PROFILE4004), 이미지 참조(PROFILE4005),"
                            + " 연락처(PROFILE4006) 형식 오류"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = ProfileApiExamples.UNAUTHORIZED),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
                    description = ProfileApiExamples.FORBIDDEN),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "이 역할의 프로필이 없음(PROFILE4040)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
                    description = "다른 계정이 쓰는 닉네임(PROFILE4090), 저장 충돌(PROFILE4091)")
    })
    ResponseEntity<ApiResponse<ProfileResponse>> update(
            @Parameter(description = ProfileApiExamples.ACCOUNT_ID_DESCRIPTION, examples = {
                    @ExampleObject(name = "테스트 계정", value = ProfileApiExamples.ACCOUNT_ID),
                    @ExampleObject(name = "uuid 형식 아님 (401 COMMON4010)",
                            value = ProfileApiExamples.INVALID_ACCOUNT_ID)})
            String accountId,
            @Parameter(description = ProfileApiExamples.ROLE_DESCRIPTION, example = "MEMBER") String role,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
                    @ExampleObject(name = "닉네임·표시 이름 수정 (200)", value = ProfileApiExamples.UPDATE_FULL),
                    @ExampleObject(name = "표시 이름만 수정, 나머지 그대로 (200)",
                            value = ProfileApiExamples.UPDATE_DISPLAY_NAME_ONLY),
                    @ExampleObject(name = "닉네임 규칙 위반 (400 PROFILE4003)",
                            value = ProfileApiExamples.UPDATE_INVALID_NICKNAME)}))
            UpdateProfileRequest request);

    @Operation(summary = "닉네임 사용 가능 확인",
            description = "\"중복 확인\" 버튼용. 형식부터 검사하고, 구매자·판매자를 합쳐 다른 계정이 쓰는지 본다."
                    + " 내 현재 닉네임이면 available=true. 확인은 예약이 아니라 저장할 때 다시 검사한다(선점되면 409 PROFILE4090).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
                    description = "확인 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "닉네임 형식 오류(PROFILE4003)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = ProfileApiExamples.UNAUTHORIZED),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
                    description = ProfileApiExamples.FORBIDDEN)
    })
    ResponseEntity<ApiResponse<NicknameAvailabilityResponse>> nicknameAvailability(
            @Parameter(description = ProfileApiExamples.ACCOUNT_ID_DESCRIPTION, example = ProfileApiExamples.ACCOUNT_ID)
            String accountId,
            @Parameter(description = ProfileApiExamples.ROLE_DESCRIPTION, example = "MEMBER") String role,
            @Parameter(description = "확인할 닉네임. 2~20자 한글·영문·숫자·_", examples = {
                    @ExampleObject(name = "형식에 맞음", value = "구매자01"),
                    @ExampleObject(name = "형식 오류 (400 PROFILE4003)", value = "a")})
            String nickname);

    @Operation(summary = "휴대폰 번호 변경",
            description = "\"번호 저장\". 본인인증 없이 입력한 번호를 바로 저장한다."
                    + " 하이픈·공백은 빼고 숫자만 저장하며, 응답 contact도 숫자만 준다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
                    description = "변경 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "휴대폰 번호 형식 오류·빈 값(PROFILE4006)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = ProfileApiExamples.UNAUTHORIZED),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
                    description = ProfileApiExamples.FORBIDDEN),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "이 역할의 프로필이 없음(PROFILE4040)")
    })
    ResponseEntity<ApiResponse<ProfileResponse>> changeContact(
            @Parameter(description = ProfileApiExamples.ACCOUNT_ID_DESCRIPTION, example = ProfileApiExamples.ACCOUNT_ID)
            String accountId,
            @Parameter(description = ProfileApiExamples.ROLE_DESCRIPTION, example = "MEMBER") String role,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
                    @ExampleObject(name = "하이픈 포함 (200, 숫자만 저장)", value = "{ \"contact\": \"010-1234-5678\" }"),
                    @ExampleObject(name = "휴대폰 번호 아님 (400 PROFILE4006)", value = "{ \"contact\": \"02-123-4567\" }")}))
            ChangeContactRequest request);
}
