package com.teamon5.livepick.profile.adapter.in.web;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.profile.adapter.in.web.docs.ProfileControllerDocs;
import com.teamon5.livepick.profile.adapter.in.web.dto.ChangeContactRequest;
import com.teamon5.livepick.profile.adapter.in.web.dto.NicknameAvailabilityResponse;
import com.teamon5.livepick.profile.adapter.in.web.dto.ProfileResponse;
import com.teamon5.livepick.profile.adapter.in.web.dto.UpdateProfileRequest;
import com.teamon5.livepick.profile.application.port.in.ChangeContactUseCase;
import com.teamon5.livepick.profile.application.port.in.CheckNicknameUseCase;
import com.teamon5.livepick.profile.application.port.in.GetProfileUseCase;
import com.teamon5.livepick.profile.application.port.in.UpdateProfileUseCase;
import com.teamon5.livepick.profile.application.view.ProfileView;
import com.teamon5.livepick.profile.domain.model.ProfileType;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profiles")
public class ProfileController implements ProfileControllerDocs {

    public static final String ACCOUNT_ID_HEADER = "X-Account-Id";
    public static final String USER_ROLE_HEADER = "X-User-Role";

    private final GetProfileUseCase getProfileUseCase;
    private final UpdateProfileUseCase updateProfileUseCase;
    private final CheckNicknameUseCase checkNicknameUseCase;
    private final ChangeContactUseCase changeContactUseCase;

    public ProfileController(
            GetProfileUseCase getProfileUseCase,
            UpdateProfileUseCase updateProfileUseCase,
            CheckNicknameUseCase checkNicknameUseCase,
            ChangeContactUseCase changeContactUseCase
    ) {
        this.getProfileUseCase = getProfileUseCase;
        this.updateProfileUseCase = updateProfileUseCase;
        this.checkNicknameUseCase = checkNicknameUseCase;
        this.changeContactUseCase = changeContactUseCase;
    }

    @Override
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<ProfileResponse>> me(
            @RequestHeader(value = ACCOUNT_ID_HEADER, required = false) String accountId,
            @RequestHeader(value = USER_ROLE_HEADER, required = false) String role
    ) {
        AccountUuid account = AccountUuid.parse(accountId);
        ProfileView view = getProfileUseCase.getMine(account, ProfileType.fromRole(role));
        return ApiResponses.ok(ProfileResponse.from(view));
    }

    @Override
    @PatchMapping("/me")
    public ResponseEntity<ApiResponse<ProfileResponse>> update(
            @RequestHeader(value = ACCOUNT_ID_HEADER, required = false) String accountId,
            @RequestHeader(value = USER_ROLE_HEADER, required = false) String role,
            @RequestBody UpdateProfileRequest request
    ) {
        AccountUuid account = AccountUuid.parse(accountId);
        ProfileView view = updateProfileUseCase.update(new UpdateProfileUseCase.Command(
                account,
                ProfileType.fromRole(role),
                request.nickname(),
                request.displayName(),
                request.imageRef(),
                request.contact()
        ));
        return ApiResponses.ok(ProfileResponse.from(view));
    }

    @Override
    @GetMapping("/nicknames/availability")
    public ResponseEntity<ApiResponse<NicknameAvailabilityResponse>> nicknameAvailability(
            @RequestHeader(value = ACCOUNT_ID_HEADER, required = false) String accountId,
            @RequestHeader(value = USER_ROLE_HEADER, required = false) String role,
            @RequestParam(required = false) String nickname
    ) {
        AccountUuid account = AccountUuid.parse(accountId);
        ProfileType.fromRole(role);
        return ApiResponses.ok(NicknameAvailabilityResponse.from(checkNicknameUseCase.check(account, nickname)));
    }

    @Override
    @PutMapping("/me/contact")
    public ResponseEntity<ApiResponse<ProfileResponse>> changeContact(
            @RequestHeader(value = ACCOUNT_ID_HEADER, required = false) String accountId,
            @RequestHeader(value = USER_ROLE_HEADER, required = false) String role,
            @RequestBody ChangeContactRequest request
    ) {
        AccountUuid account = AccountUuid.parse(accountId);
        ProfileView view = changeContactUseCase.change(
                new ChangeContactUseCase.Command(account, ProfileType.fromRole(role), request.contact()));
        return ApiResponses.ok(ProfileResponse.from(view));
    }
}
