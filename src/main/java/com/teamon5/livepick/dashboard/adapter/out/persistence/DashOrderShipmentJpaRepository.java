package com.teamon5.livepick.dashboard.adapter.out.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DashOrderShipmentJpaRepository
        extends JpaRepository<DashOrderShipmentJpaEntity, DashOrderShipmentJpaEntity.Key> {

    List<DashOrderShipmentJpaEntity> findByIdOrderUuid(String orderUuid);

    long countByAccountUuidAndStatus(String accountUuid, String status);
}
