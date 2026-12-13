package com.teamon5.livepick.dashboard.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventErrorCode;
import com.msa.common.event.EventJson;
import com.msa.common.event.order.OrderCanceledEvent;
import com.msa.common.event.order.OrderDeliveryUpdatedEvent;
import com.msa.common.event.order.OrderEventType;
import com.msa.common.event.order.OrderItemLine;
import com.msa.common.event.order.OrderPaidEvent;
import com.msa.common.event.shop.ShopEventType;
import com.msa.common.event.shop.ShopSubscribedEvent;
import com.msa.common.event.shop.ShopUnsubscribedEvent;
import com.teamon5.livepick.dashboard.application.port.in.ApplyDashboardEventUseCase;
import com.teamon5.livepick.dashboard.application.port.out.ProcessedEventPort;
import com.teamon5.livepick.dashboard.application.port.out.ShipmentProjectionPort;
import com.teamon5.livepick.dashboard.application.port.out.SubscriptionProjectionPort;
import com.teamon5.livepick.dashboard.domain.model.DashboardSubscription;
import com.teamon5.livepick.dashboard.domain.model.OrderShipment;
import com.teamon5.livepick.dashboard.domain.model.ShipmentStatus;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * shop.events · order.events 를 대시보드 읽기 모델에 반영한다.
 * 처리 기록과 상태 반영을 한 트랜잭션으로 묶어, 다시 받은 이벤트는 처리 기록을 보고 건너뛴다.
 * 순서 판단은 envelope 의 occurredAt 으로 하며, 반영된 상태보다 오래된 이벤트는 무시한다.
 */
@Service
public class ApplyDashboardEventService implements ApplyDashboardEventUseCase {

    private static final Logger log = LoggerFactory.getLogger(ApplyDashboardEventService.class);

    /** shop 이벤트의 LocalDateTime 은 한국 시간 기준이다. */
    private static final ZoneId EVENT_ZONE = ZoneId.of("Asia/Seoul");
    /** order-service 는 현재 전체 취소만 발행한다. */
    private static final String FULL_CANCEL = "FULL";

    private static final Set<String> HANDLED_TYPES = Set.of(
            ShopEventType.SUBSCRIBED,
            ShopEventType.UNSUBSCRIBED,
            OrderEventType.PAID,
            OrderEventType.DELIVERY_UPDATED,
            OrderEventType.CANCELED
    );

    private final ProcessedEventPort processedEventPort;
    private final SubscriptionProjectionPort subscriptionPort;
    private final ShipmentProjectionPort shipmentPort;

    public ApplyDashboardEventService(
            ProcessedEventPort processedEventPort,
            SubscriptionProjectionPort subscriptionPort,
            ShipmentProjectionPort shipmentPort
    ) {
        this.processedEventPort = processedEventPort;
        this.subscriptionPort = subscriptionPort;
        this.shipmentPort = shipmentPort;
    }

    @Override
    @Transactional
    public void apply(String message) {
        String eventType = EventJson.readEventType(message);
        if (!HANDLED_TYPES.contains(eventType)) {
            log.debug("대시보드에서 쓰지 않는 이벤트입니다. eventType={}", eventType);
            return;
        }
        String eventId = uuid(EventJson.readEventId(message), "eventId");
        if (!processedEventPort.markProcessed(eventId, eventType, Instant.now())) {
            log.info("이미 처리한 이벤트입니다. eventId={}, eventType={}", eventId, eventType);
            return;
        }
        switch (eventType) {
            case ShopEventType.SUBSCRIBED -> subscribed(EventJson.fromJson(message, ShopSubscribedEvent.class));
            case ShopEventType.UNSUBSCRIBED -> unsubscribed(EventJson.fromJson(message, ShopUnsubscribedEvent.class));
            case OrderEventType.PAID -> paid(EventJson.fromJson(message, OrderPaidEvent.class));
            case OrderEventType.DELIVERY_UPDATED ->
                    deliveryUpdated(EventJson.fromJson(message, OrderDeliveryUpdatedEvent.class));
            case OrderEventType.CANCELED -> canceled(EventJson.fromJson(message, OrderCanceledEvent.class));
            default -> throw new IllegalStateException("처리 대상 목록과 분기가 맞지 않습니다: " + eventType);
        }
    }

    private void subscribed(EventEnvelope<ShopSubscribedEvent> envelope) {
        ShopSubscribedEvent event = envelope.payload();
        String account = uuid(event.userUuid(), "userUuid");
        String shop = uuid(event.shopUuid(), "shopUuid");
        Instant occurredAt = envelope.occurredAt();
        Instant subscribedAt = event.subscribedAt() == null ? occurredAt : instant(event.subscribedAt());

        Optional<DashboardSubscription> found = subscriptionPort.findSubscription(account, shop);
        if (found.isEmpty()) {
            subscriptionPort.save(DashboardSubscription.subscribed(account, shop, subscribedAt, occurredAt));
            return;
        }
        DashboardSubscription subscription = found.get();
        if (subscription.subscribe(subscribedAt, occurredAt)) {
            subscriptionPort.save(subscription);
        } else {
            logStale(envelope);
        }
    }

