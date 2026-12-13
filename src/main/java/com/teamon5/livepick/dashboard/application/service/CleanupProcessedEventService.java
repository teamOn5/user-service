package com.teamon5.livepick.dashboard.application.service;

import com.teamon5.livepick.dashboard.application.port.in.CleanupProcessedEventUseCase;
import com.teamon5.livepick.dashboard.application.port.out.ProcessedEventPort;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CleanupProcessedEventService implements CleanupProcessedEventUseCase {

    private final ProcessedEventPort processedEventPort;

    public CleanupProcessedEventService(ProcessedEventPort processedEventPort) {
        this.processedEventPort = processedEventPort;
    }

    @Override
    @Transactional
    public int deleteProcessedBefore(Instant cutoff) {
        return processedEventPort.deleteProcessedBefore(cutoff);
    }
}
