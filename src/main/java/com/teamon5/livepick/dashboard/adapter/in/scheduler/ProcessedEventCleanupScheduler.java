package com.teamon5.livepick.dashboard.adapter.in.scheduler;

import com.teamon5.livepick.dashboard.application.port.in.CleanupProcessedEventUseCase;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 오래된 이벤트 처리 기록을 지운다. 보관 기간보다 늦게 다시 오는 이벤트는 순서 비교(last_event_at)로 막는다. */
@Component
@EnableScheduling
public class ProcessedEventCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(ProcessedEventCleanupScheduler.class);

    private final CleanupProcessedEventUseCase cleanupProcessedEventUseCase;
    private final Duration retention;

    public ProcessedEventCleanupScheduler(
            CleanupProcessedEventUseCase cleanupProcessedEventUseCase,
            @Value("${dashboard.cleanup.processed-event-retention-days:14}") long retentionDays
    ) {
        this.cleanupProcessedEventUseCase = cleanupProcessedEventUseCase;
        this.retention = Duration.ofDays(retentionDays);
    }

    @Scheduled(cron = "${dashboard.cleanup.cron:0 30 4 * * *}", zone = "Asia/Seoul")
    public void cleanup() {
        int deleted = cleanupProcessedEventUseCase.deleteProcessedBefore(Instant.now().minus(retention));
        log.info("대시보드 이벤트 처리 기록 {}건을 지웠습니다.", deleted);
    }
}
