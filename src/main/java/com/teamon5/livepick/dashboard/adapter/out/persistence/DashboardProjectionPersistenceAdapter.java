package com.teamon5.livepick.dashboard.adapter.out.persistence;

import com.teamon5.livepick.dashboard.application.port.out.ProcessedEventPort;
import com.teamon5.livepick.dashboard.application.port.out.ShipmentProjectionPort;
import com.teamon5.livepick.dashboard.application.port.out.SubscriptionProjectionPort;
import com.teamon5.livepick.dashboard.domain.model.DashboardSubscription;
import com.teamon5.livepick.dashboard.domain.model.OrderShipment;
import com.teamon5.livepick.dashboard.domain.model.SubscriptionStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class DashboardProjectionPersistenceAdapter
        implements ProcessedEventPort, SubscriptionProjectionPort, ShipmentProjectionPort {

    private final DashProcessedEventJpaRepository processedEvents;
    private final DashSubscriptionJpaRepository subscriptions;
    private final DashOrderShipmentJpaRepository shipments;

    public DashboardProjectionPersistenceAdapter(
            DashProcessedEventJpaRepository processedEvents,
            DashSubscriptionJpaRepository subscriptions,
            DashOrderShipmentJpaRepository shipments
    ) {
        this.processedEvents = processedEvents;
        this.subscriptions = subscriptions;
        this.shipments = shipments;
    }

    // 같은 이벤트를 두 컨슈머가 동시에 넣으면 PK 위반으로 트랜잭션이 롤백되고,
    // 재시도할 때 이미 처리한 이벤트로 보고 건너뛴다.
    @Override
    public boolean markProcessed(String eventId, String eventType, Instant processedAt) {
        if (processedEvents.existsById(eventId)) {
            return false;
        }
        processedEvents.saveAndFlush(DashProcessedEventJpaEntity.of(eventId, eventType, processedAt));
        return true;
    }

    @Override
    public int deleteProcessedBefore(Instant cutoff) {
        return processedEvents.deleteProcessedBefore(cutoff);
    }

    @Override
    public Optional<DashboardSubscription> findSubscription(String accountUuid, String shopUuid) {
        return subscriptions.findById(new DashSubscriptionJpaEntity.Key(accountUuid, shopUuid))
                .map(entity -> DashboardSubscription.restore(
                        entity.getAccountUuid(),
                        entity.getShopUuid(),
                        SubscriptionStatus.valueOf(entity.getStatus()),
                        entity.getSubscribedAt(),
                        entity.getLastEventAt()
                ));
    }

    @Override
    public void save(DashboardSubscription subscription) {
        DashSubscriptionJpaEntity entity = subscriptions
                .findById(new DashSubscriptionJpaEntity.Key(subscription.accountUuid(), subscription.shopUuid()))
                .orElseGet(() -> DashSubscriptionJpaEntity.create(subscription.accountUuid(), subscription.shopUuid()));
        entity.apply(subscription.status().name(), subscription.subscribedAt(), subscription.lastEventAt());
        subscriptions.save(entity);
    }

    @Override
    public long countSubscribed(String accountUuid) {
        return subscriptions.countByIdAccountUuidAndStatus(accountUuid, SubscriptionStatus.SUBSCRIBED.name());
    }

    @Override
    public Optional<OrderShipment> findShipment(String orderUuid, String shopUuid) {
        return shipments.findById(new DashOrderShipmentJpaEntity.Key(orderUuid, shopUuid)).map(this::toDomain);
    }

    @Override
    public List<OrderShipment> findByOrder(String orderUuid) {
        return shipments.findByIdOrderUuid(orderUuid).stream().map(this::toDomain).toList();
    }

    @Override
    public void save(OrderShipment shipment) {
        DashOrderShipmentJpaEntity entity = shipments
                .findById(new DashOrderShipmentJpaEntity.Key(shipment.orderUuid(), shipment.shopUuid()))
                .orElseGet(() -> DashOrderShipmentJpaEntity.create(
                        shipment.orderUuid(), shipment.shopUuid(), shipment.accountUuid()));
        entity.apply(shipment.status(), shipment.lastEventAt());
        shipments.save(entity);
    }

    @Override
    public long countByStatus(String accountUuid, String status) {
        return shipments.countByAccountUuidAndStatus(accountUuid, status);
    }

    private OrderShipment toDomain(DashOrderShipmentJpaEntity entity) {
        return OrderShipment.restore(
                entity.getOrderUuid(),
                entity.getShopUuid(),
                entity.getAccountUuid(),
                entity.getStatus(),
                entity.getLastEventAt()
        );
    }
}
