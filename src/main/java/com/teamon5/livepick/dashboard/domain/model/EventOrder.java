package com.teamon5.livepick.dashboard.domain.model;

import java.time.Instant;
import java.util.Objects;

/** 이벤트 순서 판단. 같은 시각은 나중에 온 이벤트를 반영한다. */
final class EventOrder {

    private EventOrder() {
    }

    static boolean isStale(Instant lastEventAt, Instant occurredAt) {
        Objects.requireNonNull(occurredAt, "occurredAt");
        return occurredAt.isBefore(lastEventAt);
    }
}
