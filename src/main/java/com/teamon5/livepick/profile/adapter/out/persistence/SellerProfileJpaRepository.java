package com.teamon5.livepick.profile.adapter.out.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SellerProfileJpaRepository extends JpaRepository<SellerProfileJpaEntity, Long> {

    Optional<SellerProfileJpaEntity> findByAccountUuid(String accountUuid);
}
