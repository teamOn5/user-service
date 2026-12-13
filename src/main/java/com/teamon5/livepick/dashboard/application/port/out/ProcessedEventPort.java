package com.teamon5.livepick.dashboard.application.port.out;

import java.time.Instant;

public interface ProcessedEventPort {

    /** 처음 보는 이벤트면 기록하고 true, 이미 처리한 이벤트면 false */
    boolean markProcessed(String eventId, String eventType, Instant processedAt);

    int deleteProcessedBefore(Instant cutoff);
}
