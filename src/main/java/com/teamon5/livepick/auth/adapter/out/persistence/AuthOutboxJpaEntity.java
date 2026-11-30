package com.teamon5.livepick.auth.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * auth_outbox 테이블 JPA 엔티티
 */
@Getter
@Entity
@Table(
    name = "auth_outbox",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_auth_outbox_event_id", columnNames = "event_id")
    },
    indexes = {
        @Index(name = "idx_auth_outbox_published_created", columnList = "published, created_at")
    }
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthOutboxJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String eventId;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "aggregate_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String aggregateId;

    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(name = "published", nullable = false)
    private boolean published;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    public AuthOutboxJpaEntity(
        String eventId,
        String eventType,
        String aggregateId,
        String payload,
        Instant createdAt
    ) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.aggregateId = aggregateId;
        this.payload = payload;
        this.published = false;
        this.createdAt = createdAt;
    }

    public void markPublished(Instant publishedAt) {
        this.published = true;
        this.publishedAt = publishedAt;
    }
}
