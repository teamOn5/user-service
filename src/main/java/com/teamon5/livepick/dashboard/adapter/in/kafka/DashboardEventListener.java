package com.teamon5.livepick.dashboard.adapter.in.kafka;

import com.msa.common.event.EventTopics;
import com.teamon5.livepick.dashboard.application.port.in.ApplyDashboardEventUseCase;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * shop.events · order.events 를 받아 대시보드 읽기 모델에 반영한다.
 * 처음 붙는 Consumer Group 이면 토픽의 처음부터 읽어, 배포 전 이벤트도 반영한다.
 */
@Component
public class DashboardEventListener {

    static final String LISTENER_ID = "dashboardProjection";

    private final ApplyDashboardEventUseCase applyDashboardEventUseCase;

    public DashboardEventListener(ApplyDashboardEventUseCase applyDashboardEventUseCase) {
        this.applyDashboardEventUseCase = applyDashboardEventUseCase;
    }

    @KafkaListener(
            id = LISTENER_ID,
            topics = {EventTopics.SHOP_EVENTS, EventTopics.ORDER_EVENTS},
            groupId = "${dashboard.consumer.group-id:user-profile-service-dashboard}",
            autoStartup = "${dashboard.consumer.enabled:true}",
            containerFactory = DashboardKafkaConfig.LISTENER_CONTAINER_FACTORY,
            properties = "auto.offset.reset=earliest"
    )
    public void consume(String message) {
        applyDashboardEventUseCase.apply(message);
    }
}
