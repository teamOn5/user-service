package com.teamon5.livepick.profile.adapter.in.web;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.profile.adapter.in.web.docs.ProfileControllerDocs;
import com.teamon5.livepick.profile.adapter.in.web.dto.ProfileResponse;
import com.teamon5.livepick.profile.adapter.in.web.dto.UpdateProfileRequest;
import com.teamon5.livepick.profile.application.port.in.GetProfileUseCase;
import com.teamon5.livepick.profile.application.port.in.UpdateProfileUseCase;
import com.teamon5.livepick.profile.application.view.ProfileView;
import com.teamon5.livepick.profile.domain.model.ProfileType;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profiles")
public class ProfileController implements ProfileControllerDocs {

    public static final String ACCOUNT_ID_HEADER = "X-Account-Id";

    private final GetProfileUseCase getProfileUseCase;
    private final UpdateProfileUseCase updateProfileUseCase;

    public ProfileController(GetProfileUseCase getProfileUseCase, UpdateProfileUseCase updateProfileUseCase) {
        this.getProfileUseCase = getProfileUseCase;
        this.updateProfileUseCase = updateProfileUseCase;
    }

    @Override
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<ProfileResponse>> me(
            @RequestHeader(value = ACCOUNT_ID_HEADER, required = false) String accountId
    ) {
        ProfileView view = getProfileUseCase.getMine(AccountUuid.parse(accountId), ProfileType.BUYER);
        return ApiResponses.ok(ProfileResponse.from(view));
    }

    @Override
    @PatchMapping("/me")
    public ResponseEntity<ApiResponse<ProfileResponse>> update(
            @RequestHeader(value = ACCOUNT_ID_HEADER, required = false) String accountId,
            @RequestBody UpdateProfileRequest request
    ) {
        ProfileView view = updateProfileUseCase.update(new UpdateProfileUseCase.Command(
                AccountUuid.parse(accountId),
                ProfileType.BUYER,
                request.nickname(),
                request.displayName(),
                request.imageRef(),
                request.contact()
        ));
        return ApiResponses.ok(ProfileResponse.from(view));
    }
}
