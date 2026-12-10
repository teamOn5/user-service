package com.teamon5.livepick.dashboard.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(
        name = "dash_processed_event",
        indexes = @Index(name = "idx_dash_processed_event_processed_at", columnList = "processed_at")
)
public class DashProcessedEventJpaEntity {

    @Id
    @Column(name = "event_id", nullable = false, length = 36)
    private String eventId;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected DashProcessedEventJpaEntity() {
    }

    public static DashProcessedEventJpaEntity of(String eventId, String eventType, Instant processedAt) {
        DashProcessedEventJpaEntity entity = new DashProcessedEventJpaEntity();
        entity.eventId = eventId;
        entity.eventType = eventType;
        entity.processedAt = processedAt;
        return entity;
    }
}
