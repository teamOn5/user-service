package com.teamon5.livepick.dashboard.application.port.out;

import com.teamon5.livepick.dashboard.domain.model.OrderShipment;
import java.util.List;
import java.util.Optional;

public interface ShipmentProjectionPort {

    Optional<OrderShipment> findShipment(String orderUuid, String shopUuid);

    List<OrderShipment> findByOrder(String orderUuid);

    void save(OrderShipment shipment);

    long countByStatus(String accountUuid, String status);
}
