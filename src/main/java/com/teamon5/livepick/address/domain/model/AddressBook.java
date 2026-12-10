package com.teamon5.livepick.address.domain.model;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.address.domain.exception.AddressErrorCode;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

// 한 계정의 배송지 묶음. 개수 제한과 "기본 배송지는 항상 1개" 규칙을 여기서 지킨다.
public final class AddressBook {

    public static final int MAX_ADDRESSES = 3;

    private final AccountUuid accountUuid;
    private final List<Address> addresses;

    private AddressBook(AccountUuid accountUuid, List<Address> addresses) {
        this.accountUuid = Objects.requireNonNull(accountUuid, "accountUuid");
        this.addresses = new ArrayList<>(addresses);
    }

    public static AddressBook restore(AccountUuid accountUuid, List<Address> addresses) {
        return new AddressBook(accountUuid, addresses);
    }

    public Address add(AddressDetails details, boolean makeDefault, Instant now) {
        if (addresses.size() >= MAX_ADDRESSES) {
            throw new BusinessException(AddressErrorCode.ADDRESS_LIMIT_EXCEEDED, "limit " + MAX_ADDRESSES);
        }
        Address address = Address.create(details, now);
        addresses.add(address);
        if (makeDefault || addresses.size() == 1) {
            setDefault(address, now);
        }
        return address;
    }

    // 기본 배송지에 makeDefault=false 가 와도 해제하지 않는다. 기본을 바꾸려면 다른 배송지를 기본으로 만든다.
    public Address update(String addressUuid, AddressDetails details, boolean makeDefault, Instant now) {
        Address address = get(addressUuid);
        address.change(details, now);
        if (makeDefault) {
            setDefault(address, now);
        }
        return address;
    }

    public void remove(String addressUuid) {
        Address address = get(addressUuid);
        if (address.isDefault()) {
            throw new BusinessException(AddressErrorCode.DEFAULT_ADDRESS_NOT_DELETABLE, addressUuid);
        }
        addresses.remove(address);
    }

    public Address changeDefault(String addressUuid, Instant now) {
        Address address = get(addressUuid);
        setDefault(address, now);
        return address;
    }

    public Optional<Address> find(String addressUuid) {
        return addresses.stream()
                .filter(address -> address.addressUuid().equals(addressUuid))
                .findFirst();
    }

    public Optional<Address> defaultAddress() {
        return addresses.stream().filter(Address::isDefault).findFirst();
    }

    // 기본 배송지가 먼저, 나머지는 등록 순.
    public List<Address> addresses() {
        return addresses.stream()
                .sorted(Comparator.comparing((Address address) -> !address.isDefault())
                        .thenComparing(Address::createdAt))
                .toList();
    }

    public AccountUuid accountUuid() {
        return accountUuid;
    }

    private Address get(String addressUuid) {
        return find(addressUuid).orElseThrow(
                () -> new BusinessException(AddressErrorCode.ADDRESS_NOT_FOUND, String.valueOf(addressUuid)));
    }

    private void setDefault(Address target, Instant now) {
        for (Address address : addresses) {
            if (address != target) {
                address.unmarkDefault(now);
            }
        }
        target.markDefault(now);
    }
}