    private void unsubscribed(EventEnvelope<ShopUnsubscribedEvent> envelope) {
        ShopUnsubscribedEvent event = envelope.payload();
        String account = uuid(event.userUuid(), "userUuid");
        String shop = uuid(event.shopUuid(), "shopUuid");
        Instant occurredAt = envelope.occurredAt();

        Optional<DashboardSubscription> found = subscriptionPort.findSubscription(account, shop);
        if (found.isEmpty()) {
            // 구독 이벤트보다 해지 이벤트를 먼저 받은 경우. 해지 상태를 남겨 늦게 온 구독 이벤트를 막는다.
            subscriptionPort.save(DashboardSubscription.unsubscribed(account, shop, occurredAt));
            return;
        }
        DashboardSubscription subscription = found.get();
        if (subscription.unsubscribe(occurredAt)) {
            subscriptionPort.save(subscription);
        } else {
            logStale(envelope);
        }
    }

    private void paid(EventEnvelope<OrderPaidEvent> envelope) {
        OrderPaidEvent event = envelope.payload();
        String order = uuid(event.orderUuid(), "orderUuid");
        String account = uuid(event.accountUuid(), "accountUuid");
        for (String shop : shopsOf(event.items(), "items")) {
            changeShipment(order, shop, account, ShipmentStatus.READY_FOR_SHIPPING, envelope);
        }
    }

    private void deliveryUpdated(EventEnvelope<OrderDeliveryUpdatedEvent> envelope) {
        OrderDeliveryUpdatedEvent event = envelope.payload();
        String status = event.deliveryStatus();
        if (status == null || status.isBlank()) {
            throw invalid("deliveryStatus");
        }
        changeShipment(
                uuid(event.orderUuid(), "orderUuid"),
                uuid(event.shopUuid(), "shopUuid"),
                uuid(event.accountUuid(), "accountUuid"),
                status,
                envelope
        );
    }

    private void canceled(EventEnvelope<OrderCanceledEvent> envelope) {
        OrderCanceledEvent event = envelope.payload();
        if (!FULL_CANCEL.equals(event.cancelType())) {
            log.warn("전체 취소가 아닌 주문 취소는 아직 반영하지 않습니다. eventId={}, cancelType={}",
                    envelope.eventId(), event.cancelType());
            return;
        }
        String order = uuid(event.orderUuid(), "orderUuid");
        String account = uuid(event.accountUuid(), "accountUuid");
        Set<String> shops = shopsOf(event.canceledItems(), "canceledItems");
        shipmentPort.findByOrder(order).forEach(shipment -> shops.add(shipment.shopUuid()));
        for (String shop : shops) {
            changeShipment(order, shop, account, ShipmentStatus.CANCELED, envelope);
        }
    }

    private void changeShipment(String order, String shop, String account, String status, EventEnvelope<?> envelope) {
        Instant occurredAt = envelope.occurredAt();
        Optional<OrderShipment> found = shipmentPort.findShipment(order, shop);
        if (found.isEmpty()) {
            shipmentPort.save(OrderShipment.of(order, shop, account, status, occurredAt));
            return;
        }
        OrderShipment shipment = found.get();
        if (shipment.changeStatus(status, occurredAt)) {
            shipmentPort.save(shipment);
        } else {
            logStale(envelope);
        }
    }

    private static Set<String> shopsOf(List<OrderItemLine> items, String field) {
        if (items == null || items.isEmpty()) {
            throw invalid(field);
        }
        Set<String> shops = new LinkedHashSet<>();
        for (OrderItemLine item : items) {
            if (item == null) {
                throw invalid(field);
            }
            shops.add(uuid(item.shopUuid(), field + ".shopUuid"));
        }
        return shops;
    }

    private static void logStale(EventEnvelope<?> envelope) {
        log.info("반영된 상태보다 오래된 이벤트라 건너뜁니다. eventId={}, eventType={}, occurredAt={}",
                envelope.eventId(), envelope.eventType(), envelope.occurredAt());
    }

    private static Instant instant(LocalDateTime value) {
        return value.atZone(EVENT_ZONE).toInstant();
    }

    private static String uuid(UUID value, String field) {
        if (value == null) {
            throw invalid(field);
        }
        return value.toString();
    }

    private static String uuid(String value, String field) {
        if (value == null) {
            throw invalid(field);
        }
        try {
            return UUID.fromString(value).toString();
        } catch (IllegalArgumentException e) {
            throw invalid(field);
        }
    }

    private static BusinessException invalid(String field) {
        return new BusinessException(EventErrorCode.EVENT_DESERIALIZE_FAILED, field + " 가 없거나 형식이 올바르지 않습니다.");
    }
}
