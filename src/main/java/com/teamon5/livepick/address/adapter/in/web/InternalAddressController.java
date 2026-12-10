package com.teamon5.livepick.address.adapter.in.web;

import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.address.adapter.in.web.docs.InternalAddressControllerDocs;
import com.teamon5.livepick.address.adapter.in.web.dto.InternalAddressResponse;
import com.teamon5.livepick.address.application.port.in.GetAddressUseCase;
import com.teamon5.livepick.address.application.port.in.GetDefaultAddressUseCase;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/users/{accountUuid}/addresses")
public class InternalAddressController implements InternalAddressControllerDocs {

    private final GetAddressUseCase getAddressUseCase;
    private final GetDefaultAddressUseCase getDefaultAddressUseCase;

    public InternalAddressController(
            GetAddressUseCase getAddressUseCase,
            GetDefaultAddressUseCase getDefaultAddressUseCase
    ) {
        this.getAddressUseCase = getAddressUseCase;
        this.getDefaultAddressUseCase = getDefaultAddressUseCase;
    }

    @Override
    @GetMapping("/default")
    public ResponseEntity<ApiResponse<InternalAddressResponse>> getDefault(@PathVariable String accountUuid) {
        return ApiResponses.ok(InternalAddressResponse.from(
                getDefaultAddressUseCase.getDefault(AccountUuid.parse(accountUuid))));
    }

    @Override
    @GetMapping("/{addressUuid}")
    public ResponseEntity<ApiResponse<InternalAddressResponse>> get(
            @PathVariable String accountUuid,
            @PathVariable String addressUuid
    ) {
        return ApiResponses.ok(InternalAddressResponse.from(
                getAddressUseCase.get(AccountUuid.parse(accountUuid), addressUuid)));
    }
}
