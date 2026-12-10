package com.teamon5.livepick.address.adapter.out.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AddressJpaRepository extends JpaRepository<AddressJpaEntity, Long> {

    List<AddressJpaEntity> findAllByAccountUuidOrderByIdAsc(String accountUuid);
}
