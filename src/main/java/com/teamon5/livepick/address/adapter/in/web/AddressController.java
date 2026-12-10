package com.teamon5.livepick.address.adapter.in.web;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.type.UserRole;
import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.address.adapter.in.web.docs.AddressControllerDocs;
import com.teamon5.livepick.address.adapter.in.web.dto.AddressRequest;
import com.teamon5.livepick.address.adapter.in.web.dto.AddressResponse;
import com.teamon5.livepick.address.application.port.in.AddAddressUseCase;
import com.teamon5.livepick.address.application.port.in.ChangeDefaultAddressUseCase;
import com.teamon5.livepick.address.application.port.in.DeleteAddressUseCase;
import com.teamon5.livepick.address.application.port.in.GetAddressesUseCase;
import com.teamon5.livepick.address.application.port.in.UpdateAddressUseCase;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profiles/me/addresses")
public class AddressController implements AddressControllerDocs {

    private static final String ACCOUNT_ID_HEADER = "X-Account-Id";
    private static final String USER_ROLE_HEADER = "X-User-Role";

    private final GetAddressesUseCase getAddressesUseCase;
    private final AddAddressUseCase addAddressUseCase;
    private final UpdateAddressUseCase updateAddressUseCase;
    private final DeleteAddressUseCase deleteAddressUseCase;
    private final ChangeDefaultAddressUseCase changeDefaultAddressUseCase;

    public AddressController(
            GetAddressesUseCase getAddressesUseCase,
            AddAddressUseCase addAddressUseCase,
            UpdateAddressUseCase updateAddressUseCase,
            DeleteAddressUseCase deleteAddressUseCase,
            ChangeDefaultAddressUseCase changeDefaultAddressUseCase
    ) {
        this.getAddressesUseCase = getAddressesUseCase;
        this.addAddressUseCase = addAddressUseCase;
        this.updateAddressUseCase = updateAddressUseCase;
        this.deleteAddressUseCase = deleteAddressUseCase;
        this.changeDefaultAddressUseCase = changeDefaultAddressUseCase;
    }

    @Override
    @GetMapping
    public ResponseEntity<ApiResponse<List<AddressResponse>>> list(
            @RequestHeader(value = ACCOUNT_ID_HEADER, required = false) String accountId,
            @RequestHeader(value = USER_ROLE_HEADER, required = false) String role
    ) {
        AccountUuid account = owner(accountId, role);
        return ApiResponses.ok(getAddressesUseCase.getAll(account).stream().map(AddressResponse::from).toList());
    }

    @Override
    @PostMapping
    public ResponseEntity<ApiResponse<AddressResponse>> add(
            @RequestHeader(value = ACCOUNT_ID_HEADER, required = false) String accountId,
            @RequestHeader(value = USER_ROLE_HEADER, required = false) String role,
            @RequestBody AddressRequest request
    ) {
        AccountUuid account = owner(accountId, role);
        return ApiResponses.created(AddressResponse.from(addAddressUseCase.add(new AddAddressUseCase.Command(
                account,
                request.kind(),
                request.label(),
                request.recipientName(),
                request.phone(),
                request.zipCode(),
                request.address1(),
                request.address2(),
                request.deliveryMemo(),
                request.makeDefault()
        ))));
    }

    @Override
    @PatchMapping("/{addressId}")
    public ResponseEntity<ApiResponse<AddressResponse>> update(
            @RequestHeader(value = ACCOUNT_ID_HEADER, required = false) String accountId,
            @RequestHeader(value = USER_ROLE_HEADER, required = false) String role,
            @PathVariable String addressId,
            @RequestBody AddressRequest request
    ) {
        AccountUuid account = owner(accountId, role);
        return ApiResponses.ok(AddressResponse.from(updateAddressUseCase.update(new UpdateAddressUseCase.Command(
                account,
                addressId,
                request.kind(),
                request.label(),
                request.recipientName(),
                request.phone(),
                request.zipCode(),
                request.address1(),
                request.address2(),
                request.deliveryMemo(),
                request.makeDefault()
        ))));
    }

    @Override
    @DeleteMapping("/{addressId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @RequestHeader(value = ACCOUNT_ID_HEADER, required = false) String accountId,
            @RequestHeader(value = USER_ROLE_HEADER, required = false) String role,
            @PathVariable String addressId
    ) {
        deleteAddressUseCase.delete(owner(accountId, role), addressId);
        return ApiResponses.ok();
    }

    @Override
    @PutMapping("/{addressId}/default")
    public ResponseEntity<ApiResponse<AddressResponse>> changeDefault(
            @RequestHeader(value = ACCOUNT_ID_HEADER, required = false) String accountId,
            @RequestHeader(value = USER_ROLE_HEADER, required = false) String role,
            @PathVariable String addressId
    ) {
        AccountUuid account = owner(accountId, role);
        return ApiResponses.ok(AddressResponse.from(changeDefaultAddressUseCase.changeDefault(account, addressId)));
    }

    // MANAGER 는 프로필이 없어 배송지도 없다 (D-2).
    private AccountUuid owner(String accountId, String role) {
        AccountUuid account = AccountUuid.parse(accountId);
        if (UserRole.MANAGER.name().equals(role)) {
            throw new BusinessException(ProfileErrorCode.MYPAGE_FORBIDDEN_ROLE, "address");
        }
        return account;
    }
}
