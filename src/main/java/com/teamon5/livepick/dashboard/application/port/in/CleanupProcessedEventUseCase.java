package com.teamon5.livepick.dashboard.application.port.in;

import java.time.Instant;

public interface CleanupProcessedEventUseCase {

    /** @return 지운 처리 기록 수 */
    int deleteProcessedBefore(Instant cutoff);
}
