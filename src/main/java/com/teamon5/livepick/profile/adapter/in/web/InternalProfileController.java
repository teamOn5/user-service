package com.teamon5.livepick.profile.adapter.in.web;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.profile.adapter.in.web.docs.InternalProfileControllerDocs;
import com.teamon5.livepick.profile.adapter.in.web.dto.OpenProfileRequest;
import com.teamon5.livepick.profile.adapter.in.web.dto.ProfileResponse;
import com.teamon5.livepick.profile.application.port.in.OpenProfileUseCase;
import com.teamon5.livepick.profile.application.view.ProfileView;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/profiles")
public class InternalProfileController implements InternalProfileControllerDocs {

    private final OpenProfileUseCase openProfileUseCase;

    public InternalProfileController(OpenProfileUseCase openProfileUseCase) {
        this.openProfileUseCase = openProfileUseCase;
    }

    @Override
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<ProfileResponse>> open(@Valid @RequestBody OpenProfileRequest request) {
        ProfileView view = openProfileUseCase.open(new OpenProfileUseCase.Command(
                request.accountUuid(),
                request.accountRole(),
                request.nickname(),
                request.displayName(),
                request.contact()
        ));
        return ApiResponses.ok(ProfileResponse.from(view));
    }
}
