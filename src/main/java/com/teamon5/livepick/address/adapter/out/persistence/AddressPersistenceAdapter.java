package com.teamon5.livepick.address.adapter.out.persistence;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.address.application.port.out.LoadAddressBookPort;
import com.teamon5.livepick.address.application.port.out.SaveAddressBookPort;
import com.teamon5.livepick.address.domain.exception.AddressErrorCode;
import com.teamon5.livepick.address.domain.model.Address;
import com.teamon5.livepick.address.domain.model.AddressBook;
import com.teamon5.livepick.address.domain.model.AddressDetails;
import com.teamon5.livepick.address.domain.model.AddressKind;
import com.teamon5.livepick.address.domain.vo.RecipientPhone;
import com.teamon5.livepick.address.domain.vo.ZipCode;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
public class AddressPersistenceAdapter implements LoadAddressBookPort, SaveAddressBookPort {

    private final AddressJpaRepository addresses;

    public AddressPersistenceAdapter(AddressJpaRepository addresses) {
        this.addresses = addresses;
    }

    @Override
    public AddressBook load(AccountUuid accountUuid) {
        List<Address> restored = addresses.findAllByAccountUuidOrderByIdAsc(accountUuid.value()).stream()
                .map(this::toDomain)
                .toList();
        return AddressBook.restore(accountUuid, restored);
    }

    // default_owner 유니크는 문장마다 검사된다. 새 기본을 쓰기 전에 지운 행과 기본에서 내려온 행을 먼저 반영한다.
    @Override
    public void save(AddressBook addressBook) {
        String accountUuid = addressBook.accountUuid().value();
        List<Address> current = addressBook.addresses();
        Map<String, AddressJpaEntity> stored = addresses.findAllByAccountUuidOrderByIdAsc(accountUuid).stream()
                .collect(Collectors.toMap(AddressJpaEntity::getAddressUuid, Function.identity()));
        Set<String> kept = current.stream().map(Address::addressUuid).collect(Collectors.toSet());
        try {
            stored.values().stream()
                    .filter(entity -> !kept.contains(entity.getAddressUuid()))
                    .forEach(addresses::delete);
            for (Address address : current) {
                AddressJpaEntity entity = stored.get(address.addressUuid());
                if (entity != null && entity.isDefaultAddress() && !address.isDefault()) {
                    entity.demote(address.updatedAt());
                }
            }
            addresses.flush();
            for (Address address : current) {
                AddressJpaEntity entity = stored.get(address.addressUuid());
                if (entity == null) {
                    entity = AddressJpaEntity.create(address.addressUuid(), accountUuid, address.createdAt());
                }
                apply(entity, address);
                addresses.save(entity);
            }
            addresses.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(AddressErrorCode.ADDRESS_SAVE_CONFLICT, ex);
        }
    }

    private void apply(AddressJpaEntity entity, Address address) {
        AddressDetails details = address.details();
        entity.apply(
                details.kind().name(),
                details.label(),
                details.recipientName(),
                details.phone().value(),
                details.zipCode().value(),
                details.address1(),
                details.address2(),
                details.deliveryMemo(),
                address.isDefault(),
                address.updatedAt()
        );
    }

    private Address toDomain(AddressJpaEntity entity) {
        AddressDetails details = new AddressDetails(
                AddressKind.valueOf(entity.getKind()),
                entity.getLabel(),
                entity.getRecipientName(),
                new RecipientPhone(entity.getPhone()),
                new ZipCode(entity.getZipCode()),
                entity.getAddress1(),
                entity.getAddress2(),
                entity.getDeliveryMemo()
        );
        return Address.restore(
                entity.getAddressUuid(),
                details,
                entity.isDefaultAddress(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
