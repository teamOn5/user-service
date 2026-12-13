package com.teamon5.livepick.dashboard.application.port.in;

/** Kafka 로 받은 이벤트 JSON(EventEnvelope)을 대시보드 읽기 모델에 반영한다. */
public interface ApplyDashboardEventUseCase {

    void apply(String message);
}
